import { scriptTarget } from "./useScriptTarget";

import { createHash } from "node:crypto";
import { readFileSync } from "node:fs";
import { join } from "node:path";
import { initializeApp } from "firebase-admin/app";
import { FieldValue, getFirestore, type DocumentReference, type DocumentSnapshot } from "firebase-admin/firestore";
import { db, firebaseProjectId, storage } from "../firebase";
import { bumpGlobalDataVersion } from "../services/dataVersionsService";
import { EMA_PLAYER_REGISTRY_COLLECTION } from "../services/playersService";
import { refreshTournamentStats, removeTournamentStats } from "../services/statisticsStore";
import { deleteTournament } from "../services/tournamentsService";
import { handsCopyUpdate } from "../services/tableManagerService";
import { parseInsertRows, planTable, readSql, SEATS, str, type Data, type SqlRow, type TablePlan } from "./legacyMadridPlan";
import { runScript, type ScriptSummary } from "./scriptRun";

/**
 * Leaves in production (and staging) only the real tournaments (Ernesto, 19-dic-2026): "the database empty, with only the real data
 * that we have, as real data, plus the 6th MMC, upcoming with open registrations".
 *
 * - Deletes every tournament except KEEP_TOURNAMENTS (the 6th MMC; in staging, its copy found by name), with its statistics. Accounts, organizations, the
 *   EMA registry and the countries stay: they are real.
 * - Builds the four past Madrid championships from scratch, like a tournament created in the app, only with what was
 *   recorded: players and teams of the old app, the draw, the signed totals and the recorded hands. A table whose
 *   hands add up to its totals counts its hands; any other table counts its signed totals (manual totals) and keeps
 *   its hands for the hand statistics. Nothing is invented: no round times, venue or agenda.
 *   - 2016: the old app has the draw and 30 hands of two tables; the totals of every player in every round come from
 *     the score Excel (legacy-madrid-2016.json, no names), the EMA numbers from the EMA results page (the 13 it shows
 *     without a number come from the old app's EMA registry and from Ernesto);
 *     the winds were not recorded, so the seats follow the order of the draw.
 *   - 2017, 2018 and 2025: the 2025 export of the old database, which holds every tournament.
 *   Every player must be in the EMA registry: its name and country always win over the old database. Without that,
 *   --apply writes nothing.
 *   The 2019 championship is not created: only its final EMA standings exist (Ernesto, 19-dic).
 * - Rebuilds the statistics of the four.
 *
 *   npm run rebuild:real-tournaments -- --target=prod --source=$HOME/Downloads/5thMMC2025Scripts \
 *     --source2016="$HOME/Downloads/1stMMC2016Scripts/MMC16 Scripts" [--apply]
 *
 * Without --apply it only lists what it would delete and create. With --apply it first saves a backup of every
 * tournament in the bucket, under backups/.
 */

const applyChanges = process.argv.includes("--apply");
const sourceDir = process.argv.find((arg) => arg.startsWith("--source="))?.slice("--source=".length);
const source2016 = process.argv.find((arg) => arg.startsWith("--source2016="))?.slice("--source2016=".length);

/** 6th MCR Mahjong Madrid Championship: real, upcoming, registrations open. Staging keeps its copy, found by name. */
const KEEP_TOURNAMENTS: Record<string, string[]> = {
  prod: ["yuOvSGF5FhALTZOvPgIv"],
  staging: [],
  emulator: [],
};
const KEEP_BY_NAME = "6th MCR Mahjong Madrid Championship";
/**
 * With --copy-upcoming, staging gets production's 6th MMC as it is, registrations included (Ernesto, 19-dic-2026).
 * Staging sends real emails, so every email address in it becomes one that does not exist, unless --keep-emails.
 */
const UPCOMING_ID = "yuOvSGF5FhALTZOvPgIv";
const copyUpcoming = process.argv.includes("--copy-upcoming");
const keepEmails = process.argv.includes("--keep-emails");
const EMAIL = /[^\s@<>"']+@[^\s@<>"']+\.[^\s@<>"']+/g;

/** The value with every email address replaced by a fixed address of the reserved .invalid domain. */
function withoutEmails(value: unknown): unknown {
  if (typeof value === "string") {
    return value.replace(EMAIL, (email) => `staging-${createHash("sha256").update(email.toLowerCase()).digest("hex").slice(0, 10)}@example.invalid`);
  }
  if (Array.isArray(value)) return value.map(withoutEmails);
  if (value != null && typeof value === "object" && Object.getPrototypeOf(value) === Object.prototype) {
    return Object.fromEntries(Object.entries(value).map(([key, item]) => [key, withoutEmails(item)]));
  }
  return value;
}

/** The uid of Ernesto, owner of the old app and of these tournaments. */
const OWNER_UID = "h0Hgasv0Y1VBOXDVnAoSq1X8RMQ2";

type RealTournament = {
  id: string;
  /** Tournament id in the old database, or null for 2016 (its own scripts). */
  legacyId: number | null;
  name: string;
  shortName: string;
  start: string;
  end: string;
  numRounds: number;
  organizerIds: string[];
};

/** Names of the old app; dates and sizes as the EMA results pages give them. */
const REAL_TOURNAMENTS: RealTournament[] = [
  { id: "legacy-madrid-2016", legacyId: null, name: "1st Mahjong Madrid Championship 2016", shortName: "MMC2016", start: "2016-09-17", end: "2016-09-18", numRounds: 6, organizerIds: ["mahjong-madrid"] },
  { id: "legacy-madrid-2017", legacyId: 2, name: "2nd Mahjong Madrid Championship 2017 (9th SOMC)", shortName: "MMC2017", start: "2017-09-23", end: "2017-09-24", numRounds: 6, organizerIds: ["mahjong-madrid"] },
  { id: "legacy-madrid-2018", legacyId: 3, name: "3rd Mahjong Madrid Championship 2018", shortName: "MMC2018", start: "2018-12-08", end: "2018-12-09", numRounds: 7, organizerIds: ["mahjong-madrid"] },
  { id: "legacy-madrid-2025", legacyId: 5, name: "5th Mahjong Madrid Championship 2025", shortName: "MMC2025", start: "2025-02-01", end: "2025-02-02", numRounds: 7, organizerIds: ["mahjong-madrid", "femj"] },
];

/** EMA country codes, as the EMA registry stores them. */
const EMA_COUNTRY_CODES: Record<string, string> = {
  Belgium: "BEL", Denmark: "DEN", France: "FRA", Germany: "GER", Italy: "ITA", Netherlands: "NED", Portugal: "POR",
  Russia: "RUS", Spain: "ESP", Switzerland: "SUI",
};

const COUNTRY_CODES: Record<string, string> = {
  Belgium: "BEL", Denmark: "DNK", France: "FRA", Germany: "DEU", Italy: "ITA", Netherlands: "NLD", Portugal: "PRT",
  Russia: "RUS", Spain: "ESP", Switzerland: "CHE",
};

type Slot = { id: number; team: number; name: string; country: string; emaId: string | null };
type Built = { tournament: RealTournament; players: Slot[]; teams: Array<{ id: number; name: string }>; tables: TablePlan[] };

type Data2016 = {
  teams: Array<{ id: number; name: string }>;
  players: Array<{ id: number; team: number; country: string; emaId: string | null }>;
  tables: Array<{ roundId: number; tableId: number; playerIds: number[]; scores: number[] }>;
};

function tables2016(data: Data2016): SqlRow[] {
  return data.tables.map((table) => ({
    TableTournamentId: 1, TableRoundId: table.roundId, TableId: table.tableId,
    Player1Id: table.playerIds[0], Player2Id: table.playerIds[1], Player3Id: table.playerIds[2], Player4Id: table.playerIds[3],
    PlayerEastId: String(table.playerIds[0]), PlayerSouthId: String(table.playerIds[1]),
    PlayerWestId: String(table.playerIds[2]), PlayerNorthId: String(table.playerIds[3]),
    PlayerEastScore: String(table.scores[0]), PlayerSouthScore: String(table.scores[1]),
    PlayerWestScore: String(table.scores[2]), PlayerNorthScore: String(table.scores[3]),
  }));
}

function planTables(tables: SqlRow[], hands: SqlRow[]): TablePlan[] {
  return tables.map((table) => planTable(
    table,
    hands.filter((hand) => String(hand.HandRoundId) === String(table.TableRoundId) && String(hand.HandTableId) === String(table.TableId)),
  ));
}

/** Reads the real data of the four tournaments. */
function buildAll(): Built[] {
  if (sourceDir == null || sourceDir === "") throw new Error("Pass --source=<folder of the 2025 export of the old database>");
  if (source2016 == null || source2016 === "") throw new Error("Pass --source2016=<folder of the 2016 scripts of the old app>");
  const players = parseInsertRows(readSql(join(sourceDir, "dbo.DBPlayers.Table.sql")), "DBPlayers");
  const teams = parseInsertRows(readSql(join(sourceDir, "dbo.DBTeams.Table.sql")), "DBTeams");
  const tables = parseInsertRows(readSql(join(sourceDir, "dbo.DBTables.Table.sql")), "DBTables");
  const hands = parseInsertRows(readSql(join(sourceDir, "dbo.DBHands.Table.sql")), "DBHands");
  const data2016 = JSON.parse(readFileSync(join(__dirname, "../../src/scripts/legacy-madrid-2016.json"), "utf8")) as Data2016;
  const names2016 = new Map(parseInsertRows(readSql(join(source2016, "MMC16_Players.sql")), "DBPlayers")
    .map((row) => [Number(row.PlayerId), str(row.PlayerName)]));
  const hands2016 = parseInsertRows(readSql(join(source2016, "MMC16_Hands.sql")), "DBHands");

  return REAL_TOURNAMENTS.map((tournament) => {
    if (tournament.legacyId == null) {
      return {
        tournament,
        players: data2016.players.map((player) => ({ ...player, name: names2016.get(player.id) ?? "" })),
        teams: data2016.teams,
        tables: planTables(tables2016(data2016), hands2016),
      };
    }
    const id = tournament.legacyId;
    return {
      tournament,
      players: players.filter((row) => Number(row.PlayerTournamentId) === id).map((row) => ({
        id: Number(row.PlayerId),
        team: Number(row.PlayerTeamId),
        name: str(row.PlayerName),
        country: COUNTRY_CODES[str(row.PlayerCountryName)] ?? "",
        emaId: str(row.PlayerEmaNumber) === "" ? null : str(row.PlayerEmaNumber).padStart(8, "0"),
      })),
      teams: teams.filter((row) => Number(row.TeamTournamentId) === id).map((row) => ({ id: Number(row.TeamId), name: str(row.TeamName) })),
      tables: planTables(
        tables.filter((row) => Number(row.TableTournamentId) === id),
        hands.filter((row) => Number(row.HandTournamentId) === id),
      ),
    };
  });
}

/** The tournament document, as the app creates one, with only real values. */
export function tournamentDocument(built: Built): Data {
  const { tournament } = built;
  return {
    name: tournament.name,
    shortName: tournament.shortName,
    organizerIds: tournament.organizerIds,
    eventStartDate: tournament.start,
    eventEndDate: tournament.end,
    hostCountry: "ESP",
    hostCity: "Madrid",
    venueName: "",
    venueAddress: "",
    venueMapUrl: "",
    contactEmail: "",
    isTeams: true,
    countBestHands: true,
    countChickenHands: true,
    countBestTableScores: false,
    countBestHandScores: false,
    numPlayers: built.players.length,
    numRounds: tournament.numRounds,
    roundSchedules: [],
    agendaItems: [],
    numTries: 0,
    isCompleted: true,
    tablesWithProgress: built.tables.length,
    createdByUid: OWNER_UID,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
    dataVersions: {
      members: { revision: 0, changedAt: null },
      players: { revision: 1, changedAt: FieldValue.serverTimestamp() },
      teams: { revision: 1, changedAt: FieldValue.serverTimestamp() },
      rounds: { revision: 1, changedAt: FieldValue.serverTimestamp() },
      tables: { revision: 1, changedAt: FieldValue.serverTimestamp() },
    },
  };
}

async function documentTree(ref: DocumentReference, data?: unknown): Promise<Record<string, unknown>> {
  const children: Record<string, Record<string, unknown>> = {};
  for (const collection of await ref.listCollections()) {
    const entries: Record<string, unknown> = {};
    children[collection.id] = entries;
    const docs = (await collection.get()).docs;
    for (let start = 0; start < docs.length; start += 25) {
      await Promise.all(docs.slice(start, start + 25).map(async (child) => {
        entries[child.id] = await documentTree(child.ref, child.data());
      }));
    }
  }
  return { data: data ?? (await ref.get()).data() ?? null, collections: children };
}

/** A player's name and country in the EMA registry, which always win over the old database (Ernesto, 19-dic-2026). */
type EmaRecord = { name: string; country: string };

async function writeTournament(built: Built, registry: Map<string, EmaRecord>): Promise<void> {
  const ref = db.collection("tournaments").doc(built.tournament.id);
  const writes: Array<{ ref: DocumentReference; data: Data }> = [];
  const stamps = { createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp() };
  for (const player of built.players) {
    const emaId = player.emaId!;
    const record = registry.get(emaId)!;
    writes.push({ ref: ref.collection("players").doc(String(player.id)), data: {
      id: player.id, name: record.name, team: player.team, country: record.country,
      assignedEmaId: emaId, assignedCountry: record.country, ...stamps,
    } });
    writes.push({ ref: ref.collection("emaPlayerAssignments").doc(emaId), data: { playerId: player.id, updatedAt: FieldValue.serverTimestamp() } });
  }
  for (const team of built.teams) {
    writes.push({ ref: ref.collection("teams").doc(String(team.id)), data: {
      id: team.id, name: team.name, playerIds: built.players.filter((player) => player.team === team.id).map((player) => player.id), ...stamps,
    } });
  }
  for (let roundId = 1; roundId <= built.tournament.numRounds; roundId++) {
    writes.push({ ref: ref.collection("rounds").doc(String(roundId)), data: { roundId, ...stamps } });
  }
  for (const table of built.tables) {
    const tableRef = ref.collection("tables").doc(table.docId);
    writes.push({ ref: tableRef, data: { ...table.fields, version: 1, ...handsCopyUpdate(1, table.hands), ...stamps } });
    for (const hand of table.hands) writes.push({ ref: tableRef.collection("hands").doc(String(hand.handId)), data: { ...hand, ...stamps } });
  }
  // The children first and the tournament document last, as the app does: a tournament without its document is invisible.
  for (let start = 0; start < writes.length; start += 400) {
    const batch = db.batch();
    writes.slice(start, start + 400).forEach((write) => batch.set(write.ref, write.data));
    await batch.commit();
  }
  await ref.set(tournamentDocument(built));
}

/** Copies production's 6th MMC, with every subcollection, to this (staging) project. */
async function copyUpcomingFromProduction(prodDb: FirebaseFirestore.Firestore, write: boolean): Promise<void> {
  const source = prodDb.collection("tournaments").doc(UPCOMING_ID);
  const doc = await source.get();
  if (!doc.exists) throw new Error(`${UPCOMING_ID} does not exist in production`);
  const target = db.collection("tournaments").doc(UPCOMING_ID);
  const writes: Array<{ ref: DocumentReference; data: Data }> = [];
  for (const collection of await source.listCollections()) {
    for (const child of (await collection.get()).docs) {
      writes.push({ ref: target.collection(collection.id).doc(child.id), data: keepEmails ? child.data() : withoutEmails(child.data()) as Data });
    }
  }
  const slug = str((doc.get("registration") as Data | undefined)?.slug);
  console.log(`\nCopied from production: ${UPCOMING_ID} | ${doc.get("name")} | ${writes.length} documents of its subcollections` +
    `${slug ? ` | registration link ${slug}` : ""} | ${keepEmails ? "with the real email addresses" : "email addresses replaced by @example.invalid ones"}`);
  if (!write) return;
  for (let start = 0; start < writes.length; start += 400) {
    const batch = db.batch();
    writes.slice(start, start + 400).forEach((item) => batch.set(item.ref, item.data));
    await batch.commit();
  }
  await target.set(keepEmails ? doc.data()! : withoutEmails(doc.data()) as Data);
  if (slug) await db.collection("registrationSlugs").doc(slug).set({ tournamentId: UPCOMING_ID, updatedAt: FieldValue.serverTimestamp() });
}

async function main(): Promise<ScriptSummary> {
  const built = buildAll();
  const all = await db.collection("tournaments").select("name", "eventStartDate", "numPlayers").get();
  const keep = [...(KEEP_TOURNAMENTS[scriptTarget.target] ?? [])];
  if (scriptTarget.target !== "prod") {
    all.docs.filter((doc) => str(doc.get("name")).startsWith(KEEP_BY_NAME)).forEach((doc) => keep.push(doc.id));
  }
  const realIds = new Set(built.map((item) => item.tournament.id));
  console.log(`${applyChanges ? "Applying" : "Previewing"} the rebuild with only the real tournaments on ${firebaseProjectId} (${scriptTarget.target}).`);
  console.log(`\nKept as they are (${keep.length}):`);
  for (const id of keep) {
    const doc = all.docs.find((item) => item.id === id);
    if (doc == null) throw new Error(`The tournament to keep ${id} does not exist`);
    console.log(`  ${id} | ${doc.get("name")} | ${doc.get("eventStartDate")}`);
  }
  const toDelete = all.docs.filter((doc) => !keep.includes(doc.id));
  console.log(`\nDeleted with their statistics (${toDelete.length}):`);
  for (const doc of toDelete) {
    console.log(`  ${doc.id} | ${doc.get("name")} | ${doc.get("eventStartDate")} | ${doc.get("numPlayers")} players${realIds.has(doc.id) ? " | built again below" : ""}`);
  }

  const emaIds = [...new Set(built.flatMap((item) => item.players.map((player) => player.emaId)).filter((id): id is string => id != null))];
  const registry = new Map<string, EmaRecord>();
  for (let start = 0; start < emaIds.length; start += 100) {
    const docs = await db.getAll(...emaIds.slice(start, start + 100).map((id) => db.collection(EMA_PLAYER_REGISTRY_COLLECTION).doc(id)));
    docs.filter((doc) => doc.exists).forEach((doc) => registry.set(doc.id, {
      name: `${str(doc.get("firstName"))} ${str(doc.get("lastName"))}`.trim(),
      country: str(doc.get("country")).toUpperCase(),
    }));
  }
  // Staging copies from production the records it lacks (Ernesto adds them in production). Production is only read.
  const PRODUCTION_PROJECT = "mahjong-tournament-suite";
  const prodDb = firebaseProjectId === PRODUCTION_PROJECT ? null : getFirestore(initializeApp({ projectId: PRODUCTION_PROJECT }, "production"));
  if (copyUpcoming && prodDb == null) throw new Error("--copy-upcoming is only for staging: production already has the 6th MMC.");
  const fromProduction: DocumentSnapshot[] = [];
  const lacking = emaIds.filter((id) => !registry.has(id));
  if (lacking.length && prodDb != null) {
    const docs = await prodDb.getAll(...lacking.map((id) => prodDb.collection(EMA_PLAYER_REGISTRY_COLLECTION).doc(id)));
    for (const doc of docs.filter((item) => item.exists)) {
      fromProduction.push(doc);
      registry.set(doc.id, { name: `${str(doc.get("firstName"))} ${str(doc.get("lastName"))}`.trim(), country: str(doc.get("country")).toUpperCase() });
    }
    console.log(`\nEMA registry records copied from production (${fromProduction.length}): ${fromProduction.map((doc) => doc.id).join(", ") || "none"}`);
  }
  // Players no longer active never come from the EMA website; the old app's registry has them (Ernesto, 19-dic-2026).
  const fromOldRegistry: Array<{ emaId: string; firstName: string; lastName: string; country: string }> = [];
  const stillLacking = emaIds.filter((id) => !registry.has(id));
  if (stillLacking.length) {
    const old = parseInsertRows(readSql(join(sourceDir!, "dbo.DBEmaPlayers.Table.sql")), "DBEmaPlayers");
    for (const emaId of stillLacking) {
      const row = old.find((item) => str(item.EmaPlayerEmaNumber).padStart(8, "0") === emaId);
      const country = row == null ? undefined : EMA_COUNTRY_CODES[str(row.EmaPlayerCountryName)];
      if (row == null || country == null) continue;
      const record = { emaId, firstName: str(row.EmaPlayerName).toUpperCase(), lastName: str(row.EmaPlayerLastName).toUpperCase(), country };
      fromOldRegistry.push(record);
      registry.set(emaId, { name: `${record.firstName} ${record.lastName}`, country });
    }
    console.log(`\nEMA registry records added from the old app's registry (${fromOldRegistry.length}):`);
    fromOldRegistry.forEach((record) => console.log(`  ${record.emaId} | ${record.firstName} ${record.lastName} | ${record.country}`));
  }
  const problems: string[] = [];

  const summary: ScriptSummary = { target: scriptTarget.target, deleted: toDelete.length };
  console.log("\nBuilt from the real data:");
  for (const item of built) {
    const counts = { hands: 0, totals: 0, totalsWithHands: 0 };
    item.tables.forEach((table) => { counts[table.kind] += 1; });
    const recorded = item.tables.reduce((sum, table) => sum + table.recordedHands, 0);
    const withEma = item.players.filter((player) => player.emaId != null && registry.has(player.emaId)).length;
    const missing = item.players.filter((player) => player.emaId == null || !registry.has(player.emaId)).map((player) => player.emaId ?? `player ${player.id} without a number`);
    if (missing.length) problems.push(`${item.tournament.id}: ${missing.join(", ")}`);
    const nonZero = item.tables.filter((table) => SEATS.reduce((sum, seat) => sum + Number(table.fields[`player${seat}Score`]), 0) !== 0).length;
    console.log(`  ${item.tournament.id} | ${item.tournament.name} | ${item.tournament.start}`);
    console.log(`    ${item.players.length} players (${withEma} with their EMA number${missing.length ? `; not in the EMA registry: ${missing.join(", ")}` : ""}), ` +
      `${item.teams.length} teams, ${item.tournament.numRounds} rounds, ${item.tables.length} tables.`);
    console.log(`    ${recorded} recorded hands. ${counts.hands} tables count their hands; ${counts.totalsWithHands} count their signed totals and keep ` +
      `their hands for the hand statistics; ${counts.totals} have only totals.${nonZero ? ` ${nonZero} have signed totals that do not add up to zero.` : ""}`);
    summary[`${item.tournament.id}.hands`] = recorded;
    for (const player of item.players) {
      const record = player.emaId == null ? undefined : registry.get(player.emaId);
      if (record == null) continue;
      const changes = [
        record.name.toLowerCase() !== player.name.toLowerCase() ? `name "${player.name}" -> "${record.name}"` : "",
        record.country !== player.country ? `country ${player.country || "?"} -> ${record.country}` : "",
      ].filter(Boolean);
      if (changes.length) console.log(`    player ${player.id} (${player.emaId}): ${changes.join(", ")} (from the EMA registry)`);
    }
  }

  if (problems.length) {
    console.log(`\nEvery player must have an EMA number in the EMA registry. Missing:\n  ${problems.join("\n  ")}`);
    if (applyChanges) throw new Error("Nothing was written: some players are not in the EMA registry.");
  }

  if (copyUpcoming) await copyUpcomingFromProduction(prodDb!, false);

  if (!applyChanges) {
    console.log("\nRun again with --apply to write it. It saves a backup of every tournament first.");
    return summary;
  }

  console.log(`\nWriting. It takes several minutes (the backup and the statistics are the slow part): wait for the prompt and do not run it again.`);
  console.log("Saving the backup…");
  const backupFolder = `backups/rebuild-real-${new Date().toISOString().replace(/[:.]/g, "-")}`;
  for (const doc of all.docs) {
    const json = JSON.stringify(await documentTree(doc.ref));
    await storage.file(`${backupFolder}/tournaments/${doc.id}.json`).save(json, { contentType: "application/json", resumable: false });
    console.log(`  backup of ${doc.id}: ${Math.round(json.length / 1024)} KB`);
  }
  console.log(`Backup in gs://${storage.name}/${backupFolder}/.`);
  summary.backup = backupFolder;

  for (const record of fromOldRegistry) {
    await db.collection(EMA_PLAYER_REGISTRY_COLLECTION).doc(record.emaId).set({
      firstName: record.firstName, lastName: record.lastName, country: record.country,
      createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp(),
    });
    console.log(`  EMA registry: added ${record.emaId} from the old app's registry`);
  }
  for (const doc of fromProduction) {
    // Without the photo: its URL points to the production bucket.
    await db.collection(EMA_PLAYER_REGISTRY_COLLECTION).doc(doc.id).set({ ...doc.data(), photoUrl: null, photoSourceEtag: null, updatedAt: FieldValue.serverTimestamp() });
    console.log(`  EMA registry: copied ${doc.id} from production`);
  }
  console.log("Deleting…");
  for (const doc of toDelete) {
    if (realIds.has(doc.id)) {
      // Its logo file, if any, stays in the bucket: only the documents go.
      await removeTournamentStats(doc.id);
      await db.recursiveDelete(doc.ref);
    } else {
      await deleteTournament(doc.id);
    }
    console.log(`  deleted ${doc.id}`);
  }
  for (const item of built) {
    console.log(`${item.tournament.id}: writing…`);
    await writeTournament(item, registry);
    console.log(`${item.tournament.id}: written. Rebuilding its statistics…`);
    await refreshTournamentStats(item.tournament.id);
    console.log(`${item.tournament.id}: statistics rebuilt.`);
  }
  if (copyUpcoming) await copyUpcomingFromProduction(prodDb!, true);
  await bumpGlobalDataVersion("tournaments");
  if (fromProduction.length || fromOldRegistry.length) await bumpGlobalDataVersion("emaPlayers");
  return summary;
}

runScript("rebuildRealTournaments", main, applyChanges);
