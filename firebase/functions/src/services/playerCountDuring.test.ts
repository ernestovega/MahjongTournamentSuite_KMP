import assert from "node:assert/strict";
import test from "node:test";

import { firstRoundToDraw, formerTeamsAfterMove, planWithdrawal } from "./playerCountDuring";
import { playsRound, readFormerTeams, readWithdrawal, teamInRound, withdrawalIgnores } from "./playerWithdrawal";
import { roundsLeftMeetingLimit, roundsLeftProblem, type DrawTable } from "./tournamentDraw";

const individual = (count: number) => Array.from({ length: count }, (_, index) => ({ id: index + 1, team: 0 }));
const teamsOf = (count: number) => Array.from({ length: count }, (_, index) => ({ id: index + 1, team: Math.floor(index / 4) + 1 }));
const allTeams = (count: number) => new Set(Array.from({ length: count / 4 }, (_, index) => index + 1));

test("planWithdrawal takes a multiple of 4 of the people who still play", () => {
  const active = individual(20);
  const players = active.filter((slot) => ![1, 6, 11, 16].includes(slot.id));
  const plan = planWithdrawal({ active, isTeams: false, newPlayers: players, removedSlotIds: [16, 1, 6, 11], teamIds: new Set() });
  assert.deepEqual(plan, { removedSlotIds: [1, 6, 11, 16], teamMoves: new Map() });
});

test("planWithdrawal refuses people who are unknown, twice, already left, or none", () => {
  const active = individual(20).filter((slot) => slot.id !== 20);
  const players = active.slice(4);
  const refuse = (removed: number[]) => planWithdrawal({ active, isTeams: false, newPlayers: players, removedSlotIds: removed, teamIds: new Set() });
  assert.equal((refuse([]) as { code: string }).code, "BAD_REMOVED_SLOTS");
  assert.equal((refuse([1, 1, 2, 3]) as { code: string }).code, "BAD_REMOVED_SLOTS");
  // Slot 20 left before: it is not one of the people who still play.
  assert.equal((refuse([1, 2, 3, 20]) as { code: string }).code, "BAD_REMOVED_SLOTS");
  assert.equal((refuse([99, 2, 3, 4]) as { code: string }).code, "BAD_REMOVED_SLOTS");
});

test("planWithdrawal keeps at least 16 players in whole tables", () => {
  const active = individual(20);
  const three = planWithdrawal({ active, isTeams: false, newPlayers: active.slice(3), removedSlotIds: [1, 2, 3], teamIds: new Set() });
  assert.equal((three as { code: string }).code, "BAD_PLAYER_COUNT");
  const eight = planWithdrawal({ active, isTeams: false, newPlayers: active.slice(8), removedSlotIds: [1, 2, 3, 4, 5, 6, 7, 8], teamIds: new Set() });
  assert.equal((eight as { code: string }).code, "BAD_PLAYER_COUNT");
});

test("planWithdrawal wants a draw of exactly the people who stay, with their numbers", () => {
  const active = individual(20);
  const removed = [1, 2, 3, 4];
  const stay = active.slice(4);
  const plan = (players: Array<{ id: number; team: number }>) => planWithdrawal({ active, isTeams: false, newPlayers: players, removedSlotIds: removed, teamIds: new Set() });
  assert.equal((plan(stay.slice(1)) as { code: string }).code, "BAD_DRAW");
  assert.equal((plan([...stay.slice(1), { id: 1, team: 0 }]) as { code: string }).code, "BAD_DRAW");
  assert.equal((plan([...stay.slice(1), { id: 99, team: 0 }]) as { code: string }).code, "BAD_DRAW");
  assert.equal((plan([...stay.slice(1), stay[1]]) as { code: string }).code, "BAD_DRAW");
});

test("planWithdrawal with teams: the person moved to complete a team is a team move", () => {
  // Three of team 1 and one of team 2 leave: the 4th of team 1 moves to team 2 (Ernesto, 22-nov).
  const active = teamsOf(20);
  const players = active.filter((slot) => ![1, 2, 3, 5].includes(slot.id)).map((slot) => (slot.id === 4 ? { ...slot, team: 2 } : slot));
  const plan = planWithdrawal({ active, isTeams: true, newPlayers: players, removedSlotIds: [1, 2, 3, 5], teamIds: allTeams(20) });
  assert.deepEqual(plan, { removedSlotIds: [1, 2, 3, 5], teamMoves: new Map([[4, 2]]) });
});

test("planWithdrawal with teams refuses an incomplete team or a team that does not exist", () => {
  const active = teamsOf(20);
  const stay = active.filter((slot) => ![1, 2, 3, 5].includes(slot.id));
  const partial = planWithdrawal({ active, isTeams: true, newPlayers: stay, removedSlotIds: [1, 2, 3, 5], teamIds: allTeams(20) });
  assert.equal((partial as { code: string }).code, "PARTIAL_TEAM");
  const unknown = planWithdrawal({
    active, isTeams: true, newPlayers: stay.map((slot) => (slot.id === 4 ? { ...slot, team: 9 } : slot)), removedSlotIds: [1, 2, 3, 5], teamIds: allTeams(20),
  });
  assert.equal((unknown as { code: string }).code, "BAD_DRAW");
});

test("firstRoundToDraw is the round after the last one with data", () => {
  const table = (roundId: number, hasProgress = false, isCompleted = false) => ({ roundId, hasProgress, isCompleted });
  assert.equal(firstRoundToDraw([table(1), table(2)]), 1);
  assert.equal(firstRoundToDraw([table(1, true), table(1), table(2)]), 2);
  assert.equal(firstRoundToDraw([table(1, false, true), table(2, true), table(3)]), 3);
  assert.equal(firstRoundToDraw([]), 1);
});

test("formerTeamsAfterMove keeps the team of each stretch of rounds", () => {
  assert.deepEqual(formerTeamsAfterMove([], 1, 4), [{ team: 1, untilRound: 3 }]);
  assert.deepEqual(formerTeamsAfterMove([{ team: 1, untilRound: 2 }], 3, 5), [{ team: 1, untilRound: 2 }, { team: 3, untilRound: 4 }]);
  // A second move before the same round replaces the stretch of that round.
  assert.deepEqual(formerTeamsAfterMove([{ team: 1, untilRound: 3 }], 2, 4), [{ team: 2, untilRound: 3 }]);
});

test("the readers of a withdrawal and of former teams ignore bad data", () => {
  assert.equal(readWithdrawal(null), null);
  assert.equal(readWithdrawal({ fromRound: 0 }), null);
  assert.equal(readWithdrawal("x"), null);
  assert.deepEqual(readWithdrawal({ fromRound: 3 }), { fromRound: 3, keepsResults: true });
  assert.deepEqual(readWithdrawal({ fromRound: "4", keepsResults: false }), { fromRound: 4, keepsResults: false });
  assert.deepEqual(readFormerTeams(null), []);
  assert.deepEqual(readFormerTeams([{ team: 2, untilRound: 5 }, null, { team: 0, untilRound: 1 }, { team: 1, untilRound: 2 }]), [
    { team: 1, untilRound: 2 }, { team: 2, untilRound: 5 },
  ]);
});

test("a withdrawal sets the rounds played and the results that count", () => {
  const kept = { fromRound: 3, keepsResults: true };
  const annulled = { fromRound: 3, keepsResults: false };
  assert.equal(playsRound(null, 9), true);
  assert.equal(playsRound(kept, 2), true);
  assert.equal(playsRound(kept, 3), false);
  assert.equal(withdrawalIgnores(null, 1), false);
  assert.equal(withdrawalIgnores(kept, 2), false);
  assert.equal(withdrawalIgnores(kept, 3), true);
  assert.equal(withdrawalIgnores(annulled, 1), true);
  const former = [{ team: 1, untilRound: 2 }, { team: 3, untilRound: 4 }];
  assert.equal(teamInRound(5, former, 1), 1);
  assert.equal(teamInRound(5, former, 3), 3);
  assert.equal(teamInRound(5, former, 5), 5);
});

/** 20 players in groups of 4: round 1 by groups, then table t takes member k of group (t + s·k) mod 5 for s = 1, 2. */
function rounds20(): DrawTable[] {
  const member = (group: number, k: number) => group * 4 + k + 1;
  const tables: DrawTable[] = [];
  for (let t = 0; t < 5; t++) tables.push({ roundId: 1, tableId: t + 1, playerIds: [0, 1, 2, 3].map((k) => member(t, k)) });
  [1, 2].forEach((step, index) => {
    for (let t = 0; t < 5; t++) tables.push({ roundId: index + 2, tableId: t + 1, playerIds: [0, 1, 2, 3].map((k) => member((t + step * k) % 5, k)) });
  });
  return tables;
}

test("roundsLeftProblem checks the rounds left with the meetings of the rounds played", () => {
  const players = individual(16);
  // 16 players: round 1 by groups, round 2 by columns, round 3 by diagonals. No pair meets twice.
  const r1 = [0, 1, 2, 3].map((t) => ({ roundId: 1, tableId: t + 1, playerIds: [1, 2, 3, 4].map((k) => t * 4 + k) }));
  const r2 = [0, 1, 2, 3].map((t) => ({ roundId: 2, tableId: t + 1, playerIds: [0, 1, 2, 3].map((k) => k * 4 + t + 1) }));
  const r3 = [0, 1, 2, 3].map((t) => ({ roundId: 3, tableId: t + 1, playerIds: [0, 1, 2, 3].map((k) => k * 4 + ((t + k) % 4) + 1) }));
  assert.equal(roundsLeftProblem({ players, played: r1, tables: [...r2, ...r3], firstRound: 2, numRounds: 3, isTeams: false }), null);
  // Round 2 by groups again: everybody meets the table of round 1 a second time. The limit of the rounds left is 2, so
  // round 3 by groups too makes a third.
  const again = (roundId: number) => r1.map((table) => ({ ...table, roundId }));
  assert.equal(roundsLeftProblem({ players, played: r1, tables: [...again(2), ...r3], firstRound: 2, numRounds: 3, isTeams: false }), null);
  assert.match(
    roundsLeftProblem({ players, played: r1, tables: [...again(2), ...again(3)], firstRound: 2, numRounds: 3, isTeams: false }) ?? "",
    /more than 2 rounds/,
  );
  // A table of a round played is out of range, and the count must fit.
  assert.match(roundsLeftProblem({ players, played: [], tables: [...r1, ...r2], firstRound: 2, numRounds: 3, isTeams: false }) ?? "", /out of range/);
  assert.match(roundsLeftProblem({ players, played: r1, tables: r2, firstRound: 2, numRounds: 3, isTeams: false }) ?? "", /do not fit/);
});

test("roundsLeftProblem ignores the people who left and checks the teams of now", () => {
  const all = rounds20();
  // Slots 1, 6, 11 and 16 left after round 1: 16 people stay, with tables of 4 of different groups.
  const left = new Set([1, 6, 11, 16]);
  const players = individual(20).filter((slot) => !left.has(slot.id));
  const r1 = all.filter((table) => table.roundId === 1);
  const stay = players.map((slot) => slot.id);
  // Fewer tables than the people who stay need.
  const short = [{ roundId: 2, tableId: 1, playerIds: [2, 3, 5, 7] }];
  assert.match(roundsLeftProblem({ players, played: r1, tables: short, firstRound: 2, numRounds: 2, isTeams: false }) ?? "", /do not fit/);
  // A person who left is unknown in the rounds left.
  const withLeft = [0, 1, 2, 3].map((t) => ({ roundId: 2, tableId: t + 1, playerIds: stay.slice(t * 4, t * 4 + 4) }));
  withLeft[0] = { ...withLeft[0], playerIds: [1, ...withLeft[0].playerIds.slice(1)] };
  assert.match(roundsLeftProblem({ players, played: [], tables: withLeft, firstRound: 2, numRounds: 2, isTeams: false }) ?? "", /unknown player 1/);
  // With teams, two people of one team of now never share a table.
  const teams = players.map((slot) => ({ id: slot.id, team: slot.id <= 8 ? 1 : 2 }));
  const together = [0, 1, 2, 3].map((t) => ({ roundId: 2, tableId: t + 1, playerIds: stay.slice(t * 4, t * 4 + 4) }));
  assert.match(roundsLeftProblem({ players: teams, played: [], tables: together, firstRound: 2, numRounds: 2, isTeams: true }) ?? "", /same team/);
});

test("roundsLeftMeetingLimit allows one more meeting than a new draw", () => {
  assert.equal(roundsLeftMeetingLimit(16, 5, false), 2);
  assert.equal(roundsLeftMeetingLimit(20, 5, false), 2);
  assert.equal(roundsLeftMeetingLimit(20, 7, false), 4);
  assert.equal(roundsLeftMeetingLimit(4, 1, true), 2);
});
