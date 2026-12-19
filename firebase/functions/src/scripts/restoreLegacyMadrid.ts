import { scriptTarget } from "./useScriptTarget";

import { readFileSync } from "node:fs";
import { join } from "node:path";
import { FieldValue, type DocumentReference } from "firebase-admin/firestore";
import { db, firebaseProjectId, storage } from "../firebase";
import { bumpGlobalDataVersion, tableVersionUpdate, tournamentVersionUpdate } from "../services/dataVersionsService";
import { EMA_PLAYER_REGISTRY_COLLECTION } from "../services/playersService";
import { refreshTournamentStats } from "../services/statisticsStore";
import { handsCopyUpdate } from "../services/tableManagerService";
import { parseInsertRows, planTable, readSql, SEATS, str, type Data, type SqlRow, type TablePlan } from "./legacyMadridPlan";
import { runScript, type ScriptSummary } from "./scriptRun";

/**
 * Leaves in the legacy Madrid tournaments only what really happened, nothing more and nothing less
 * (Ernesto, 18 and 19-dic-2026).
 *
 * In November the statistics seed invented hands for these tournaments, so that the invented hands added up to the
 * real totals of each table. This script reads what the old app recorded and rewrites every table:
 * - A table whose recorded hands add up exactly to its recorded totals keeps those hands and counts them.
 * - Any other table counts its recorded totals, as a manual totals table, because the players signed that score
 *   sheet. Its recorded hands stay and count only in the hand statistics.
 * - A table without recorded hands has no hands.
 * Seats and totals always come from the old app. Then it rebuilds the statistics.
 *
 * It also creates legacy-madrid-2016 (1st Mahjong Madrid Championship 2016), which production did not have. The old
 * database has its draw and 30 hands of two tables but no totals; the totals of every player in every round come from
 * the score Excel of that day and are in legacy-madrid-2016.json, with the EMA numbers of the EMA results page
 * (tournament 242; 13 players had none). The old app did not record the winds of 2016, so the seats follow the order
 * of the draw. The tournament document copies legacy-madrid-2017 with the 2016 name, dates and sizes.
 *
 * The SQL scripts hold player names, so they are not in this public repository: pass the folder of the 2025 export,
 * which holds every tournament of the old database, and the folder of the 2016 scripts.
 *
 *   npm run restore:legacy-madrid -- --target=prod --source=$HOME/Downloads/5thMMC2025Scripts \
 *     --source2016="$HOME/Downloads/1stMMC2016Scripts/MMC16 Scripts" [--apply]
 *
 * Without --apply it only reports what it would change. With --apply it first saves a backup of the tournaments in
 * the bucket, under backups/.
 */

const applyChanges = process.argv.includes("--apply");
const sourceDir = process.argv.find((arg) => arg.startsWith("--source="))?.slice("--source=".length);
const source2016 = process.argv.find((arg) => arg.startsWith("--source2016="))?.slice("--source2016=".length);

/** Tournament of production -> tournament id in the old database. */
const LEGACY_TOURNAMENTS: Record<string, number> = {
  "legacy-madrid-2017": 2,
  "legacy-madrid-2018": 3,
  "legacy-madrid-2025": 5,
};

const ID_2016 = "legacy-madrid-2016";
const TEMPLATE_2016 = "legacy-madrid-2017";

type Data2016 = {
  teams: Array<{ id: number; name: string }>;
  players: Array<{ id: number; team: number; country: string; emaId: string | null }>;
  tables: Array<{ roundId: number; tableId: number; playerIds: number[]; scores: number[] }>;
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

// -- 2016 ------------------------------------------------------------------------------------

/** The 2016 tables as rows of the old database, with the totals of the Excel and the seats in the order of the draw. */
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

function shiftDate(date: string, days: number): string {
  const value = new Date(`${date}T00:00:00Z`);
  value.setUTCDate(value.getUTCDate() + days);
  return value.toISOString().slice(0, 10);
}

/** The tournament document of 2016: a copy of the 2017 one with the 2016 name, dates and sizes. */
export function tournament2016(template: Data): Data {
  const start = "2016-09-17";
  const end = "2016-09-18";
  const days = Math.round((Date.parse(`${start}T00:00:00Z`) - Date.parse(`${str(template.eventStartDate)}T00:00:00Z`)) / 86_400_000);
  const schedules = Array.isArray(template.roundSchedules) ? (template.roundSchedules as Data[]).slice(0, 6) : [];
  const copy: Data = { ...template };
  delete copy.dataVersions;
  delete copy.registration;
  delete copy.roundClocks;
  return {
    ...copy,
    name: "1st Mahjong Madrid Championship 2016",
    shortName: "MCR2016",
    numPlayers: 60,
    numRounds: 6,
    isTeams: true,
    eventStartDate: start,
    eventEndDate: end,
    roundSchedules: schedules.map((row) => ({ ...row, date: shiftDate(str(row.date), days) })),
    isCompleted: true,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  };
}

async function write2016(data: Data2016, names: Map<number, string>, countries: Map<string, string>): Promise<void> {
  const template = await db.collection("tournaments").doc(TEMPLATE_2016).get();
  const ref = db.collection("tournaments").doc(ID_2016);
  const writes: Array<(batch: FirebaseFirestore.WriteBatch) => void> = [];
  writes.push((batch) => batch.set(ref, tournament2016(template.data() as Data)));
  for (const player of data.players) {
    const emaId = player.emaId != null && countries.has(player.emaId) ? player.emaId : null;
    writes.push((batch) => batch.set(ref.collection("players").doc(String(player.id)), {
      id: player.id,
      name: names.get(player.id) ?? "",
      team: player.team,
      country: player.country,
      assignedEmaId: emaId,
      assignedCountry: emaId == null ? player.country : countries.get(emaId) ?? player.country,
      nonMember: null,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    }));
    if (emaId != null) {
      writes.push((batch) => batch.set(ref.collection("emaPlayerAssignments").doc(emaId), { playerId: player.id, updatedAt: FieldValue.serverTimestamp() }));
    }
  }
  for (const team of data.teams) {
    writes.push((batch) => batch.set(ref.collection("teams").doc(String(team.id)), {
      id: team.id,
      name: team.name,
      playerIds: data.players.filter((player) => player.team === team.id).map((player) => player.id),
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    }));
  }
  for (let roundId = 1; roundId <= 6; roundId++) {
    writes.push((batch) => batch.set(ref.collection("rounds").doc(String(roundId)), {
      roundId, createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp(),
    }));
  }
  for (let start = 0; start < writes.length; start += 400) {
    const batch = db.batch();
    writes.slice(start, start + 400).forEach((write) => write(batch));
    await batch.commit();
  }
}

// -- Main ------------------------------------------------------------------------------------

async function main(): Promise<ScriptSummary> {
  if (sourceDir == null || sourceDir === "") throw new Error("Pass --source=<folder of the 2025 export of the old database>");
  if (source2016 == null || source2016 === "") throw new Error("Pass --source2016=<folder of the 2016 scripts of the old app>");
  const tableRows = parseInsertRows(readSql(join(sourceDir, "dbo.DBTables.Table.sql")), "DBTables");
  const handRows = parseInsertRows(readSql(join(sourceDir, "dbo.DBHands.Table.sql")), "DBHands");
  const data2016 = JSON.parse(readFileSync(join(__dirname, "../../src/scripts/legacy-madrid-2016.json"), "utf8")) as Data2016;
  const hands2016 = parseInsertRows(readSql(join(source2016, "MMC16_Hands.sql")), "DBHands");
  const names2016 = new Map(parseInsertRows(readSql(join(source2016, "MMC16_Players.sql")), "DBPlayers")
    .map((row) => [Number(row.PlayerId), str(row.PlayerName)]));
  console.log(`${applyChanges ? "Applying" : "Previewing"} the real data of the legacy Madrid tournaments on ${firebaseProjectId} (${scriptTarget.target}).`);

  const sources: Array<{ id: string; tables: SqlRow[]; hands: SqlRow[] }> = [
    { id: ID_2016, tables: tables2016(data2016), hands: hands2016.map((row) => ({ ...row, HandTournamentId: 1 })) },
    ...Object.entries(LEGACY_TOURNAMENTS).map(([id, legacyId]) => ({
      id,
      tables: tableRows.filter((row) => Number(row.TableTournamentId) === legacyId),
      hands: handRows.filter((row) => Number(row.HandTournamentId) === legacyId),
    })),
  ];
  const plans = new Map<string, TablePlan[]>();
  const summary: ScriptSummary = { target: scriptTarget.target };
  let problems = 0;

  // The EMA numbers of 2016 must be in the EMA registry, or the slot stays without a player.
  const countries2016 = new Map<string, string>();
  for (const player of data2016.players) {
    if (player.emaId == null) continue;
    const doc = await db.collection(EMA_PLAYER_REGISTRY_COLLECTION).doc(player.emaId).get();
    if (doc.exists) countries2016.set(player.emaId, str(doc.get("country")).toUpperCase());
    else console.log(`  ! 2016: EMA number ${player.emaId} of player ${player.id} is not in the EMA registry; the slot stays without a player`);
  }
  const exists2016 = (await db.collection("tournaments").doc(ID_2016).get()).exists;
  if (!(await db.collection("tournaments").doc(TEMPLATE_2016).get()).exists) throw new Error(`${TEMPLATE_2016} does not exist`);

  for (const source of sources) {
    const tournamentRef = db.collection("tournaments").doc(source.id);
    const tournament = await tournamentRef.get();
    const isNew = source.id === ID_2016 && !exists2016;
    if (!tournament.exists && !isNew) throw new Error(`${source.id} does not exist on ${firebaseProjectId}`);
    const tablePlans = source.tables.map((table) => planTable(
      table,
      source.hands.filter((hand) => String(hand.HandRoundId) === String(table.TableRoundId) && String(hand.HandTableId) === String(table.TableId)),
    ));
    plans.set(source.id, tablePlans);

    const storedTables = isNew ? null : await tournamentRef.collection("tables").get();
    const stored = new Map((storedTables?.docs ?? []).map((doc) => [doc.id, doc]));
    let invented = 0, changedRealHands = 0, storedWithData = 0, tablesChanged = 0, extraTables = 0;
    for (const id of stored.keys()) if (!tablePlans.some((plan) => plan.docId === id)) extraTables += 1;
    for (const plan of tablePlans) {
      const doc = stored.get(plan.docId);
      if (doc == null) {
        if (!isNew) {
          console.log(`  ! ${source.id}/${plan.docId} is missing on ${firebaseProjectId}`);
          problems += 1;
        }
        tablesChanged += 1;
        continue;
      }
      const storedIds = ((doc.get("playerIds") as unknown[] | undefined) ?? []).map(Number).sort((a, b) => a - b).join(",");
      if (storedIds !== [...plan.playerIds].sort((a, b) => a - b).join(",")) {
        console.log(`  ! ${source.id}/${plan.docId}: players ${storedIds} on ${firebaseProjectId}, ${plan.playerIds.join(",")} in the old database`);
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
      const field = (name: string) => str(doc.get(name));
      if (Boolean(doc.get("useTotalsOnly")) !== Boolean(plan.fields.useTotalsOnly) ||
        SEATS.some((seat) => field(`player${seat}Score`) !== str(plan.fields[`player${seat}Score`])) ||
        SEATS.some((seat) => field(`player${seat}Id`) !== str(plan.fields[`player${seat}Id`]))) {
        tableChanged = true;
      }
      if (tableChanged) tablesChanged += 1;
    }
    const counts = { hands: 0, totals: 0, totalsWithHands: 0 };
    tablePlans.forEach((plan) => { counts[plan.kind] += 1; });
    const recordedTotal = tablePlans.reduce((sum, plan) => sum + plan.recordedHands, 0);
    const nonZero = tablePlans.filter((plan) => SEATS.reduce((sum, seat) => sum + Number(plan.fields[`player${seat}Score`]), 0) !== 0).length;
    console.log(`\n${source.id} (${isNew ? "new" : tournament.get("name")}): ${tablePlans.length} tables, ${isNew ? 0 : storedTables!.size} on ${firebaseProjectId}.`);
    console.log(`  real data: ${recordedTotal} recorded hands. ${counts.hands} tables count their hands (they add up to the totals); ` +
      `${counts.totalsWithHands} tables count their signed totals and keep their hands for the hand statistics; ${counts.totals} tables have only totals.`);
    if (nonZero > 0) console.log(`  ${nonZero} tables have signed totals that do not add up to zero (kept as signed).`);
    if (!isNew) console.log(`  now on ${firebaseProjectId}: ${storedWithData} hands with data, of which ${invented} are not real and ${changedRealHands} differ from the old app.`);
    console.log(`  ${tablesChanged} tables change.`);
    if (extraTables > 0) {
      console.log(`  ! ${extraTables} tables on ${firebaseProjectId} are not in the old app; nothing is written.`);
      problems += 1;
    }
    summary[`${source.id}.invented`] = invented;
    summary[`${source.id}.realHands`] = recordedTotal;
  }
  console.log(`\n${ID_2016}: ${data2016.players.length} players, ${countries2016.size} with an EMA number of the registry; ${data2016.teams.length} teams.`);

  if (problems > 0) throw new Error(`${problems} problems: nothing was written`);
  if (!applyChanges) {
    console.log("\nRun again with --apply to write it. It saves a backup first.");
    return summary;
  }

  const backupFolder = `backups/legacy-madrid-${new Date().toISOString().replace(/[:.]/g, "-")}`;
  for (const tournamentId of plans.keys()) {
    if (tournamentId === ID_2016 && !exists2016) continue;
    const json = JSON.stringify(await documentTree(db.collection("tournaments").doc(tournamentId)));
    await storage.file(`${backupFolder}/tournaments/${tournamentId}.json`).save(json, { contentType: "application/json", resumable: false });
    console.log(`  backup of ${tournamentId}: ${Math.round(json.length / 1024)} KB`);
  }
  console.log(`Backup in gs://${storage.name}/${backupFolder}/.`);
  summary.backup = backupFolder;

  await write2016(data2016, names2016, countries2016);
  console.log(`${ID_2016}: tournament, players, teams and rounds written.`);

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
      batch.set(tableRef, {
        ...plan.fields,
        version,
        ...handsCopyUpdate(version, plan.hands),
        ...(tableDoc.exists ? {} : { createdAt: FieldValue.serverTimestamp() }),
        updatedAt: FieldValue.serverTimestamp(),
      }, { merge: true });
      batch.update(tournamentRef, tableVersionUpdate(plan.roundId, plan.tableId, version));
      await batch.commit();
    }
    await tournamentRef.update({
      isCompleted: true,
      ...tournamentVersionUpdate("tables"),
      ...tournamentVersionUpdate("players"),
      ...tournamentVersionUpdate("teams"),
      updatedAt: FieldValue.serverTimestamp(),
    });
    console.log(`${tournamentId}: ${tablePlans.length} tables written. Rebuilding its statistics…`);
    await refreshTournamentStats(tournamentId);
    console.log(`${tournamentId}: statistics rebuilt.`);
  }
  await bumpGlobalDataVersion("tournaments");
  return summary;
}

runScript("restoreLegacyMadrid", main, applyChanges);
