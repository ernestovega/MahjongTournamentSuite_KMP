import { scriptTarget } from "./useScriptTarget";

import { auth, db, firebaseProjectId } from "../firebase";
import { getGlobalUserRole } from "../models/globalRole";
import { bumpGlobalDataVersion } from "../services/dataVersionsService";
import { setGlobalUserRole } from "../services/usersService";
import { runScript, type ScriptSummary } from "./scriptRun";
import { TESTERS, type TesterClub } from "./testers";

/**
 * Gives the testers the role of testers.ts (Ernesto, 14-dic-2026): he is the only super admin, the other admins are club
 * admins of their association. It also lists every other super admin, and changes none of them.
 *
 *   npm run set:tester-roles -- --target=<staging|prod> [--madrid=<organization id>] [--valencia=<organization id>] [--apply]
 *
 * The association of each club is mahjong-madrid or mahjong-valencia (realOrganizations.ts); without it, the only
 * organization whose name has "madrid" or "valencia"; with several, pass its id.
 */
const args = process.argv.slice(2);
const applyChanges = args.includes("--apply");
const option = (name: string) => args.find((arg) => arg.startsWith(`--${name}=`))?.slice(name.length + 3).trim() ?? "";

runScript("setTesterRoles", async (): Promise<ScriptSummary> => {
  if (scriptTarget.target === "emulator") throw new Error("setTesterRoles runs on --target=staging or --target=prod.");
  const organizations = await db.collection("organizations").select("name", "type").get();
  console.log(`== Organizations of ${firebaseProjectId}`);
  organizations.docs.forEach((doc) => console.log(`  ${doc.id} | ${doc.get("name")} | ${doc.get("type") ?? "CLUB"}`));

  const clubOf = (club: TesterClub): string | null => {
    const given = option(club);
    if (given !== "") return organizations.docs.some((doc) => doc.id === given) ? given : null;
    const association = `mahjong-${club}`;
    if (organizations.docs.some((doc) => doc.id === association)) return association;
    const matches = organizations.docs.filter((doc) => String(doc.get("name") ?? "").toLowerCase().includes(club));
    return matches.length === 1 ? matches[0].id : null;
  };
  const clubs = { madrid: clubOf("madrid"), valencia: clubOf("valencia") };
  console.log(`Associations: madrid ${clubs.madrid ?? "(not found or several: pass --madrid=<id>)"}, valencia ${
    clubs.valencia ?? "(not found or several: pass --valencia=<id>)"}`);

  const mode = applyChanges ? "" : " (preview)";
  const testerUids = new Set<string>();
  let changed = 0;
  console.log("\n== Testers");
  for (const tester of TESTERS) {
    const uid = String((await db.doc(`emaIdIndex/${tester.emaId}`).get()).get("uid") ?? "");
    const user = uid ? await auth.getUser(uid).catch(() => null) : null;
    if (user == null) {
      console.log(`  ${tester.emaId} ${tester.name}: no account`);
      continue;
    }
    testerUids.add(user.uid);
    const current = getGlobalUserRole(user);
    const currentOrgs = ((await db.doc(`users/${user.uid}`).get()).get("adminOrganizations") ?? []) as string[];
    const org = tester.club ? clubs[tester.club] : null;
    const wanted = tester.role === "keep" ? current : tester.role;
    const wantedOrgs = wanted === "CLUB_ADMIN" ? (tester.club ? (org ? [org] : null) : currentOrgs) : [];
    const same = wanted === current && JSON.stringify([...currentOrgs].sort()) === JSON.stringify([...(wantedOrgs ?? [])].sort());
    const now = `${current}${currentOrgs.length > 0 ? ` ${currentOrgs.join(",")}` : ""}`;
    if (wantedOrgs == null) {
      console.log(`  ${tester.emaId} ${tester.name}: ${now} -> CLUB_ADMIN of ${tester.club}, but that association is unknown: skipped`);
      continue;
    }
    console.log(`  ${tester.emaId} ${tester.name}: ${same ? `${now}, OK` : `${now} -> ${wanted} ${wantedOrgs.join(",")}${mode}`}`);
    if (same || !applyChanges) continue;
    await setGlobalUserRole(user.uid, wanted, wantedOrgs);
    changed += 1;
  }

  console.log("\n== Other super admins (not changed)");
  let pageToken: string | undefined;
  do {
    const page = await auth.listUsers(1000, pageToken);
    page.users.filter((user) => !testerUids.has(user.uid) && user.customClaims?.superAdmin === true)
      .forEach((user) => console.log(`  ${user.uid} | ${(user.email ?? "").replace(/^(.).*?(\+[^@]*)?@(.).*$/, "$1***$2@$3***")}`));
    pageToken = page.pageToken;
  } while (pageToken);

  if (changed > 0) await bumpGlobalDataVersion("users");
  console.log(`\n${changed} testers changed${mode}.`);
  return { project: firebaseProjectId, changed };
}, applyChanges);
