import { scriptTarget } from "./useScriptTarget";

import { join } from "node:path";
import { FieldValue, type DocumentReference } from "firebase-admin/firestore";
import { db, firebaseProjectId, storage } from "../firebase";
import { bumpGlobalDataVersion, tableVersionUpdate, tournamentVersionUpdate } from "../services/dataVersionsService";
import { refreshTournamentStats } from "../services/statisticsStore";
import { handsCopyUpdate } from "../services/tableManagerService";
import { parseInsertRows, planTable, readSql, SEATS, str, type Data, type TablePlan } from "./legacyMadridPlan";
import { runScript, type ScriptSummary } from "./scriptRun";

/**
 * Puts back in the legacy Madrid tournaments only what the old app recorded, nothing more and nothing less
 * (Ernesto, 18-dic-2026).
 *
 * In November the statistics seed invented hands for these tournaments, so that the invented hands added up to the
 * real totals of each table. This script reads the SQL scripts of the old app and rewrites every table:
 * - A table whose recorded hands add up exactly to its recorded totals keeps those hands and counts them.
 * - Any other table keeps only its recorded totals, as a manual totals table. With --keep-unmatched-hands the recorded
 *   hands of a table that do not add up to its totals stay stored (the app ignores them in a totals table); without it
 *   such a table has no hands.
 * Seats and totals always come from the old app. Then it rebuilds the statistics of the three tournaments.
 *
 * The SQL scripts hold player names, so they are not in this public repository: pass the folder of the 2025 export,
 * which holds every tournament of the old database (dbo.DBTables.Table.sql and dbo.DBHands.Table.sql).
 *
 *   npm run restore:legacy-madrid -- --target=prod --source=/Users/ernestovega/Downloads/5thMMC2025Scripts [--apply]
 *
 * Without --apply it only reports what it would change. With --apply it first saves a backup of the three
 * tournaments in the bucket, under backups/.
 */

const applyChanges = process.argv.includes("--apply");
const keepUnmatchedHands = process.argv.includes("--keep-unmatched-hands");
const sourceDir = process.argv.find((arg) => arg.startsWith("--source="))?.slice("--source=".length);

/** Tournament of production -> tournament id in the old database. */
const LEGACY_TOURNAMENTS: Record<string, number> = {
  "legacy-madrid-2017": 2,
  "legacy-madrid-2018": 3,
  "legacy-madrid-2025": 5,
};

/** True when a stored hand has any result data. */
function hasData(hand: Data): boolean {
  return ["playerWinnerId", "playerLooserId", "handScore", "playerEastPenalty", "playerSouthPenalty", "playerWestPenalty", "playerNorthPenalty"]
    .some((field) => str(hand[field]) !== "");
}

const HAND_FIELDS = ["playerWinnerId", "playerLooserId", "handScore", "isChickenHand", "playerEastPenalty", "playerSouthPenalty", "playerWestPenalty", "playerNorthPenalty"];

function sameHand(a: Data | undefined, b: Data): boolean {
  if (a == null) return !hasData(b);
  return HAND_FIELDS.every((field) => (field === "isChickenHand" ? Boolean(a[field]) === Boolean(b[field]) : str(a[field]) === str(b[field])));
}

// -- Backup ----------------------------------------------------------------------------------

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

// -- Main ------------------------------------------------------------------------------------

async function main(): Promise<ScriptSummary> {
  if (sourceDir == null || sourceDir === "") throw new Error("Pass --source=<folder of the 2025 export of the old database>");
  const tableRows = parseInsertRows(readSql(join(sourceDir, "dbo.DBTables.Table.sql")), "DBTables");
  const handRows = parseInsertRows(readSql(join(sourceDir, "dbo.DBHands.Table.sql")), "DBHands");
  console.log(`${applyChanges ? "Applying" : "Previewing"} the real data of the legacy Madrid tournaments on ${firebaseProjectId} (${scriptTarget.target}).`);
  console.log(keepUnmatchedHands
    ? "Recorded hands that do not add up to the totals of their table stay stored, ignored by the totals."
    : "Recorded hands that do not add up to the totals of their table are removed: those tables keep only their totals.");

  const plans = new Map<string, TablePlan[]>();
  const summary: ScriptSummary = { target: scriptTarget.target, keepUnmatchedHands };
  let problems = 0;

  for (const [tournamentId, legacyId] of Object.entries(LEGACY_TOURNAMENTS)) {
    const tournamentRef = db.collection("tournaments").doc(tournamentId);
    const tournament = await tournamentRef.get();
    if (!tournament.exists) throw new Error(`${tournamentId} does not exist on ${firebaseProjectId}`);
    const sqlTables = tableRows.filter((row) => Number(row.TableTournamentId) === legacyId);
    const sqlHands = handRows.filter((row) => Number(row.HandTournamentId) === legacyId);
    const tablePlans = sqlTables.map((table) => planTable(
      table,
      sqlHands.filter((hand) => hand.HandRoundId === table.TableRoundId && hand.HandTableId === table.TableId),
      keepUnmatchedHands,
    ));
    plans.set(tournamentId, tablePlans);

    const storedTables = await tournamentRef.collection("tables").get();
    const stored = new Map(storedTables.docs.map((doc) => [doc.id, doc]));
    let invented = 0, changedRealHands = 0, storedWithData = 0, tablesChanged = 0, extraTables = 0;
    for (const id of stored.keys()) if (!tablePlans.some((plan) => plan.docId === id)) extraTables += 1;
    for (const plan of tablePlans) {
      const doc = stored.get(plan.docId);
      if (doc == null) {
        console.log(`  ! ${tournamentId}/${plan.docId} is missing on ${firebaseProjectId}`);
        problems += 1;
        continue;
      }
      const storedIds = ((doc.get("playerIds") as unknown[] | undefined) ?? []).map(Number).sort((a, b) => a - b).join(",");
      if (storedIds !== [...plan.playerIds].sort((a, b) => a - b).join(",")) {
        console.log(`  ! ${tournamentId}/${plan.docId}: players ${storedIds} on ${firebaseProjectId}, ${plan.playerIds.join(",")} in the old database`);
        problems += 1;
      }
      const storedHands = new Map((await doc.ref.collection("hands").get()).docs.map((hand) => [Number(hand.id), hand.data()]));
      let tableChanged = false;
      for (const [handId, hand] of storedHands) {
        if (!hasData(hand)) continue;
        storedWithData += 1;
        const planned = plan.hands.find((item) => Number(item.handId) === handId);
        if (planned == null || !hasData(planned)) {
          invented += 1;
          tableChanged = true;
        } else if (!sameHand(planned, hand)) {
          changedRealHands += 1;
          tableChanged = true;
        }
      }
      for (const planned of plan.hands) {
        if (hasData(planned) && !hasData(storedHands.get(Number(planned.handId)) ?? {})) tableChanged = true;
      }
      const totalsField = (field: string) => str(doc.get(field));
      if (Boolean(doc.get("useTotalsOnly")) !== Boolean(plan.fields.useTotalsOnly) ||
        SEATS.some((seat) => totalsField(`player${seat}Score`) !== str(plan.fields[`player${seat}Score`])) ||
        SEATS.some((seat) => totalsField(`player${seat}Id`) !== str(plan.fields[`player${seat}Id`]))) {
        tableChanged = true;
      }
      if (tableChanged) tablesChanged += 1;
    }
    const counts = { hands: 0, totals: 0, totalsWithIgnoredHands: 0 };
    tablePlans.forEach((plan) => { counts[plan.kind] += 1; });
    const realHands = tablePlans.filter((plan) => plan.kind !== "totals").reduce((sum, plan) => sum + plan.recordedHands, 0);
    const recordedTotal = tablePlans.reduce((sum, plan) => sum + plan.recordedHands, 0);
    console.log(`\n${tournamentId} (${tournament.get("name")}): ${tablePlans.length} tables in the old database, ${storedTables.size} on ${firebaseProjectId}.`);
    console.log(`  old database: ${recordedTotal} recorded hands; ${counts.hands} tables whose hands add up to their totals, ` +
      `${tablePlans.length - counts.hands} tables with totals only${counts.totalsWithIgnoredHands ? ` (${counts.totalsWithIgnoredHands} keep their ignored hands)` : ""}.`);
    console.log(`  now on ${firebaseProjectId}: ${storedWithData} hands with data, of which ${invented} are not in the old database and ${changedRealHands} differ from it.`);
    console.log(`  after: ${realHands} stored hands${counts.totalsWithIgnoredHands ? "" : ", all counted"}; ${tablesChanged} tables change.`);
    if (extraTables > 0) {
      console.log(`  ! ${extraTables} tables on ${firebaseProjectId} are not in the old database; they stay as they are.`);
      problems += 1;
    }
    summary[`${tournamentId}.invented`] = invented;
    summary[`${tournamentId}.realHands`] = realHands;
    summary[`${tournamentId}.handTables`] = counts.hands;
  }

  if (problems > 0) throw new Error(`${problems} problems: nothing was written`);
  if (!applyChanges) {
    console.log("\nRun again with --apply to write it. It saves a backup first.");
    return summary;
  }

  const backupFolder = `backups/legacy-madrid-${new Date().toISOString().replace(/[:.]/g, "-")}`;
  for (const tournamentId of plans.keys()) {
    const json = JSON.stringify(await documentTree(db.collection("tournaments").doc(tournamentId)));
    await storage.file(`${backupFolder}/tournaments/${tournamentId}.json`).save(json, { contentType: "application/json", resumable: false });
    console.log(`  backup of ${tournamentId}: ${Math.round(json.length / 1024)} KB`);
  }
  console.log(`Backup in gs://${storage.name}/${backupFolder}/.`);
  summary.backup = backupFolder;

  for (const [tournamentId, tablePlans] of plans) {
    const tournamentRef = db.collection("tournaments").doc(tournamentId);
    for (const plan of tablePlans) {
      const tableRef = tournamentRef.collection("tables").doc(plan.docId);
      const [tableDoc, storedHands] = await Promise.all([tableRef.get(), tableRef.collection("hands").get()]);
      const version = Number(tableDoc.get("version") ?? 0) + 1;
      const batch = db.batch();
      const keep = new Set(plan.hands.map((hand) => String(hand.handId)));
      storedHands.docs.filter((hand) => !keep.has(hand.id)).forEach((hand) => batch.delete(hand.ref));
      const createdAt = new Map(storedHands.docs.map((hand) => [hand.id, hand.get("createdAt")]));
      for (const hand of plan.hands) {
        batch.set(tableRef.collection("hands").doc(String(hand.handId)), {
          ...hand,
          createdAt: createdAt.get(String(hand.handId)) ?? FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
      }
      batch.update(tableRef, {
        ...plan.fields,
        version,
        ...handsCopyUpdate(version, plan.hands),
        updatedAt: FieldValue.serverTimestamp(),
      });
      batch.update(tournamentRef, tableVersionUpdate(plan.roundId, plan.tableId, version));
      await batch.commit();
    }
    await tournamentRef.update({ isCompleted: true, ...tournamentVersionUpdate("tables"), updatedAt: FieldValue.serverTimestamp() });
    console.log(`${tournamentId}: ${tablePlans.length} tables written. Rebuilding its statistics…`);
    await refreshTournamentStats(tournamentId);
    console.log(`${tournamentId}: statistics rebuilt.`);
  }
  await bumpGlobalDataVersion("tournaments");
  return summary;
}

runScript("restoreLegacyMadrid", main, applyChanges);
