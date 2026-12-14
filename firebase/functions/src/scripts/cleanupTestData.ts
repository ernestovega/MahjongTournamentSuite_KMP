import { scriptTarget } from "./useScriptTarget";

import type { UserRecord } from "firebase-admin/auth";
import type { DocumentReference } from "firebase-admin/firestore";

import { auth, db, firebaseProjectId, storage } from "../firebase";
import { bumpGlobalDataVersion } from "../services/dataVersionsService";
import { APP_STORE_DISPOSABLE_TESTER, APP_STORE_TESTER, GOOGLE_PLAY_DISPOSABLE_TESTER, GOOGLE_PLAY_TESTER } from "../services/googlePlayTester";
import { setAccountEmaId } from "../services/playerAccountsService";
import { refreshTournamentStats } from "../services/statisticsStore";
import { deleteTournament } from "../services/tournamentsService";
import { deleteManagedUser } from "../services/usersService";
import { runScript, type ScriptSummary } from "./scriptRun";
import { TESTER_EMA_IDS } from "./testers";

/**
 * Removes the test data that game days, rehearsals and seeds left behind (Ernesto, 14-dic-2026).
 *
 * npm run cleanup:test-data -- --target=<staging|prod> [--game-days] [--apply]
 *
 * Staging: almost every EMA number had an account, so nobody could link one. It keeps the EMA registry, the accounts of
 * the testers (TESTER_EMA_IDS: the account that owns each number), the staging admin (STAGING_ADMIN_EMAIL with its
 * +mts-botadmin and +mts-botclub accounts), the store testers, KEEP_STAGING_UIDS and the tournaments of
 * KEEP_STAGING_TOURNAMENTS. Every other account and tournament goes, and the statistics are rebuilt from the kept
 * tournaments. A deleted account frees its EMA number; its EMA player stays.
 *
 * Staging with --game-days (every game day runs it before its plan, scenario.yml): only the tournaments of earlier game
 * days and calibrations (by name) created more than GAME_DAY_KEEP_HOURS ago, and the accounts of the game days
 * (+gd<tag>-sNNN) except those of the newest GAME_DAY_KEEP_TAGS game days, which come back as returning players.
 *
 * Production: only tournaments. It keeps the real past tournaments (legacy-*) and KEEP_PROD_TOURNAMENTS, and deletes the
 * others as the app does (statistics included). Accounts are not touched.
 *
 * Without --apply it only lists what the project holds and what would go. The repository is public, so emails are
 * masked in the log. With --apply it first saves a backup in the bucket of the project, under backups/: in production every
 * tournament that it deletes, with all its subcollections; in staging every account (the workflow exports Firestore).
 */
const args = process.argv.slice(2);
const applyChanges = args.includes("--apply");
const target = scriptTarget.target;

/** Other staging accounts to keep, by uid (testers without an EMA number). */
const KEEP_STAGING_UIDS: string[] = [];

/** The staging tournaments to keep for testing. Empty: the preview lists them all, to choose. */
const KEEP_STAGING_TOURNAMENTS: string[] = [
  // The tournaments of the production seed: Action `tournaments` writes them again with dates from the day it runs.
  "madrid-open-2026", "toledo-mcr-challenge-2026", "alcala-team-cup-2026", "barcelona-mahjong-open-2027",
  "madrid-spring-open-2027", "uppsala-mcr-open-2026",
  "SXAzJHVusDMsud6220Xo", // Calibración bots 2026-12-03 17:54: a short tournament already completed.
];

/** The production tournaments to keep besides legacy-*. Empty: the preview lists them all, to choose. */
const KEEP_PROD_TOURNAMENTS: string[] = [
  "yuOvSGF5FhALTZOvPgIv", // 6th MCR Mahjong Madrid Championship: the real upcoming tournament, registrations open.
  "madrid-open-2026", // The tournament in play to test: seed:tournaments --only=madrid-open-2026 writes it again from today.
];

const gameDaysOnly = args.includes("--game-days");
const GAME_DAY_NAME = /^(Game day |Calibración bots )/;
const GAME_DAY_KEEP_HOURS = 24;
const GAME_DAY_KEEP_TAGS = 3;

const STATS_COLLECTIONS = ["statsTables", "statsPlayers", "statsTournaments", "statsTournamentSummaries", "statsGlobal"];
const CONCURRENCY = 8;

/** "e***+mts-j02@g***.com": enough to tell the accounts apart in a public log. */
export function maskEmail(email: string | undefined): string {
  if (!email) return "(no email)";
  const [local, domain = ""] = email.split("@");
  const [base, ...plus] = local.split("+");
  const maskedDomain = domain.replace(/^([^.]).*?(\.[^.]+)$/, "$1***$2");
  return `${base.slice(0, 1)}***${plus.length > 0 ? `+${plus.join("+")}` : ""}@${maskedDomain}`;
}

/** Whether a tournament stays: legacy-* always, then the list of the target. */
export function keepsTournament(target: string, id: string, keep: readonly string[]): boolean {
  return (target === "prod" && id.startsWith("legacy-")) || keep.includes(id);
}

async function inBatches<T>(items: T[], work: (item: T) => Promise<void>): Promise<void> {
  for (let start = 0; start < items.length; start += CONCURRENCY) {
    await Promise.all(items.slice(start, start + CONCURRENCY).map(work));
  }
}

async function allUsers(): Promise<UserRecord[]> {
  const users: UserRecord[] = [];
  let pageToken: string | undefined;
  do {
    const page = await auth.listUsers(1000, pageToken);
    users.push(...page.users);
    pageToken = page.pageToken;
  } while (pageToken);
  return users;
}

/** A document with all its subcollections, as plain data, for the backup. */
async function documentTree(ref: DocumentReference, data?: unknown): Promise<Record<string, unknown>> {
  const children: Record<string, Record<string, unknown>> = {};
  for (const collection of await ref.listCollections()) {
    const entries: Record<string, unknown> = {};
    children[collection.id] = entries;
    const docs = (await collection.get()).docs;
    // Many documents have no subcollections: up to 25 at a time, so one tournament takes seconds, not minutes.
    for (let start = 0; start < docs.length; start += 25) {
      await Promise.all(docs.slice(start, start + 25).map(async (child) => {
        entries[child.id] = await documentTree(child.ref, child.data());
      }));
    }
  }
  return { data: data ?? (await ref.get()).data() ?? null, collections: children };
}

/** The tag of a game day account (`local+gd1203bpeb-s162@…` gives `gd1203bpeb`), or null. */
export function gameDayTag(email: string | undefined): string | null {
  return /\+(gd[0-9a-z]+)-s\d+@/.exec(email ?? "")?.[1] ?? null;
}

/** Removes earlier game days, so staging does not fill up again (Ernesto, 14-dic-2026). */
async function cleanGameDays(): Promise<ScriptSummary> {
  const limitMs = Date.now() - GAME_DAY_KEEP_HOURS * 3_600_000;
  const tournaments = await db.collection("tournaments").select("name", "createdAt").get();
  const old = tournaments.docs.filter((doc) => !KEEP_STAGING_TOURNAMENTS.includes(doc.id) && GAME_DAY_NAME.test(String(doc.get("name") ?? "")) &&
    (doc.get("createdAt")?.toMillis?.() ?? 0) < limitMs);
  console.log(`Game day tournaments older than ${GAME_DAY_KEEP_HOURS} h: ${old.length} of ${tournaments.size} tournaments.`);
  for (const doc of old) console.log(`  ${applyChanges ? "deleting" : "would delete"} ${doc.id} | ${doc.get("name")}`);

  const byTag = new Map<string, UserRecord[]>();
  for (const user of await allUsers()) {
    const tag = gameDayTag(user.email);
    if (tag != null) byTag.set(tag, [...(byTag.get(tag) ?? []), user]);
  }
  const firstMs = (users: UserRecord[]) => Math.min(...users.map((user) => Date.parse(user.metadata.creationTime)));
  const tags = [...byTag.entries()].sort((a, b) => firstMs(b[1]) - firstMs(a[1]));
  const keptTags = tags.slice(0, GAME_DAY_KEEP_TAGS).map(([tag]) => tag);
  const doomed = tags.slice(GAME_DAY_KEEP_TAGS).flatMap(([, users]) => users);
  console.log(`Game day accounts: ${tags.reduce((sum, [, users]) => sum + users.length, 0)} in ${tags.length} game days. ` +
    `Kept: the ${keptTags.length} newest (${keptTags.join(", ")}). To delete: ${doomed.length}.`);
  if (!applyChanges) return { tournamentsToDelete: old.length, accountsToDelete: doomed.length };

  for (const doc of old) await deleteTournament(doc.id);
  const profiles = new Set((await db.collection("users").select().get()).docs.map((doc) => doc.id));
  let failures = 0;
  await inBatches(doomed, async (user) => {
    try {
      if (profiles.has(user.uid)) {
        await setAccountEmaId({ uid: user.uid, emaId: null });
        await deleteManagedUser(user.uid);
      } else {
        await auth.deleteUser(user.uid);
      }
    } catch (error) {
      failures += 1;
      console.log(`  ${user.uid}: ${error instanceof Error ? error.message : String(error)}`);
    }
  });
  console.log(`Deleted ${old.length} tournaments and ${doomed.length - failures} accounts (${failures} failed).`);
  return { tournamentsDeleted: old.length, accountsDeleted: doomed.length - failures, accountFailures: failures };
}

runScript("cleanupTestData", async (): Promise<ScriptSummary> => {
  const keepTournaments = target === "prod" ? KEEP_PROD_TOURNAMENTS : KEEP_STAGING_TOURNAMENTS;
  if (target === "emulator") throw new Error("cleanupTestData runs on --target=staging or --target=prod.");
  if (gameDaysOnly) {
    if (target !== "staging") throw new Error("--game-days runs only on --target=staging.");
    return cleanGameDays();
  }
  if (applyChanges && keepTournaments.length === 0) throw new Error(`Choose the tournaments to keep in ${firebaseProjectId} before --apply.`);
  const backupFolder = `backups/cleanup-${new Date().toISOString().replace(/[:.]/g, "-")}`;

  // -- Tournaments
  const tournaments = await db.collection("tournaments")
    .select("name", "eventStartDate", "eventEndDate", "isTeams", "numPlayers", "numRounds", "drawPending", "isCompleted",
      "tablesWithProgress", "registration")
    .get();
  const missing = keepTournaments.filter((id) => !tournaments.docs.some((doc) => doc.id === id));
  if (missing.length > 0) throw new Error(`Tournaments to keep that ${firebaseProjectId} does not have: ${missing.join(", ")}`);
  const keep = (id: string) => keepsTournament(target, id, keepTournaments);
  const doomedTournaments = tournaments.docs.filter((doc) => !keep(doc.id));
  console.log(`\n== Tournaments of ${firebaseProjectId}: ${tournaments.size}. Kept: ${tournaments.size - doomedTournaments.length}. To delete: ${doomedTournaments.length}.`);
  console.log("  (keep | id | name | dates | teams | players | rounds | draw pending | registration | tables with hands | completed)");
  const sorted = [...tournaments.docs].sort((a, b) => String(b.get("eventStartDate")).localeCompare(String(a.get("eventStartDate"))));
  for (const doc of sorted) {
    const registration = (doc.get("registration") ?? {}) as Record<string, unknown>;
    console.log(`  ${keep(doc.id) ? "KEEP" : "del "} | ${doc.id} | ${doc.get("name")} | ${doc.get("eventStartDate")}..${doc.get("eventEndDate")} | ${
      doc.get("isTeams") ? "teams" : "indiv"} | ${doc.get("numPlayers")}p | ${doc.get("numRounds")}r | ${doc.get("drawPending") === true ? "draw-pending" : "-"} | ${
      registration.status === "OPEN" ? `open ${registration.confirmed ?? 0}/${registration.maxPlayers ?? "?"}` : "-"} | ${
      doc.get("tablesWithProgress") ?? 0} | ${doc.get("isCompleted") === true ? "completed" : "-"}`);
  }

  // -- Accounts (staging only)
  let users: UserRecord[] = [];
  let doomed: UserRecord[] = [];
  let keptUids = new Set<string>();
  let profileIds = new Set<string>();
  let registryCount = 0;
  if (target === "staging") {
    const adminEmail = (process.env.STAGING_ADMIN_EMAIL ?? "").trim().toLowerCase();
    if (!adminEmail.includes("@")) throw new Error("Set STAGING_ADMIN_EMAIL to the email of the staging admin.");
    const [adminLocal, adminDomain] = adminEmail.split("@");
    const adminBase = adminLocal.split("+")[0];
    const keptEmails = new Set([
      adminEmail, `${adminBase}+mts-botadmin@${adminDomain}`, `${adminBase}+mts-botclub@${adminDomain}`,
      GOOGLE_PLAY_TESTER.email, GOOGLE_PLAY_DISPOSABLE_TESTER.email, APP_STORE_TESTER.email, APP_STORE_DISPOSABLE_TESTER.email,
    ].map((email) => email.toLowerCase()));

    const [allAccounts, profiles, registry, indexDocs] = await Promise.all([
      allUsers(),
      db.collection("users").select("emaId", "alias").get(),
      db.collection("emaPlayerRegistry").count().get(),
      db.collection("emaIdIndex").select("uid").get(),
    ]);
    users = allAccounts;
    registryCount = registry.data().count;
    const profileOf = new Map(profiles.docs.map((doc) => [doc.id, doc]));
    profileIds = new Set(profileOf.keys());
    const emaOf = (uid: string): string => String(profileOf.get(uid)?.get("emaId") ?? "");
    const gameDay = (user: UserRecord) => /\+(gd|mts-)/.test(user.email ?? "");
    const why = (user: UserRecord): string | null => {
      if (keptEmails.has((user.email ?? "").toLowerCase())) return "admin/store";
      // Game days seat the testers' EMA numbers too, with accounts of the test mailbox: those go.
      if (TESTER_EMA_IDS.includes(emaOf(user.uid)) && !gameDay(user)) return "tester";
      if (KEEP_STAGING_UIDS.includes(user.uid)) return "kept uid";
      return null;
    };
    const kept = users.filter((user) => why(user) != null);
    doomed = users.filter((user) => why(user) == null);
    keptUids = new Set(kept.map((user) => user.uid));

    console.log(`\n== EMA registry: ${registryCount} players. EMA numbers with an account: ${indexDocs.size}.`);
    console.log("\n== Testers (EMA number | registry name | account)");
    const testerDocs = await db.getAll(...TESTER_EMA_IDS.map((id) => db.doc(`emaPlayerRegistry/${id}`)));
    for (const doc of testerDocs) {
      const owner = users.find((user) => emaOf(user.uid) === doc.id);
      console.log(`  ${doc.id} | ${doc.exists ? `${doc.get("firstName")} ${doc.get("lastName")}` : "(not in the registry)"} | ${
        owner ? `${owner.uid} ${maskEmail(owner.email)}` : "no account"}`);
    }
    console.log(`\n== Accounts: ${users.length}. Kept: ${kept.length}. To delete: ${doomed.length} (${doomed.filter(gameDay).length} of game days and rehearsals).`);
    for (const user of kept) console.log(`  KEEP | ${user.uid} | ${maskEmail(user.email)} | EMA ${emaOf(user.uid) || "-"} | ${why(user)}`);
    console.log("  To delete, other than game days and rehearsals (uid | email | EMA | alias | last sign-in):");
    for (const user of doomed.filter((candidate) => !gameDay(candidate))) {
      console.log(`  del  | ${user.uid} | ${maskEmail(user.email)} | EMA ${emaOf(user.uid) || "-"} | ${
        String(profileOf.get(user.uid)?.get("alias") ?? "")} | ${user.metadata.lastSignInTime ?? "never"}`);
    }
  }

  if (target === "prod") {
    // Read only: the accounts of the testers, for TESTER_ACCOUNTS of seedTestTournaments.ts.
    console.log("\n== Testers (EMA number | account | email)");
    const index = await db.getAll(...TESTER_EMA_IDS.map((id) => db.doc(`emaIdIndex/${id}`)));
    for (const doc of index) {
      const uid = doc.exists ? String(doc.get("uid") ?? "") : "";
      const user = uid ? await auth.getUser(uid).catch(() => null) : null;
      console.log(`  ${doc.id} | ${uid || "no account"} | ${user ? maskEmail(user.email) : "-"}`);
    }
  }

  if (!applyChanges) {
    console.log(`\nPreview only. Choose the tournaments${target === "staging" ? " and accounts" : ""} to keep and run with --apply.`);
    return { target, tournaments: tournaments.size, tournamentsToDelete: doomedTournaments.length, accounts: users.length, accountsToDelete: doomed.length };
  }

  console.log(`\nBackup in gs://${storage.name}/${backupFolder}/ …`);
  // -- Backup. Production: every tournament that goes, as JSON. Staging: the accounts; the workflow exports the whole
  // Firestore database before this step (hundreds of game days are too many documents to read one by one).
  if (target === "prod") {
    for (const doc of doomedTournaments) {
      console.log(`  backup of ${doc.id}: reading…`);
      const json = JSON.stringify(await documentTree(doc.ref));
      console.log(`  backup of ${doc.id}: ${Math.round(json.length / 1024)} KB, saving…`);
      // A plain upload: the resumable one can wait forever with the credentials of a person.
      await storage.file(`${backupFolder}/tournaments/${doc.id}.json`).save(json, { contentType: "application/json", resumable: false });
    }
  } else {
    await storage.file(`${backupFolder}/auth-users.json`)
      .save(JSON.stringify(users.map((user) => user.toJSON())), { contentType: "application/json", resumable: false });
  }
  console.log(`\nBackup in gs://${storage.name}/${backupFolder}/.`);

  // -- Tournaments first, so the account deletes find no memberships to update.
  let tournamentsDeleted = 0;
  if (target === "prod") {
    // As the app deletes them: the logo, the registration link and the numbers of the statistics go too.
    for (const doc of doomedTournaments) {
      await deleteTournament(doc.id);
      tournamentsDeleted += 1;
      console.log(`  deleted ${doc.id}`);
    }
  } else {
    // Without the statistics one table at a time, which takes hours for hundreds of game days: they are rebuilt below.
    await inBatches(doomedTournaments, async (doc) => {
      const slug = String(((doc.get("registration") ?? {}) as Record<string, unknown>).slug ?? "");
      if (slug !== "") {
        const link = db.collection("registrationSlugs").doc(slug);
        if ((await link.get()).get("tournamentId") === doc.id) await link.delete();
      }
      await db.recursiveDelete(doc.ref);
      tournamentsDeleted += 1;
      if (tournamentsDeleted % 20 === 0) console.log(`  ${tournamentsDeleted} of ${doomedTournaments.length} tournaments deleted.`);
    });
  }
  console.log(`Tournaments deleted: ${tournamentsDeleted}.`);
  const summary: ScriptSummary = { target, tournamentsDeleted, backup: backupFolder };

  if (target === "staging") {
    // -- Accounts: as the Users screen deletes them, the EMA number first.
    let accountsDeleted = 0;
    const failures: string[] = [];
    await inBatches(doomed, async (user) => {
      try {
        if (profileIds.has(user.uid)) {
          await setAccountEmaId({ uid: user.uid, emaId: null });
          await deleteManagedUser(user.uid);
        } else {
          await auth.deleteUser(user.uid);
        }
        accountsDeleted += 1;
        if (accountsDeleted % 50 === 0) console.log(`  ${accountsDeleted} of ${doomed.length} accounts deleted.`);
      } catch (error) {
        failures.push(`${user.uid}: ${error instanceof Error ? error.message : String(error)}`);
      }
    });
    console.log(`Accounts deleted: ${accountsDeleted}. Failed: ${failures.length}.`);
    failures.slice(0, 20).forEach((failure) => console.log(`  ${failure}`));

    // -- EMA index entries and profiles without a kept account.
    const index = await db.collection("emaIdIndex").select("uid").get();
    const staleIndex = index.docs.filter((doc) => !keptUids.has(String(doc.get("uid") ?? "")));
    await inBatches(staleIndex, async (doc) => { await doc.ref.delete(); });
    const leftProfiles = (await db.collection("users").select().get()).docs.filter((doc) => !keptUids.has(doc.id));
    await inBatches(leftProfiles, async (doc) => { await doc.ref.delete(); });
    console.log(`EMA index entries freed: ${staleIndex.length}. Profiles without an account deleted: ${leftProfiles.length}.`);

    // -- Statistics, rebuilt from the kept tournaments alone.
    for (const name of STATS_COLLECTIONS) await db.recursiveDelete(db.collection(name));
    let tables = 0;
    for (const id of keepTournaments) tables += await refreshTournamentStats(id);
    console.log(`Statistics rebuilt from ${tables} tables of ${keepTournaments.length} tournaments.`);

    await Promise.all([bumpGlobalDataVersion("users"), bumpGlobalDataVersion("emaPlayers")]);
    const linked = (await db.collection("emaIdIndex").count().get()).data().count;
    console.log(`EMA numbers free to link: ${registryCount - linked} of ${registryCount}.`);
    Object.assign(summary, { accountsDeleted, accountFailures: failures.length, emaFreed: staleIndex.length });
  }
  await bumpGlobalDataVersion("tournaments");
  console.log("\nDone.");
  return summary;
}, applyChanges);
