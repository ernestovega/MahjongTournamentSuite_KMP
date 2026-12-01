import assert from "node:assert/strict";
import { after, before, describe, it } from "node:test";

import { db } from "../firebase";
import { HttpError } from "../api/httpError";
import { giveEmaIdToAccount, seatEmaId } from "../testing/authFixtures";
import { readChanges, readHand, readTable, requireEmulator, seedTournament } from "../testing/firestoreFixtures";
import { startedClock } from "../testing/schedule";
import { getTournamentManifest } from "./dataVersionsService";
import {
  addPenalties,
  assignSeats,
  parseHandInput,
  parsePenaltyInput,
  parseSeatsInput,
  previewHand,
  recordHand,
} from "./playerHandService";
import { saveTableState } from "./tableManagerService";
import { setRoundCloseEnqueuer } from "./matchTimeTaskService";
import { updateRoundClock } from "./roundClockService";

type Fixture = { tournamentId: string; uid: string; otherUid: string };

/** The Timer started round 1 [startedMinutesAgo] minutes ago. The match lasts 120 minutes and ends with the hand in play cut off. */
async function startMatch(tournamentId: string, startedMinutesAgo: number): Promise<void> {
  await db.doc(`tournaments/${tournamentId}`).update({
    numRounds: 1,
    timeZone: "UTC",
    matchDurationMinutes: 120,
    matchEndMode: "STOP",
    matchExtraMinutes: 15,
    roundClocks: { 1: startedClock(startedMinutesAgo) },
  });
}

/** A hands-mode table with seats 1..4 from east to north. Slot 1 and slot 2 have a player account. */
async function seedTable(options: { totalsOnly?: boolean; seats?: boolean; startedMinutesAgo?: number | null } = {}): Promise<Fixture> {
  const tournamentId = await seedTournament({ tables: [{ roundId: 1, tableId: 1 }] });
  if (options.startedMinutesAgo !== null) await startMatch(tournamentId, options.startedMinutesAgo ?? 10);
  await db.doc(`tournaments/${tournamentId}/tables/1_1`).update({
    useTotalsOnly: options.totalsOnly ?? false,
    ...(options.seats === false ? {} : { playerEastId: "1", playerSouthId: "2", playerWestId: "3", playerNorthId: "4" }),
  });
  const uid = `u-${tournamentId}-1`;
  const otherUid = `u-${tournamentId}-9`;
  await giveEmaIdToAccount(uid, "E1");
  await giveEmaIdToAccount(otherUid, "E9");
  await seatEmaId(tournamentId, 1, "E1");
  await seatEmaId(tournamentId, 9, "E9");
  return { tournamentId, uid, otherUid };
}

const at = (fixture: Fixture) => ({ tournamentId: fixture.tournamentId, roundId: 1, tableId: 1 });
const hand = (winner: string, looser: string, score = "10") => ({
  playerWinnerId: winner, playerLooserId: looser, handScore: score, isChickenHand: false,
  isDraw: false, isLastHand: false,
});

async function rejects(promise: Promise<unknown>, status: number): Promise<void> {
  await assert.rejects(promise, (error: unknown) => error instanceof HttpError && error.status === status);
}

describe("hand entry by a player", () => {
  before(requireEmulator);
  // A Play plans the close of the round. These tests plan nothing.
  before(() => setRoundCloseEnqueuer(async () => undefined));
  after(() => setRoundCloseEnqueuer());

  it("previews the hand and the table totals without writing", async () => {
    const fixture = await seedTable();

    const preview = await previewHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4") });

    assert.equal(preview.handId, 1);
    assert.deepEqual(preview.seats, ["1", "2", "3", "4"]);
    assert.deepEqual(preview.handScores, [34, -8, -8, -18]);
    assert.deepEqual(preview.tableScores, ["34", "-8", "-8", "-18"]);
    assert.deepEqual(preview.tablePoints, ["4", "1,5", "1,5", "0"]);
    assert.equal(preview.tableVersion, 0);
    assert.equal((await readHand(fixture.tournamentId, 1, 1, 1)).isDone, false);
    assert.equal((await readTable(fixture.tournamentId, 1, 1)).version, 0);
  });

  it("records the hand, updates the totals and logs the player", async () => {
    const fixture = await seedTable();
    const preview = await previewHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4") });

    const result = await recordHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4"), expectedVersion: preview.tableVersion });

    assert.equal(result.tableVersion, 1);
    const stored = await readHand(fixture.tournamentId, 1, 1, 1);
    assert.equal(stored.isDone, true);
    assert.equal(stored.playerWinnerId, "1");
    const table = await readTable(fixture.tournamentId, 1, 1);
    assert.equal(table.version, 1);
    assert.equal(table.playerEastScore, "34");
    assert.equal(table.playerNorthPoints, "0");
    assert.equal((await getTournamentManifest(fixture.tournamentId)).tableVersions["1_1"], 1);
    const changes = await readChanges(fixture.tournamentId);
    assert.equal(changes[changes.length - 1]?.uid, fixture.uid);
  });

  it("uses the next free hand and adds to the totals", async () => {
    const fixture = await seedTable();
    await recordHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4"), expectedVersion: 0 });

    const preview = await previewHand({ ...at(fixture), uid: fixture.uid, input: hand("2", "") });

    assert.equal(preview.handId, 2);
    assert.deepEqual(preview.handScores, [-18, 54, -18, -18]);
    assert.deepEqual(preview.tableScores, ["16", "46", "-26", "-36"]);
  });

  it("refuses a record when the table changed after the review", async () => {
    const fixture = await seedTable();
    const preview = await previewHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4") });
    await saveTableState({
      ...at(fixture), expectedVersion: 0, tablePatch: {},
      handPatches: [{ handId: 1, patch: { playerWinnerId: "2", playerLooserId: "3", handScore: "9", isDone: true } }],
    });

    await rejects(
      recordHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4"), expectedVersion: preview.tableVersion }),
      409,
    );
  });

  it("refuses a player who does not sit at the table or is not registered", async () => {
    const fixture = await seedTable();

    await rejects(previewHand({ ...at(fixture), uid: fixture.otherUid, input: hand("1", "4") }), 403);
    await rejects(previewHand({ ...at(fixture), uid: "nobody", input: hand("1", "4") }), 403);
  });

  it("refuses a hand before the Play of the Timer and after the match time", async () => {
    const notStarted = await seedTable({ startedMinutesAgo: null });
    const late = await seedTable({ startedMinutesAgo: 300 });

    for (const fixture of [notStarted, late]) {
      await rejects(previewHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4") }), 409);
      await rejects(recordHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4"), expectedVersion: 0 }), 409);
      await rejects(addPenalties({ ...at(fixture), uid: fixture.uid, penalties: ["-10", "", "", ""], expectedVersion: 0 }), 409);
      assert.equal((await readTable(fixture.tournamentId, 1, 1)).version, 0);
    }
  });

  it("refuses an account whose EMA number no longer matches the slot", async () => {
    const otherPerson = await seedTable();
    const otherAccount = await seedTable();
    // The slot holds another person now, or the account owns another EMA number now.
    await db.doc(`tournaments/${otherPerson.tournamentId}/players/1`).update({ assignedEmaId: "E77" });
    await db.doc(`users/${otherAccount.uid}`).update({ emaId: "E99" });

    for (const fixture of [otherPerson, otherAccount]) {
      await rejects(previewHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4") }), 403);
      await rejects(recordHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4"), expectedVersion: 0 }), 403);
    }
  });

  it("follows the clock of the server: a reset stops the hands until the next Play", async () => {
    const fixture = await seedTable();
    await previewHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4") });

    await updateRoundClock({ tournamentId: fixture.tournamentId, roundId: 1, action: { kind: "reset" }, force: true, actor: null });
    await rejects(previewHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4") }), 409);
    await rejects(recordHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4"), expectedVersion: 0 }), 409);

    await updateRoundClock({ tournamentId: fixture.tournamentId, roundId: 1, action: { kind: "start", agoMs: 0 }, actor: null });
    await previewHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4") });
  });

  it("refuses the hands of a completed tournament", async () => {
    const fixture = await seedTable();
    await db.doc(`tournaments/${fixture.tournamentId}`).update({ isCompleted: true });

    await rejects(recordHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4"), expectedVersion: 0 }), 409);
  });

  it("refuses totals-only tables and tables without four seats", async () => {
    const totalsOnly = await seedTable({ totalsOnly: true });
    const noSeats = await seedTable({ seats: false });

    await rejects(previewHand({ ...at(totalsOnly), uid: totalsOnly.uid, input: hand("1", "4") }), 409);
    await rejects(previewHand({ ...at(noSeats), uid: noSeats.uid, input: hand("1", "4") }), 409);
  });

  it("refuses values that are not a valid hand", async () => {
    const fixture = await seedTable();

    await rejects(previewHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "1") }), 400);
    await rejects(previewHand({ ...at(fixture), uid: fixture.uid, input: hand("9", "1") }), 400);
    assert.throws(() => parseHandInput({ playerWinnerId: "1", playerLooserId: "4", handScore: "7" }), HttpError);
    assert.throws(() => parseHandInput({ playerWinnerId: "1", playerLooserId: "", handScore: "10", isChickenHand: true }), HttpError);
    // A chicken hand has 16 points at most: 8 of the hand and 8 flowers.
    assert.throws(() => parseHandInput({ playerWinnerId: "1", playerLooserId: "4", handScore: "17", isChickenHand: true }), HttpError);
    assert.equal(parseHandInput({ playerWinnerId: "1", playerLooserId: "4", handScore: "16", isChickenHand: true }).isChickenHand, true);
  });

  it("marks the table completed when the player flags the last hand", async () => {
    const fixture = await seedTable();

    await recordHand({ ...at(fixture), uid: fixture.uid, input: { ...hand("1", "4"), isLastHand: true }, expectedVersion: 0 });

    const table = await readTable(fixture.tournamentId, 1, 1);
    assert.equal(table.isCompleted, true);
    assert.equal(table.playerEastScore, "34");
    await rejects(previewHand({ ...at(fixture), uid: fixture.uid, input: hand("2", "3") }), 409);
  });

  it("records a draw as a hand with zero for every seat", async () => {
    const fixture = await seedTable();
    const draw = parseHandInput({ isDraw: true });

    const preview = await previewHand({ ...at(fixture), uid: fixture.uid, input: draw });
    assert.deepEqual(preview.handScores, [0, 0, 0, 0]);
    await recordHand({ ...at(fixture), uid: fixture.uid, input: draw, expectedVersion: 0 });

    const saved = await readHand(fixture.tournamentId, 1, 1, 1);
    assert.equal(saved.isDone, true);
    assert.equal(saved.playerWinnerId, "");
    assert.equal(saved.handScore, "0");
    assert.equal((await readTable(fixture.tournamentId, 1, 1)).playerEastScore, "0");
  });

  it("parses the penalties of a request", () => {
    const base = { playerSouthPenalty: "-15", playerEastPenalty: "5", playerWestPenalty: "5", playerNorthPenalty: "5" };
    assert.throws(() => parsePenaltyInput({}), HttpError);
    assert.throws(() => parsePenaltyInput({ playerSouthPenalty: "abc" }), HttpError);
    // Every penalty needs a negative value.
    assert.throws(() => parsePenaltyInput({ playerSouthPenalty: "+5" }), HttpError);
    assert.throws(() => parsePenaltyInput({ playerSouthPenalty: "-5;5", playerEastPenalty: ";5" }), HttpError);
    assert.deepEqual(parsePenaltyInput(base), ["5", "-15", "5", "5"]);
    // A second penalty in the same request.
    assert.deepEqual(
      parsePenaltyInput({ playerSouthPenalty: "-15;5", playerEastPenalty: "+5;-15", playerWestPenalty: "5;5", playerNorthPenalty: "5;5" }),
      ["5;-15", "-15;5", "5;5", "5;5"],
    );
  });

  it("adds penalties to the hand in play without finishing the hand", async () => {
    const fixture = await seedTable();

    const first = await addPenalties({
      ...at(fixture), uid: fixture.uid, penalties: ["5", "-15", "5", "5"], expectedVersion: 0,
    });
    assert.equal(first.handId, 1);
    assert.equal(first.tableVersion, 1);
    // A second penalty goes after the first one.
    await addPenalties({ ...at(fixture), uid: fixture.uid, penalties: ["", "", "-4", ""], expectedVersion: 1 });

    const pending = await readHand(fixture.tournamentId, 1, 1, 1);
    assert.equal(pending.isDone, false);
    assert.deepEqual(
      [pending.playerEastPenalty, pending.playerSouthPenalty, pending.playerWestPenalty, pending.playerNorthPenalty],
      ["5;", "-15;", "5;-4", "5;"],
    );
    // The hand in play keeps its penalties when the result is saved, and they count in the totals.
    const result = await recordHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4"), expectedVersion: 2 });
    assert.deepEqual(result.handScores, [39, -23, -7, -13]);
    const saved = await readHand(fixture.tournamentId, 1, 1, 1);
    assert.equal(saved.playerWestPenalty, "5;-4");
  });

  it("refuses penalties from a player who is not at the table or with an old table version", async () => {
    const fixture = await seedTable();

    await rejects(addPenalties({ ...at(fixture), uid: fixture.otherUid, penalties: ["", "-5", "", ""], expectedVersion: 0 }), 403);
    await rejects(addPenalties({ ...at(fixture), uid: fixture.uid, penalties: ["", "-5", "", ""], expectedVersion: 7 }), 409);
  });

  it("keeps the table open when the hand is not the last one", async () => {
    const fixture = await seedTable();

    await recordHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4"), expectedVersion: 0 });

    assert.equal((await readTable(fixture.tournamentId, 1, 1)).isCompleted, false);
  });

  it("completes the table with the sixteenth hand, which the app sends without the last-hand flag", async () => {
    const fixture = await seedTable();
    for (let handId = 1; handId <= 15; handId++) {
      await recordHand({ ...at(fixture), uid: fixture.uid, input: parseHandInput({ isDraw: true }), expectedVersion: handId - 1 });
    }
    assert.equal((await readTable(fixture.tournamentId, 1, 1)).isCompleted, false);

    const last = await recordHand({ ...at(fixture), uid: fixture.uid, input: hand("2", "3"), expectedVersion: 15 });

    assert.equal(last.handId, 16);
    const table = await readTable(fixture.tournamentId, 1, 1);
    assert.equal(table.isCompleted, true);
    assert.equal(table.playerSouthScore, "34");
    await rejects(previewHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4") }), 409);
  });

  it("applies one hand when two records race with the same version", async () => {
    const fixture = await seedTable();

    const results = await Promise.allSettled([
      recordHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4"), expectedVersion: 0 }),
      recordHand({ ...at(fixture), uid: fixture.uid, input: hand("2", "3"), expectedVersion: 0 }),
    ]);

    assert.equal(results.filter((result) => result.status === "fulfilled").length, 1);
    assert.equal((await readTable(fixture.tournamentId, 1, 1)).version, 1);
  });

  // The medium game day (16 tables): every save writes the tournament document, and when the saves also read it in
  // their transaction they waited for each other (p95 2.3 s). The tournament is read outside the transaction now.
  it("saves the hands of many tables at once, and the tournament keeps the version of each table", async () => {
    const tables = Array.from({ length: 16 }, (_, index) => index + 1);
    const tournamentId = await seedTournament({ tables: tables.map((tableId) => ({ roundId: 1, tableId })) });
    await startMatch(tournamentId, 10);
    await Promise.all(tables.map((tableId) => db.doc(`tournaments/${tournamentId}/tables/1_${tableId}`).update({
      playerEastId: "1", playerSouthId: "2", playerWestId: "3", playerNorthId: "4",
    })));
    const uid = `u-${tournamentId}-1`;
    await giveEmaIdToAccount(uid, "E1");
    await seatEmaId(tournamentId, 1, "E1");

    const started = Date.now();
    for (const expectedVersion of [0, 1, 2]) {
      const results = await Promise.allSettled(tables.map((tableId) => recordHand({
        tournamentId, roundId: 1, tableId, uid, input: hand("1", "4"), expectedVersion,
      })));
      const failed = results.filter((result) => result.status === "rejected");
      assert.deepEqual(failed.map((result) => String((result as PromiseRejectedResult).reason)), []);
    }
    // In the emulator the 48 saves take about 3 s. With the tournament read in the transaction they took about 35 s,
    // as the transactions of the tables wait for each other.
    const elapsed = Date.now() - started;
    assert.ok(elapsed < 15_000, `48 saves at 16 tables took ${elapsed} ms`);

    for (const tableId of tables) {
      assert.equal((await readTable(tournamentId, 1, tableId)).version, 3);
      assert.equal((await readHand(tournamentId, 1, tableId, 3)).isDone, true);
    }
    const tournament = (await db.doc(`tournaments/${tournamentId}`).get()).data() ?? {};
    const versions = (tournament.dataVersions as { tableVersions?: Record<string, number> }).tableVersions ?? {};
    assert.deepEqual(versions, Object.fromEntries(tables.map((tableId) => [`1_${tableId}`, 3])));
    const manifest = await getTournamentManifest(tournamentId);
    assert.equal(Object.values(manifest.tableVersions ?? {}).filter((version) => version === 3).length, 16);
  });

  it("saves the first hand of 60 tables at once without an error, and writes the versions after it", async () => {
    // The large game day (60 tables): with the tournament written in the transaction, Firestore aborted some saves for
    // contention. The tournament is now written after the transaction.
    const tables = Array.from({ length: 60 }, (_, index) => index + 1);
    const tournamentId = await seedTournament({ tables: tables.map((tableId) => ({ roundId: 1, tableId })) });
    await startMatch(tournamentId, 10);
    await Promise.all(tables.map((tableId) => db.doc(`tournaments/${tournamentId}/tables/1_${tableId}`).update({
      playerEastId: "1", playerSouthId: "2", playerWestId: "3", playerNorthId: "4",
    })));
    const uid = `u-${tournamentId}-1`;
    await giveEmaIdToAccount(uid, "E1");
    await seatEmaId(tournamentId, 1, "E1");

    const results = await Promise.allSettled(tables.map((tableId) => recordHand({
      tournamentId, roundId: 1, tableId, uid, input: hand("1", "4"), expectedVersion: 0,
    })));
    assert.deepEqual(results.filter((result) => result.status === "rejected").map((result) => String((result as PromiseRejectedResult).reason)), []);

    const tournament = (await db.doc(`tournaments/${tournamentId}`).get()).data() ?? {};
    const versions = (tournament.dataVersions as { tableVersions?: Record<string, number> }).tableVersions ?? {};
    assert.deepEqual(versions, Object.fromEntries(tables.map((tableId) => [`1_${tableId}`, 1])));
    assert.notEqual(tournament.isCompleted, true);
  });

  it("still refuses a hand once the tournament is completed, though it reads the tournament outside the transaction", async () => {
    const fixture = await seedTable();
    await recordHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4"), expectedVersion: 0 });
    await db.doc(`tournaments/${fixture.tournamentId}`).update({ isCompleted: true });

    await rejects(recordHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4"), expectedVersion: 1 }), 409);
    assert.equal((await readTable(fixture.tournamentId, 1, 1)).version, 1);
  });
});

/** Plans round 1 to start [minutesAhead] minutes from now, in UTC. No Timer started it. */
async function planRound(tournamentId: string, minutesAhead: number): Promise<void> {
  const planned = new Date(Date.now() + minutesAhead * 60_000).toISOString();
  await db.doc(`tournaments/${tournamentId}`).update({
    numRounds: 1,
    timeZone: "UTC",
    matchDurationMinutes: 120,
    roundSchedules: [{ roundId: 1, date: planned.slice(0, 10), startTime: planned.slice(11, 16) }],
  });
}

describe("seats set by a player", () => {
  before(requireEmulator);

  const seats = ["3", "1", "4", "2"] as [string, string, string, string];

  it("sets the seats a few minutes before the start, and the hands still wait for the Play", async () => {
    const fixture = await seedTable({ seats: false, startedMinutesAgo: null });
    await planRound(fixture.tournamentId, 5);

    const result = await assignSeats({ ...at(fixture), uid: fixture.uid, seats, expectedVersion: 0 });

    assert.equal(result.tableVersion, 1);
    const table = await readTable(fixture.tournamentId, 1, 1);
    assert.deepEqual([table.playerEastId, table.playerSouthId, table.playerWestId, table.playerNorthId], seats);
    const changes = await readChanges(fixture.tournamentId);
    assert.equal(changes[changes.length - 1]?.source, "player");
    await rejects(previewHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4") }), 409);
    // The players can change the seats again until the first hand.
    await assignSeats({ ...at(fixture), uid: fixture.uid, seats: ["1", "2", "3", "4"], expectedVersion: 1 });
    assert.equal((await readTable(fixture.tournamentId, 1, 1)).playerEastId, "1");
  });

  it("refuses the seats long before the planned start", async () => {
    const fixture = await seedTable({ seats: false, startedMinutesAgo: null });
    await planRound(fixture.tournamentId, 30);

    await rejects(assignSeats({ ...at(fixture), uid: fixture.uid, seats, expectedVersion: 0 }), 409);
    assert.equal((await readTable(fixture.tournamentId, 1, 1)).version, 0);
  });

  it("refuses the seats and the hands of a past round that never got its gong", async () => {
    const fixture = await seedTable({ seats: false, startedMinutesAgo: null });
    await planRound(fixture.tournamentId, -24 * 60);

    await assert.rejects(
      assignSeats({ ...at(fixture), uid: fixture.uid, seats, expectedVersion: 0 }),
      (error: unknown) => error instanceof HttpError && (error.details as { code?: string })?.code === "SEATS_TIME_OVER",
    );
    assert.equal((await readTable(fixture.tournamentId, 1, 1)).version, 0);
    const seated = await seedTable({ startedMinutesAgo: null });
    await planRound(seated.tournamentId, -24 * 60);
    await assert.rejects(
      recordHand({ ...at(seated), uid: seated.uid, input: hand("1", "4"), expectedVersion: 0 }),
      (error: unknown) => error instanceof HttpError && (error.details as { code?: string })?.code === "ROUND_TIME_OVER",
    );
  });

  it("refuses the seats of a round once a later round started", async () => {
    const fixture = await seedTable({ seats: false, startedMinutesAgo: null });
    await db.doc(`tournaments/${fixture.tournamentId}`).update({
      numRounds: 2,
      "roundClocks.2": { startedAtMs: Date.now() - 60_000, pausedAtMs: null, pausedMs: 0, adjustMs: 0 },
    });

    await rejects(assignSeats({ ...at(fixture), uid: fixture.uid, seats, expectedVersion: 0 }), 409);
  });

  it("accepts the seats in a round that the Timer started early", async () => {
    const fixture = await seedTable({ seats: false, startedMinutesAgo: 1 });
    await db.doc(`tournaments/${fixture.tournamentId}`).update({
      roundSchedules: [{ roundId: 1, date: "2099-01-01", startTime: "10:00" }],
    });

    await assignSeats({ ...at(fixture), uid: fixture.uid, seats, expectedVersion: 0 });

    assert.equal((await readTable(fixture.tournamentId, 1, 1)).playerEastId, "3");
  });

  it("refuses the seats after the first hand or the first penalty", async () => {
    const fixture = await seedTable();
    await recordHand({ ...at(fixture), uid: fixture.uid, input: hand("1", "4"), expectedVersion: 0 });
    const penalized = await seedTable();
    await addPenalties({ ...at(penalized), uid: penalized.uid, penalties: ["", "-5", "", ""], expectedVersion: 0 });

    await rejects(assignSeats({ ...at(fixture), uid: fixture.uid, seats, expectedVersion: 1 }), 409);
    await rejects(assignSeats({ ...at(penalized), uid: penalized.uid, seats, expectedVersion: 1 }), 409);
  });

  it("refuses the seats after the match time and in a completed tournament", async () => {
    const over = await seedTable({ seats: false, startedMinutesAgo: 200 });
    const completed = await seedTable({ seats: false });
    await db.doc(`tournaments/${completed.tournamentId}`).update({ isCompleted: true });

    await rejects(assignSeats({ ...at(over), uid: over.uid, seats, expectedVersion: 0 }), 409);
    await rejects(assignSeats({ ...at(completed), uid: completed.uid, seats, expectedVersion: 0 }), 409);
    assert.equal((await readTable(over.tournamentId, 1, 1)).version, 0);
  });

  it("refuses other players, a player who is not at the table and an old version", async () => {
    const fixture = await seedTable({ seats: false });

    await rejects(assignSeats({ ...at(fixture), uid: fixture.uid, seats: ["1", "2", "3", "9"], expectedVersion: 0 }), 400);
    await rejects(assignSeats({ ...at(fixture), uid: fixture.otherUid, seats, expectedVersion: 0 }), 403);
    await rejects(assignSeats({ ...at(fixture), uid: fixture.uid, seats, expectedVersion: 4 }), 409);
    assert.throws(() => parseSeatsInput({ playerEastId: "1", playerSouthId: "1", playerWestId: "3", playerNorthId: "4" }), HttpError);
    assert.throws(() => parseSeatsInput({ playerEastId: "1", playerSouthId: "2", playerWestId: "3" }), HttpError);
    assert.deepEqual(parseSeatsInput({ playerEastId: 4, playerSouthId: "3", playerWestId: "2", playerNorthId: "1" }), ["4", "3", "2", "1"]);
  });
});
