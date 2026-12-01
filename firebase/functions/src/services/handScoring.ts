/**
 * Hand scoring rules. They match the table editor of the apps (`TableEditorState`, `HandDraftState`).
 * The server needs them because a hand confirmed by players must update the table totals without an editor.
 */

export const MIN_HAND_SCORE = 8;
/** 8 points of the hand and up to 8 flowers (Ernesto, 2026-12-01). */
export const MAX_CHICKEN_HAND_SCORE = 16;
const LOSER_COUNT = 3;

export type SeatValues = [number, number, number, number];
export type SeatTexts = [string, string, string, string];
type Data = Record<string, unknown>;

const text = (value: unknown) => String(value ?? "").trim();
const SEAT_FIELDS = ["playerEastId", "playerSouthId", "playerWestId", "playerNorthId"] as const;

/** The ids of the four seats, or null when a seat is empty or two seats share an id. Order: east, south, west, north. */
export function seatIdsOf(table: Data): [string, string, string, string] | null {
  const ids = SEAT_FIELDS.map((field) => text(table[field]));
  if (ids.some((id) => id.length === 0) || new Set(ids).size !== 4) return null;
  return ids as [string, string, string, string];
}

/** A loser of "-" or an empty text both mean a self-drawn hand. */
function normalizedLoser(hand: Data): string {
  const loser = text(hand.playerLooserId);
  return loser === "-" ? "" : loser;
}

/** True when the hand has result data that cannot count. A hand with no data at all counts as empty, not invalid. */
export function isResultSelectionInvalid(hand: Data): boolean {
  const winner = text(hand.playerWinnerId);
  const loser = normalizedLoser(hand);
  const score = text(hand.handScore);
  const isChicken = Boolean(hand.isChickenHand);
  if (winner === "" && loser === "" && score === "") return isChicken;
  if (winner === "" && loser === "" && score === "0") return isChicken;
  if (winner === "" && loser !== "") return true;
  if (winner === "" || score === "") return true;
  if (!/^-?\d+$/.test(score)) return true;
  const parsed = Number(score);
  if (parsed < MIN_HAND_SCORE) return true;
  if (isChicken && parsed > MAX_CHICKEN_HAND_SCORE) return true;
  return false;
}

/**
 * True when the hand is marked as a chicken hand but cannot be one: it is self-drawn (a winner and no loser) or has more
 * than [MAX_CHICKEN_HAND_SCORE] points (Ernesto, 2026-12-01).
 */
export function isChickenHandNotAllowed(hand: Data): boolean {
  if (!hand.isChickenHand) return false;
  if (text(hand.playerWinnerId) !== "" && normalizedLoser(hand) === "") return true;
  const score = text(hand.handScore);
  return /^-?\d+$/.test(score) && Number(score) > MAX_CHICKEN_HAND_SCORE;
}

function isCompletelyEmpty(hand: Data): boolean {
  return text(hand.playerWinnerId) === "" && normalizedLoser(hand) === "" && text(hand.handScore) === ""
    && !hand.isChickenHand;
}

function penalty(value: unknown): number {
  return text(value).split(";").reduce((sum, part) => {
    const parsed = /^-?\d+$/.test(part.trim()) ? Number(part.trim()) : 0;
    return sum + parsed;
  }, 0);
}

const PENALTY_FIELDS = ["playerEastPenalty", "playerSouthPenalty", "playerWestPenalty", "playerNorthPenalty"] as const;

/**
 * True when one penalty (the values of the four seats, east to north) is complete: one player has a negative value and
 * the others have nothing, or one player has a negative value and the other three have positive values that add up to
 * zero with it (a shared penalty). A penalty with no value at all is no penalty. Anything else is incomplete.
 */
export function isPenaltyRowComplete(cells: string[]): boolean {
  const values = cells.map((cell) => cell.trim());
  if (values.every((value) => value === "" || /^-?0+$/.test(value))) return true;
  if (values.some((value) => value !== "" && !/^-?\d+$/.test(value))) return false;
  const numbers = values.map((value) => (value === "" ? 0 : Number(value)));
  const negatives = numbers.filter((value) => value < 0).length;
  const positives = numbers.filter((value) => value > 0).length;
  if (negatives !== 1) return false;
  if (positives === 0) return true;
  return positives === 3 && numbers.reduce((sum, value) => sum + value, 0) === 0;
}

/** The penalties of a hand, one row of four cells per penalty. The seat texts hold the penalties joined with ";". */
export function penaltyRowsOf(hand: Data): string[][] {
  const seats = PENALTY_FIELDS.map((field) => (text(hand[field]) === "" ? [] : text(hand[field]).split(";")));
  const rows = Math.max(0, ...seats.map((parts) => parts.length));
  return Array.from({ length: rows }, (_, row) => seats.map((parts) => parts[row] ?? ""));
}

/** True when every penalty of the hand is complete. */
export function arePenaltiesComplete(hand: Data): boolean {
  return penaltyRowsOf(hand).every(isPenaltyRowComplete);
}

/**
 * True when the hand can be marked done: its result counts (a draw needs a score of 0) and its penalties are complete.
 */
export function canBeDone(hand: Data, seats: [string, string, string, string]): boolean {
  return handSeatScores(hand, seats) != null && arePenaltiesComplete(hand);
}

/** The score change of every seat for one hand, or null when the hand does not count. */
export function handSeatScores(hand: Data, seats: [string, string, string, string]): SeatValues | null {
  if (isResultSelectionInvalid(hand) || isCompletelyEmpty(hand)) return null;
  const score = text(hand.handScore);
  const winner = text(hand.playerWinnerId);
  const loser = normalizedLoser(hand);

  let base: SeatValues;
  if (winner === "" && loser === "" && score === "0") {
    base = [0, 0, 0, 0];
    // isResultSelectionInvalid has refused every other hand without a winner.
  } else if (loser === "") {
    const handScore = Number(score);
    const winnerPoints = (handScore + MIN_HAND_SCORE) * LOSER_COUNT;
    const otherPoints = -(handScore + MIN_HAND_SCORE);
    if (!seats.includes(winner)) return null;
    base = seats.map((seat) => (seat === winner ? winnerPoints : otherPoints)) as SeatValues;
  } else {
    const handScore = Number(score);
    if (winner === loser || !seats.includes(winner) || !seats.includes(loser)) return null;
    base = seats.map((seat) => {
      if (seat === winner) return handScore + MIN_HAND_SCORE * LOSER_COUNT;
      if (seat === loser) return -(handScore + MIN_HAND_SCORE);
      return -MIN_HAND_SCORE;
    }) as SeatValues;
  }
  const penalties = [hand.playerEastPenalty, hand.playerSouthPenalty, hand.playerWestPenalty, hand.playerNorthPenalty]
    .map(penalty);
  return base.map((value, index) => value + penalties[index]) as SeatValues;
}

/** Total score of every seat over the hands that count, or null when no hand counts. */
export function handScoreTotals(table: Data, hands: Data[]): SeatValues | null {
  const seats = seatIdsOf(table);
  if (seats == null) return null;
  const isCompleted = Boolean(table.isCompleted);
  let totals: SeatValues = [0, 0, 0, 0];
  let counted = false;
  for (const hand of hands) {
    if (!hand.isDone && !isCompleted) continue;
    const scores = handSeatScores(hand, seats);
    if (scores == null) continue;
    totals = totals.map((value, index) => value + scores[index]) as SeatValues;
    counted = true;
  }
  return counted ? totals : null;
}

/**
 * Table points from the four seat scores. Ties share the points of their places. Null when a score is missing.
 * A forced seat is a substitute who gets 0 points. The other three seats share 4, 2 and 1.
 */
export function pointsFromScores(scores: SeatTexts, forcedZeroSeat: number | null = null): SeatTexts | null {
  const numbers = scores.map((score) => (/^-?\d+$/.test(score.trim()) ? Number(score.trim()) : null));
  if (numbers.some((value) => value == null)) return null;
  if (forcedZeroSeat != null) {
    const others = (numbers as number[]).map((score, seat) => ({ score, seat }))
      .filter((entry) => entry.seat !== forcedZeroSeat).sort((a, b) => b.score - a.score);
    const [a, b, c] = others.map((entry) => entry.score);
    let shared: string[];
    if (a === b && b === c) shared = ["2,33", "2,33", "2,33"];
    else if (a === b) shared = ["3", "3", "1"];
    else if (b === c) shared = ["4", "1,5", "1,5"];
    else shared = ["4", "2", "1"];
    const forced: string[] = ["", "", "", ""];
    forced[forcedZeroSeat] = "0";
    others.forEach((entry, index) => { forced[entry.seat] = shared[index]; });
    return forced as SeatTexts;
  }
  const ranked = (numbers as number[]).map((score, seat) => ({ score, seat })).sort((a, b) => b.score - a.score);
  const [a, b, c, d] = ranked.map((entry) => entry.score);
  let assigned: string[];
  if (a === b && b === c && c === d) assigned = ["1,75", "1,75", "1,75", "1,75"];
  else if (a === b && b === c) assigned = ["2,33", "2,33", "2,33", "0"];
  else if (b === c && c === d) assigned = ["4", "1", "1", "1"];
  else if (a === b && c === d) assigned = ["3", "3", "0,5", "0,5"];
  else if (a === b) assigned = ["3", "3", "1", "0"];
  else if (b === c) assigned = ["4", "1,5", "1,5", "0"];
  else if (c === d) assigned = ["4", "2", "0,5", "0,5"];
  else assigned = ["4", "2", "1", "0"];
  const result: string[] = ["", "", "", ""];
  ranked.forEach((entry, index) => { result[entry.seat] = assigned[index]; });
  return result as SeatTexts;
}

/**
 * The table points of a table. They come only from the scores of the table: the manual scores when the table
 * uses manual totals, otherwise the saved totals of the hands. A seat has an empty text while a score is missing.
 * Nobody types or forces table points.
 */
export function tablePointsOf(table: Data): {
  playerEastPoints: string; playerSouthPoints: string; playerWestPoints: string; playerNorthPoints: string;
} {
  const useTotalsOnly = Boolean(table.useTotalsOnly ?? false);
  const score = (manual: string, saved: string) => (useTotalsOnly ? text(table[manual]) || text(table[saved]) : text(table[saved]));
  const scores = [
    score("manualPlayerEastScore", "playerEastScore"),
    score("manualPlayerSouthScore", "playerSouthScore"),
    score("manualPlayerWestScore", "playerWestScore"),
    score("manualPlayerNorthScore", "playerNorthScore"),
  ] as SeatTexts;
  const forcedId = text(table.forcedZeroPlayerId);
  const forcedSeat = forcedId.length === 0 ? -1 : SEAT_FIELDS.findIndex((field) => text(table[field]) === forcedId);
  const points = pointsFromScores(scores, forcedSeat >= 0 ? forcedSeat : null) ?? ["", "", "", ""];
  return { playerEastPoints: points[0], playerSouthPoints: points[1], playerWestPoints: points[2], playerNorthPoints: points[3] };
}

/**
 * The table fields that the editor app persists after a hand changes in hands mode:
 * the effective scores and the points. Manual values are used when no hand counts.
 */
export function tableTotalsPatch(table: Data, hands: Data[]): Record<string, string> {
  const manualScores = [table.manualPlayerEastScore, table.manualPlayerSouthScore, table.manualPlayerWestScore, table.manualPlayerNorthScore]
    .map(text) as SeatTexts;
  const calculated = handScoreTotals(table, hands);
  const scores: SeatTexts = calculated == null ? manualScores : calculated.map(String) as SeatTexts;
  return {
    playerEastScore: scores[0], playerSouthScore: scores[1], playerWestScore: scores[2], playerNorthScore: scores[3],
    ...tablePointsOf({
      forcedZeroPlayerId: table.forcedZeroPlayerId,
      playerEastId: table.playerEastId, playerSouthId: table.playerSouthId,
      playerWestId: table.playerWestId, playerNorthId: table.playerNorthId,
      useTotalsOnly: false,
      playerEastScore: scores[0], playerSouthScore: scores[1], playerWestScore: scores[2], playerNorthScore: scores[3],
    }),
  };
}
