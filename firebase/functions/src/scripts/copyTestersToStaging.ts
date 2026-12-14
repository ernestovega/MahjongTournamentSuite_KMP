import { scriptTarget } from "./useScriptTarget";

import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";

import { auth, db, firebaseProjectId } from "../firebase";
import { bumpGlobalDataVersion } from "../services/dataVersionsService";
import { setAccountEmaId } from "../services/playerAccountsService";
import { createUserProfile, setGlobalUserRole } from "../services/usersService";
import { SCRIPT_TARGETS } from "./scriptTarget";
import { runScript, type ScriptSummary } from "./scriptRun";
import { TESTER_EMA_IDS } from "./testers";

/**
 * Gives every tester (testers.ts) an account in staging with their EMA number, like in production (Ernesto,
 * 14-dic-2026). It reads the account of each number in production (email, alias, super admin) and only reads there.
 * In staging it uses the account with that email, or makes one with the uid of production and no password (the
 * tester chooses one with "Forgot password"). It sends no email. An account of staging that holds the number
 * already is set free first.
 *
 * Run it as an owner of both projects, from firebase/functions:
 *   npm run build && node lib/scripts/copyTestersToStaging.js --target=staging           (preview)
 *   npm run build && node lib/scripts/copyTestersToStaging.js --target=staging --apply   (write)
 * --find="first last" only looks for a person in the EMA registry of production, with the account of each match, to
 * add a new tester to testers.ts and to TESTER_ACCOUNTS of seedTestTournaments.ts.
 */
const applyChanges = process.argv.includes("--apply");
const find = process.argv.find((arg) => arg.startsWith("--find="))?.slice("--find=".length).trim() ?? "";

/** Lower case and without accents, to compare names. */
function plain(text: string): string {
  return text.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase();
}

runScript("copyTestersToStaging", async (): Promise<ScriptSummary> => {
  if (scriptTarget.target !== "staging") throw new Error("copyTestersToStaging writes only to --target=staging.");
  const prod = initializeApp({ projectId: SCRIPT_TARGETS.prod }, "production");
  const prodAuth = getAuth(prod);
  const prodDb = getFirestore(prod);
  const mode = applyChanges ? "" : " (preview)";
  let changed = 0;

  if (find !== "") {
    const words = plain(find).split(/\s+/).filter((word) => word !== "");
    const registry = await prodDb.collection("emaPlayerRegistry").select("firstName", "lastName", "country").get();
    const matches = registry.docs.filter((doc) => {
      const name = plain(`${doc.get("firstName") ?? ""} ${doc.get("lastName") ?? ""}`);
      return words.every((word) => name.includes(word));
    });
    console.log(`Players of production that match "${find}": ${matches.length}.`);
    for (const doc of matches) {
      const uid = String((await prodDb.doc(`emaIdIndex/${doc.id}`).get()).get("uid") ?? "");
      console.log(`  ${doc.id} | ${doc.get("firstName")} ${doc.get("lastName")} | ${doc.get("country")} | account ${uid || "none"}`);
    }
    return { matches: matches.length };
  }

  for (const emaId of TESTER_EMA_IDS) {
    const prodUid = String((await prodDb.doc(`emaIdIndex/${emaId}`).get()).get("uid") ?? "");
    if (prodUid === "") {
      console.log(`${emaId}: no account in production, skipped.`);
      continue;
    }
    const [prodUser, prodProfile] = await Promise.all([prodAuth.getUser(prodUid), prodDb.doc(`users/${prodUid}`).get()]);
    const email = (prodUser.email ?? "").toLowerCase();
    if (email === "") {
      console.log(`${emaId}: the production account has no email, skipped.`);
      continue;
    }
    const alias = String(prodProfile.get("alias") ?? "");
    const superAdmin = (prodUser.customClaims ?? {}).superAdmin === true;

    const byEmail = await auth.getUserByEmail(email).catch(() => null);
    const holderUid = String((await db.doc(`emaIdIndex/${emaId}`).get()).get("uid") ?? "");
    const uid = byEmail?.uid ?? prodUid;
    const linked = holderUid === uid && (await db.doc(`users/${uid}`).get()).get("emaId") === emaId;
    const steps = [
      byEmail == null ? "create account" : null,
      holderUid !== "" && holderUid !== uid ? `free the number from ${holderUid}` : null,
      linked ? null : "link the EMA number",
      superAdmin && (byEmail?.customClaims ?? {}).superAdmin !== true ? "make super admin" : null,
    ].filter((step): step is string => step != null);
    console.log(`${emaId} (${alias || "no alias"}): ${steps.length === 0 ? "OK" : steps.join(", ")}${steps.length > 0 ? mode : ""}`);
    if (steps.length === 0 || !applyChanges) continue;
    changed += 1;

    if (byEmail == null) {
      await auth.createUser({ uid, email, emailVerified: true });
      await createUserProfile(uid, email, alias);
    }
    if (holderUid !== "" && holderUid !== uid) {
      const holderExists = await auth.getUser(holderUid).then(() => true, () => false);
      if (holderExists) await setAccountEmaId({ uid: holderUid, emaId: null });
      else await db.doc(`emaIdIndex/${emaId}`).delete();
    }
    if (!linked) await setAccountEmaId({ uid, emaId });
    if (superAdmin && (byEmail?.customClaims ?? {}).superAdmin !== true) await setGlobalUserRole(uid, "SUPER_ADMIN");
  }
  if (changed > 0) await bumpGlobalDataVersion("users");
  console.log(`${changed} testers changed in ${firebaseProjectId}${mode}.`);
  return { project: firebaseProjectId, changed };
}, applyChanges);
