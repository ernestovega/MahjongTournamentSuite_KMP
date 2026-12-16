import { scriptTarget } from "./useScriptTarget";

import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { dirname } from "node:path";
import { FieldValue } from "firebase-admin/firestore";

import { db, firebaseProjectId, storage } from "../firebase";
import { bumpGlobalDataVersion } from "../services/dataVersionsService";
import { forgetOrganizations, parseWebsite, saveOrganizationLogo } from "../services/organizationsService";
import { sharp } from "../services/lazyModules";
import { FALLBACK_ORGANIZER, mainColorOf, REAL_ORGANIZATIONS, REPLACED_SEED_ORGANIZATIONS, realLogoAsset, type RealOrganization } from "./realOrganizations";
import { runScript, type ScriptSummary } from "./scriptRun";

/**
 * Writes the real Spanish associations of realOrganizations.ts (Ernesto, 14-dic-2026), and moves to them the tournaments
 * and the club admins of the test organizations that stood for them (Madrid, the federation, Asturias). Those test
 * organizations are deleted when nothing uses them any more. Every other organization is deleted too (Ernesto,
 * 14-dic-2026): its tournaments keep their other organizers, or get the federation when none is left, and its club
 * admins lose it. The game days create their clubs again when they need them.
 *
 *   npm run seed:real-organizations -- --target=<staging|prod> [--replace-logos=<id>,<id>] [--logos-only] [--apply]
 *
 * --replace-logos puts the logo of the assets again in those associations, after the asset changed.
 * --logos-only changes only the logos of --replace-logos (Ernesto, 16-dic-2026): no association is created or filled,
 * and no organization is moved or deleted.
 * An organization that already exists keeps what an admin changed: only an empty web site or a missing logo is filled.
 * A logo that is not in assets/organizations yet is downloaded from its source, made small and saved there, to commit it.
 */
const args = process.argv.slice(2);
const applyChanges = args.includes("--apply");
const replacedLogos = new Set((args.find((arg) => arg.startsWith("--replace-logos="))?.slice("--replace-logos=".length) ?? "")
  .split(",").map((id) => id.trim()).filter((id) => id !== ""));
const logosOnly = args.includes("--logos-only");
const LOGO_SIZE = 256;
const FALLBACK_COLOR = "#B71C1C";

/** The PNG logo of an association: the asset, or the published one, made small and saved as the asset. */
async function logoOf(organization: RealOrganization): Promise<Buffer | null> {
  const asset = realLogoAsset(organization.id);
  if (existsSync(asset)) return readFileSync(asset);
  if (!/^https?:\/\//.test(organization.logoSource)) return null;
  try {
    const response = await fetch(organization.logoSource, { signal: AbortSignal.timeout(30_000) });
    if (!response.ok) throw new Error(`HTTP ${response.status}`);
    const png = await sharp()(Buffer.from(await response.arrayBuffer()))
      .resize(LOGO_SIZE, LOGO_SIZE, { fit: "inside", withoutEnlargement: true })
      .png({ compressionLevel: 9 })
      .toBuffer();
    mkdirSync(dirname(asset), { recursive: true });
    writeFileSync(asset, png);
    console.log(`    logo downloaded and saved in ${asset}`);
    return png;
  } catch (error) {
    console.log(`    logo NOT downloaded (${(error as Error).message}): it stays without logo`);
    return null;
  }
}

runScript("seedRealOrganizations", async (): Promise<ScriptSummary> => {
  if (scriptTarget.target === "emulator") throw new Error("seedRealOrganizations runs on --target=staging or --target=prod.");
  if (logosOnly && replacedLogos.size === 0) throw new Error("--logos-only needs --replace-logos=<id>,<id>.");
  console.log(`== Associations of ${firebaseProjectId}${applyChanges ? "" : " (preview: add --apply to write)"}`);
  let created = 0;
  let filled = 0;
  for (const organization of REAL_ORGANIZATIONS) {
    if (logosOnly && !replacedLogos.has(organization.id)) continue;
    const ref = db.doc(`organizations/${organization.id}`);
    const stored = await ref.get();
    const website = parseWebsite(organization.website);
    const png = await logoOf(organization);
    const color = organization.primaryColor ?? (png ? await mainColorOf(png) : null) ?? FALLBACK_COLOR;
    if (!stored.exists && logosOnly) {
      console.log(`  ${organization.id}: not stored, left as it is (--logos-only)`);
      continue;
    }
    if (!stored.exists) {
      console.log(`  ${organization.id} | ${organization.name} | ${organization.type} | ${color} | ${website} | ${png ? "logo" : "NO logo"}: create`);
      created += 1;
      if (!applyChanges) continue;
      const logo = png ? await saveOrganizationLogo(organization.id, "image/png", png.toString("base64")) : null;
      await ref.set({
        name: organization.name,
        type: organization.type,
        country: organization.country,
        primaryColor: color,
        place: { mapUrl: "", name: "", address: "", city: "" },
        website,
        logoUrl: logo?.url ?? null,
        logoPath: logo?.path ?? null,
        logoHash: logo?.hash ?? null,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
      continue;
    }
    const update: Record<string, unknown> = {};
    if (!logosOnly && String(stored.get("website") ?? "") === "") update.website = website;
    const hasLogo = String(stored.get("logoPath") ?? "") !== "" && !replacedLogos.has(organization.id);
    console.log(`  ${organization.id} | ${String(stored.get("name"))}: exists${
      Object.keys(update).length > 0 ? ", fill the web site" : ""}${!hasLogo && png ? ", add the logo" : ""}`);
    if (Object.keys(update).length === 0 && (hasLogo || png == null)) continue;
    filled += 1;
    if (!applyChanges) continue;
    if (!hasLogo && png) {
      const logo = await saveOrganizationLogo(organization.id, "image/png", png.toString("base64"));
      Object.assign(update, { logoUrl: logo.url, logoPath: logo.path, logoHash: logo.hash });
      const oldPath = String(stored.get("logoPath") ?? "").trim();
      if (oldPath !== "" && oldPath !== logo.path) await storage.file(oldPath).delete({ ignoreNotFound: true }).catch(() => undefined);
    }
    await ref.update({ ...update, updatedAt: FieldValue.serverTimestamp() });
  }

  if (logosOnly) {
    if (applyChanges && filled > 0) {
      forgetOrganizations();
      await bumpGlobalDataVersion("tournaments");
    }
    console.log(`\n${applyChanges ? "Done" : "Preview"}: ${filled} logos replaced (--logos-only).`);
    return { project: firebaseProjectId, created, filled, moved: 0, deleted: 0 };
  }

  console.log("\n== Test organizations replaced by an association");
  let moved = 0;
  let deleted = 0;
  for (const [oldId, newId] of Object.entries(REPLACED_SEED_ORGANIZATIONS)) {
    const old = await db.doc(`organizations/${oldId}`).get();
    const tournaments = await db.collection("tournaments").where("organizerIds", "array-contains", oldId).get();
    const admins = await db.collection("users").where("adminOrganizations", "array-contains", oldId).get();
    console.log(`  ${oldId}${old.exists ? ` (${String(old.get("name"))})` : " (not stored)"} -> ${newId}: ${
      tournaments.size} tournaments, ${admins.size} club admins`);
    tournaments.docs.forEach((doc) => console.log(`    tournament ${doc.id} | ${String(doc.get("name") ?? "")}`));
    admins.docs.forEach((doc) => console.log(`    club admin ${doc.id}`));
    const replace = (ids: unknown): string[] => [...new Set((Array.isArray(ids) ? ids.map(String) : [])
      .map((id) => (id === oldId ? newId : id)))];
    moved += tournaments.size + admins.size;
    if (old.exists) deleted += 1;
    if (!applyChanges) continue;
    for (const doc of tournaments.docs) {
      await doc.ref.update({ organizerIds: replace(doc.get("organizerIds")), updatedAt: FieldValue.serverTimestamp() });
    }
    for (const doc of admins.docs) {
      await doc.ref.update({ adminOrganizations: replace(doc.get("adminOrganizations")), updatedAt: FieldValue.serverTimestamp() });
    }
    if (old.exists) {
      await old.ref.delete();
      console.log(`    deleted ${oldId}`);
    }
  }

  console.log("\n== Other organizations: deleted");
  const kept = new Set([...REAL_ORGANIZATIONS.map((item) => item.id), ...Object.keys(REPLACED_SEED_ORGANIZATIONS)]);
  const others = (await db.collection("organizations").get()).docs.filter((doc) => !kept.has(doc.id));
  if (others.length === 0) console.log("  none");
  for (const other of others) {
    const tournaments = await db.collection("tournaments").where("organizerIds", "array-contains", other.id).get();
    const admins = await db.collection("users").where("adminOrganizations", "array-contains", other.id).get();
    console.log(`  ${other.id} | ${String(other.get("name") ?? "")}: ${tournaments.size} tournaments, ${admins.size} club admins`);
    const organizersAfter = (ids: unknown): string[] => {
      const left = (Array.isArray(ids) ? ids.map(String) : []).filter((id) => id !== other.id);
      return left.length > 0 ? left : [FALLBACK_ORGANIZER];
    };
    tournaments.docs.forEach((doc) => console.log(`    tournament ${doc.id} | ${String(doc.get("name") ?? "")} -> [${
      organizersAfter(doc.get("organizerIds")).join(", ")}]`));
    admins.docs.forEach((doc) => console.log(`    club admin ${doc.id} loses it`));
    deleted += 1;
    moved += tournaments.size + admins.size;
    if (!applyChanges) continue;
    for (const doc of tournaments.docs) {
      await doc.ref.update({ organizerIds: organizersAfter(doc.get("organizerIds")), updatedAt: FieldValue.serverTimestamp() });
    }
    for (const doc of admins.docs) {
      await doc.ref.update({ adminOrganizations: FieldValue.arrayRemove(other.id), updatedAt: FieldValue.serverTimestamp() });
    }
    await other.ref.delete();
    const logoPath = String(other.get("logoPath") ?? "").trim();
    if (logoPath !== "") await storage.file(logoPath).delete({ ignoreNotFound: true }).catch(() => undefined);
  }

  if (applyChanges) {
    forgetOrganizations();
    await bumpGlobalDataVersion("tournaments");
  }
  console.log(`\n${applyChanges ? "Done" : "Preview"}: ${created} created, ${filled} filled, ${moved} references moved, ${deleted} organizations deleted.`);
  return { project: firebaseProjectId, created, filled, moved, deleted };
}, applyChanges);
