/**
 * A person who left a tournament after it started (docs/player-count-change.md, "During the tournament"). The slot
 * stays, with its person and the results of the rounds played, and has no table from `fromRound` on. The rankings show
 * the person struck through.
 */
export type PlayerWithdrawal = {
  /** The first round that the person does not play. */
  fromRound: number;
  /** True when the rounds played still count. False when the head referee annulled them: 0 in every round. */
  keepsResults: boolean;
};

/** A team a person played for in the rounds up to `untilRound`, before a change of team during the tournament. */
export type FormerTeam = { team: number; untilRound: number };

/** Reads the stored map of a slot. Returns null when the slot has no valid withdrawal. */
export function readWithdrawal(value: unknown): PlayerWithdrawal | null {
  if (value == null || typeof value !== "object") return null;
  const data = value as Record<string, unknown>;
  const fromRound = Number(data.fromRound);
  if (!Number.isInteger(fromRound) || fromRound <= 0) return null;
  return { fromRound, keepsResults: data.keepsResults !== false };
}

/** Reads the stored former teams of a slot, in the order of their rounds. Invalid entries are left out. */
export function readFormerTeams(value: unknown): FormerTeam[] {
  if (!Array.isArray(value)) return [];
  return value.flatMap((item) => {
    if (item == null || typeof item !== "object") return [];
    const data = item as Record<string, unknown>;
    const team = Number(data.team);
    const untilRound = Number(data.untilRound);
    return Number.isInteger(team) && team > 0 && Number.isInteger(untilRound) && untilRound > 0 ? [{ team, untilRound }] : [];
  }).sort((left, right) => left.untilRound - right.untilRound);
}

/** The team of a slot in a round: a former team for the rounds it covers, else the current one. */
export function teamInRound(team: number, formerTeams: FormerTeam[], roundId: number): number {
  return formerTeams.find((former) => roundId <= former.untilRound)?.team ?? team;
}

/** True when the slot plays this round: it did not leave before it. */
export function playsRound(withdrawal: PlayerWithdrawal | null, roundId: number): boolean {
  return withdrawal == null || roundId < withdrawal.fromRound;
}

/** True when the results of the slot in this round do not count for the slot: the head referee annulled them. */
export function withdrawalIgnores(withdrawal: PlayerWithdrawal | null, roundId: number): boolean {
  return withdrawal != null && (!withdrawal.keepsResults || roundId >= withdrawal.fromRound);
}
