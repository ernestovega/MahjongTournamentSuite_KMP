import { readFileSync } from "node:fs";
import { handScoreTotals, tablePointsOf } from "../services/handScoring";
import { calculateTableSummary, defaultHand, HANDS_PER_TABLE } from "../services/tableManagerService";

/**
 * The pure part of restoreLegacyMadrid: it reads the SQL scripts of the old app and plans every table with only what
 * the old app recorded. It has no Firebase import, so its tests need no project.
 */

export type Data = Record<string, unknown>;
export type SqlRow = Record<string, string | number>;
type Seats = [string, string, string, string];

export const SEATS = ["East", "South", "West", "North"] as const;

// -- SQL -------------------------------------------------------------------------------------

export function readSql(path: string): string {
  const bytes = readFileSync(path);
  return bytes[0] === 0xff && bytes[1] === 0xfe ? bytes.toString("utf16le").replace(/^\ufeff/, "") : bytes.toString("utf8");
}

function splitSqlList(value: string): string[] {
  const values: string[] = [];
  let start = 0;
  let depth = 0;
  let quoted = false;
  for (let index = 0; index < value.length; index++) {
    const character = value[index];
    if (character === "'") {
      if (quoted && value[index + 1] === "'") index++;
      else quoted = !quoted;
    } else if (!quoted && character === "(") depth++;
    else if (!quoted && character === ")") depth--;
    else if (!quoted && depth === 0 && character === ",") {
      values.push(value.slice(start, index).trim());
      start = index + 1;
    }
  }
  values.push(value.slice(start).trim());
  return values;
}

function parseSqlValue(value: string): string | number {
  const text = value.match(/^N?'((?:''|[^'])*)'$/);
  if (text) return text[1].replace(/''/g, "'");
  const number = Number(value);
  if (Number.isFinite(number)) return number;
  throw new Error(`Unsupported SQL value: ${value}`);
}

export function parseInsertRows(sql: string, table: string): SqlRow[] {
  const rows: SqlRow[] = [];
  const pattern = new RegExp(`^INSERT(?: INTO)? \\[dbo\\]\\.\\[${table}\\] \\((.*)\\) VALUES \\((.*)\\)\\s*$`);
  for (const line of sql.split(/\r?\n/)) {
    const match = line.match(pattern);
    if (!match) continue;
    const columns = splitSqlList(match[1]).map((column) => column.replace(/^\[|\]$/g, ""));
    const values = splitSqlList(match[2]).map(parseSqlValue);
    if (columns.length !== values.length) throw new Error(`${table}: ${columns.length} columns but ${values.length} values`);
    rows.push(Object.fromEntries(columns.map((column, index) => [column, values[index]])));
  }
  if (rows.length === 0) throw new Error(`No ${table} rows found`);
  return rows;
}

export const str = (value: unknown) => String(value ?? "").trim();

// -- Plan ------------------------------------------------------------------------------------

/** A hand of the old app as a hand document of the new app, or null when the old app has nothing in that slot. */
export function legacyHand(row: SqlRow): Data | null {
  const winner = str(row.PlayerWinnerId);
  const loser = str(row.PlayerLooserId);
  const score = str(row.HandScore);
  const penalties = SEATS.map((seat) => str(row[`Player${seat}Penalty`]));
  const hasPenalty = penalties.some((value) => value !== "");
  // The old app wrote "0" only for a draw. An untouched slot has an empty score.
  if (winner === "" && loser === "" && score === "" && !hasPenalty) return null;
  return {
    handId: Number(row.HandId),
    playerWinnerId: winner,
    playerLooserId: loser,
    handScore: winner === "" ? (score === "" ? "" : "0") : score,
    isChickenHand: Number(row.IsChickenHand) === 1,
    isDone: true,
    playerEastPenalty: penalties[0],
    playerSouthPenalty: penalties[1],
    playerWestPenalty: penalties[2],
    playerNorthPenalty: penalties[3],
  };
}

export type TableKind = "hands" | "totals" | "totalsWithIgnoredHands";

export type TablePlan = {
  docId: string;
  roundId: number;
  tableId: number;
  playerIds: number[];
  kind: TableKind;
  /** The 16 hand documents the table keeps. */
  hands: Data[];
  /** The table fields that the plan writes. */
  fields: Data;
  recordedHands: number;
};

/** Plans one table from its rows in the old database. */
export function planTable(table: SqlRow, handRows: SqlRow[], keepUnmatched: boolean): TablePlan {
  const roundId = Number(table.TableRoundId);
  const tableId = Number(table.TableId);
  const seats = SEATS.map((seat) => str(table[`Player${seat}Id`])) as Seats;
  const totals = SEATS.map((seat) => str(table[`Player${seat}Score`])) as Seats;
  const playerIds = [1, 2, 3, 4].map((slot) => Number(table[`Player${slot}Id`]));
  if (seats.some((seat) => seat === "") || totals.some((total) => !/^-?\d+$/.test(total))) {
    throw new Error(`Table ${roundId}_${tableId} has no seats or no totals in the old database`);
  }
  if ([...seats].sort().join(",") !== playerIds.map(String).sort().join(",")) {
    throw new Error(`Table ${roundId}_${tableId}: the seats are not the players of the table`);
  }
  const recorded = new Map<number, Data>();
  for (const row of handRows) {
    const hand = legacyHand(row);
    if (hand != null) recorded.set(Number(hand.handId), hand);
  }
  const base: Data = {
    roundId, tableId, playerIds,
    playerEastId: seats[0], playerSouthId: seats[1], playerWestId: seats[2], playerNorthId: seats[3],
    isCompleted: true,
    forcedZeroPlayerId: "",
  };
  const withRecorded = Array.from({ length: HANDS_PER_TABLE }, (_, index) => recorded.get(index + 1) ?? { ...defaultHand(index + 1) });
  const handTotals = recorded.size === 0 ? null : handScoreTotals({ ...base, useTotalsOnly: false }, withRecorded);
  const matches = handTotals != null && handTotals.every((value, seat) => String(value) === totals[seat]);
  const empty = Array.from({ length: HANDS_PER_TABLE }, (_, index) => ({ ...defaultHand(index + 1) }));

  let kind: TableKind;
  let fields: Data;
  let hands: Data[];
  if (matches) {
    kind = "hands";
    hands = withRecorded;
    fields = {
      ...base,
      useTotalsOnly: false,
      playerEastScore: totals[0], playerSouthScore: totals[1], playerWestScore: totals[2], playerNorthScore: totals[3],
      manualPlayerEastScore: "", manualPlayerSouthScore: "", manualPlayerWestScore: "", manualPlayerNorthScore: "",
    };
  } else {
    kind = recorded.size > 0 && keepUnmatched ? "totalsWithIgnoredHands" : "totals";
    hands = kind === "totalsWithIgnoredHands" ? withRecorded : empty;
    fields = {
      ...base,
      useTotalsOnly: true,
      playerEastScore: totals[0], playerSouthScore: totals[1], playerWestScore: totals[2], playerNorthScore: totals[3],
      manualPlayerEastScore: totals[0], manualPlayerSouthScore: totals[1], manualPlayerWestScore: totals[2], manualPlayerNorthScore: totals[3],
    };
  }
  fields = { ...fields, ...tablePointsOf(fields) };
  fields = { ...fields, ...calculateTableSummary(fields, hands) };
  return { docId: `${roundId}_${tableId}`, roundId, tableId, playerIds, kind, hands, fields, recordedHands: recorded.size };
}
