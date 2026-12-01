import assert from "node:assert/strict";
import { before, describe, it } from "node:test";

import { db } from "../firebase";
import { HttpError } from "../api/httpError";
import { newTournamentId, requireEmulator } from "../testing/firestoreFixtures";
import { setMailTransportForTests, type OutgoingEmail } from "./mailService";
import { withdrawPlayers } from "./playerCountDuring";
import { checkTournamentIntegrity } from "./tournamentIntegrity";
import { listTournamentPlayers } from "./tournamentContentService";
import { createTournament } from "./tournamentsService";
import type { DrawTable } from "./tournamentDraw";
import { searchRoundsLeft as search } from "../testing/draw";

/**
 * 20 players in 5 groups of 4 and 3 rounds without repeats: round 1 by groups, then table t takes member k of group
 * (t + s·k) mod 5 for s = 1, 2. With teams, the teams are the tables of round 2, so round 1 never seats two of one team.
 */
function draw20(isTeams: boolean) {
  const member = (group: number, k: number) => group * 4 + k + 1;
  const tables: DrawTable[] = [];
  for (let t = 0; t < 5; t++) tables.push({ roundId: 1, tableId: t + 1, playerIds: [0, 1, 2, 3].map((k) => member(t, k)) });
  [1, 2].forEach((step, index) => {
    for (let t = 0; t < 5; t++) tables.push({ roundId: index + 2, tableId: t + 1, playerIds: [0, 1, 2, 3].map((k) => member((t + step * k) % 5, k)) });
  });
  if (!isTeams) return { players: Array.from({ length: 20 }, (_, index) => ({ id: index + 1, team: 0 })), tables };
  const teamOf = new Map<number, number>();
  tables.filter((table) => table.roundId === 2).forEach((table) => table.playerIds.forEach((id) => teamOf.set(id, table.tableId)));
  // Round 2 is the teams themselves: it becomes round 1 by groups, and round 1 takes the diagonals of step 3.
  const rounds = [
    tables.filter((table) => table.roundId === 1),
    Array.from({ length: 5 }, (_, t) => ({ roundId: 2, tableId: t + 1, playerIds: [0, 1, 2, 3].map((k) => member((t + 3 * k) % 5, k)) })),
    tables.filter((table) => table.roundId === 3),
  ];
  return { players: Array.from({ length: 20 }, (_, index) => ({ id: index + 1, team: teamOf.get(index + 1)! })), tables: rounds.flat() };
}

async function create(isTeams: boolean) {
  const { players, tables } = draw20(isTeams);
  const tournament = await createTournament({
    name: `Leave ${newTournamentId()}`, shortName: "LV", organizerIds: ["org-es"], eventStartDate: "2027-02-01", eventEndDate: "2027-02-02",
    hostCountry: "ES", hostCity: "Madrid", isTeams, numPlayers: 20, numRounds: 3, numTries: 1, players, tables, createdByUid: "u-test",
    roundSchedules: [1, 2, 3].map((roundId) => ({ roundId, date: "2027-02-01", startTime: `${9 + roundId}:00` })),
  });
  const ref = db.collection("tournaments").doc(tournament.id);
  const tag = String(Date.now()).slice(-5);
  for (const player of players) {
    await ref.collection("players").doc(String(player.id)).update({ assignedEmaId: `9${tag}${String(player.id).padStart(2, "0")}`, name: `Person ${player.id}` });
  }
  return { id: tournament.id, ref, players, tables };
}

/** Marks round [roundId] as played: every table completed with data. */
async function play(ref: FirebaseFirestore.DocumentReference, roundId: number) {
  const tables = await ref.collection("tables").where("roundId", "==", roundId).get();
  for (const table of tables.docs) await table.ref.update({ hasProgress: true, isCompleted: true, completionStatus: "completed" });
  await ref.update({ tablesWithProgress: (await ref.collection("tables").where("hasProgress", "==", true).get()).size });
}

async function playedTables(ref: FirebaseFirestore.DocumentReference, beforeRound: number): Promise<DrawTable[]> {
  const tables = await ref.collection("tables").where("roundId", "<", beforeRound).get();
  return tables.docs.map((doc) => ({ roundId: doc.get("roundId"), tableId: doc.get("tableId"), playerIds: doc.get("playerIds") }));
}

async function expectConflict(promise: Promise<unknown>, code: string) {
  await assert.rejects(promise, (error: unknown) => error instanceof HttpError && (error.details as { code?: string } | undefined)?.code === code);
}

describe("people who leave during the tournament", () => {
  before(requireEmulator);

  it("keeps the people who leave, struck through, and draws only the rounds left", async () => {
    const { id, ref, players } = await create(false);
    await play(ref, 1);
    const removed = [1, 6, 11, 16];
    const stay = players.filter((player) => !removed.includes(player.id));
    const tables = search(stay, await playedTables(ref, 2), [2, 3], false);
    const before = await ref.collection("tables").doc("1_1").get();

    const result = await withdrawPlayers({
      tournamentId: id, numTries: 3, fromRound: 2, players: stay, tables, removedSlotIds: removed, keepResults: true, teamPointsByRound: true, uid: "u-admin",
    });

    assert.equal(result.tournament.numPlayers, 16);
    assert.equal(result.previousPlayers, 20);
    assert.equal(result.fromRound, 2);
    assert.deepEqual(result.removed.map((person) => person.slotId), removed);
    // The slots stay, with their person, and the withdrawal.
    const slots = await listTournamentPlayers(id);
    assert.equal(slots.length, 20);
    const one = slots.find((slot) => slot.id === 1)!;
    assert.deepEqual(one.withdrawal, { fromRound: 2, keepsResults: true });
    assert.match(one.assignedEmaId ?? "", /^9/);
    assert.equal(slots.find((slot) => slot.id === 2)!.withdrawal, null);
    // Round 1 is as it was played; rounds 2 and 3 have 4 tables without the people who left.
    const after = await ref.collection("tables").doc("1_1").get();
    assert.deepEqual(after.get("playerIds"), before.get("playerIds"));
    assert.equal(after.get("isCompleted"), true);
    const all = await ref.collection("tables").get();
    assert.deepEqual(all.docs.map((doc) => doc.id).sort(), ["1_1", "1_2", "1_3", "1_4", "1_5", "2_1", "2_2", "2_3", "2_4", "3_1", "3_2", "3_3", "3_4"]);
    const left = all.docs.filter((doc) => doc.get("roundId") >= 2);
    assert.ok(left.every((doc) => (doc.get("playerIds") as number[]).every((player) => !removed.includes(player))));
    assert.ok(left.every((doc) => doc.get("version") === 1));
    assert.equal((await ref.collection("tables").doc("2_5").collection("hands").get()).size, 0);
    const tournament = await ref.get();
    assert.equal(tournament.get("numTries"), 3);
    assert.equal(tournament.get("dataVersions")?.tableVersions?.["2_1"], 1);
    const log = await ref.collection("playerLog").get();
    assert.deepEqual(log.docs.map((doc) => doc.get("next")), [{ numPlayers: 16, fromRound: 2 }]);

    // The integrity check finds the tournament right: the people who left have no table in rounds 2 and 3.
    const [playerDocs, teamDocs, roundDocs, tableDocs] = await Promise.all([
      ref.collection("players").get(), ref.collection("teams").get(), ref.collection("rounds").get(), ref.collection("tables").get(),
    ]);
    const report = checkTournamentIntegrity(id, {
      tournament: (await ref.get()).data()!,
      players: playerDocs.docs.map((doc) => ({ id: doc.id, data: doc.data() })),
      teams: teamDocs.docs.map((doc) => ({ id: doc.id, data: doc.data() })),
      rounds: roundDocs.docs.map((doc) => ({ id: doc.id, data: doc.data() })),
      tables: await Promise.all(tableDocs.docs.map(async (doc) => ({
        id: doc.id, data: doc.data(), hands: (await doc.ref.collection("hands").get()).docs.map((hand) => ({ id: hand.id, data: hand.data() })),
      }))),
      registry: new Map(),
    });
    const tableFindings = report.findings.filter((finding) => finding.code.startsWith("tables.count") || finding.code.startsWith("tables.withdrawn")
      || finding.code.startsWith("tables.playerMissing") || finding.code === "players.count");
    assert.deepEqual(tableFindings, []);

    // A second withdrawal, after round 2: the people who left before are not part of it, and 16 is the minimum.
    await play(ref, 2);
    const stay2 = stay.filter((player) => ![2, 3, 4, 5].includes(player.id));
    await expectConflict(withdrawPlayers({
      tournamentId: id, numTries: 1, fromRound: 3, players: stay2, tables: [], removedSlotIds: [2, 3, 4, 5], keepResults: true, teamPointsByRound: true, uid: "u-admin",
    }), "BAD_PLAYER_COUNT");
  });

  it("refuses a tournament that has not started, a round that got data, and a finished draw", async () => {
    const { id, ref, players } = await create(false);
    const removed = [1, 6, 11, 16];
    const stay = players.filter((player) => !removed.includes(player.id));
    const tables = search(stay, [], [2, 3], false);
    const call = (fromRound: number, list = tables) => withdrawPlayers({
      tournamentId: id, numTries: 1, fromRound, players: stay, tables: list, removedSlotIds: removed, keepResults: true, teamPointsByRound: true, uid: "u-admin",
    });
    await expectConflict(call(2), "TOURNAMENT_NOT_STARTED");
    await play(ref, 1);
    await play(ref, 2);
    // The app read the tables before round 2 got data.
    await expectConflict(call(2), "ROUND_STARTED");
    await play(ref, 3);
    await expectConflict(call(4), "NO_ROUNDS_LEFT");
  });

  it("refuses a draw that repeats the rivals of the rounds played beyond the limit", async () => {
    const { id, ref, players } = await create(false);
    await play(ref, 1);
    const removed = [1, 2, 3, 4];
    const stay = players.filter((player) => !removed.includes(player.id));
    // Rounds 2 and 3 seat the groups of round 1 again: three meetings with the limit of 2.
    const again = (roundId: number) => [1, 2, 3, 4].map((t) => ({ roundId, tableId: t, playerIds: [0, 1, 2, 3].map((k) => t * 4 + k + 1) }));
    await assert.rejects(
      withdrawPlayers({
        tournamentId: id, numTries: 1, fromRound: 2, players: stay, tables: [...again(2), ...again(3)], removedSlotIds: removed, keepResults: true, teamPointsByRound: true, uid: "u-admin",
      }),
      (error: unknown) => error instanceof HttpError && (error.details as { code?: string }).code === "BAD_DRAW",
    );
    // Nothing changed.
    const slots = await listTournamentPlayers(id);
    assert.ok(slots.every((slot) => slot.withdrawal == null));
    assert.equal((await ref.get()).get("numPlayers"), 20);
  });

  it("with teams, keeps the team of before for the person who changes team, and annuls the rounds played when asked", async () => {
    const { id, ref, players } = await create(true);
    await play(ref, 1);
    // Three of one team and one of another leave: the 4th of the first team completes the second (Ernesto, 22-nov).
    const teamA = players.filter((player) => player.team === players[0].team).map((player) => player.id);
    const teamB = players.find((player) => player.team !== players[0].team)!.team;
    const fromB = players.find((player) => player.team === teamB)!.id;
    const removed = [...teamA.slice(0, 3), fromB].sort((a, b) => a - b);
    const mover = teamA[3];
    const stay = players.filter((player) => !removed.includes(player.id)).map((player) => (player.id === mover ? { ...player, team: teamB } : player));
    const tables = search(stay, await playedTables(ref, 2), [2, 3], true);

    // An incomplete team is refused.
    await expectConflict(withdrawPlayers({
      tournamentId: id, numTries: 1, fromRound: 2, players: players.filter((player) => !removed.includes(player.id)), tables,
      removedSlotIds: removed, keepResults: false, teamPointsByRound: false, uid: "u-admin",
    }), "PARTIAL_TEAM");

    await withdrawPlayers({
      tournamentId: id, numTries: 1, fromRound: 2, players: stay, tables, removedSlotIds: removed, keepResults: false, teamPointsByRound: false, uid: "u-admin",
    });
    const slots = await listTournamentPlayers(id);
    const moved = slots.find((slot) => slot.id === mover)!;
    assert.equal(moved.team, teamB);
    assert.deepEqual(moved.formerTeams, [{ team: players[0].team, untilRound: 1 }]);
    assert.equal(moved.teamPointsToCurrent, true);
    assert.deepEqual(slots.find((slot) => slot.id === removed[0])!.withdrawal, { fromRound: 2, keepsResults: false });
    // The teams stay: the people who left keep their team.
    assert.equal(slots.find((slot) => slot.id === removed[0])!.team, players[0].team);
    assert.ok((await ref.collection("teams").doc(String(players[0].team)).get()).exists);
  });
});

describe("the emails of people who leave during the tournament", () => {
  before(requireEmulator);

  it("sends none unless the organizer asks for them", async () => {
    const { id, ref, players } = await create(false);
    await play(ref, 1);
    await ref.collection("players").doc("2").update({ email: "two@example.com" });
    const removed = [1, 6, 11, 16];
    const stay = players.filter((player) => !removed.includes(player.id));
    const sent: OutgoingEmail[] = [];
    setMailTransportForTests(async (email) => { sent.push(email); });
    try {
      const result = await withdrawPlayers({
        tournamentId: id, numTries: 1, fromRound: 2, players: stay, tables: search(stay, await playedTables(ref, 2), [2, 3], false),
        removedSlotIds: removed, keepResults: true, teamPointsByRound: true, uid: "u-admin",
      });
      assert.deepEqual(result.emails, { sent: 0, noEmail: [], failed: [] });
      assert.equal(sent.length, 0);
    } finally {
      setMailTransportForTests(null);
    }
  });

  it("tells the people who stay which rounds were drawn again, and the people who leave what happens to their results", async () => {
    const { id, ref, players } = await create(false);
    await play(ref, 1);
    await ref.update({ contactEmail: "org@example.com" });
    await ref.collection("players").doc("2").update({ email: "stays@example.com" });
    await ref.collection("players").doc("1").update({ email: "leaves@example.com" });
    await ref.collection("players").doc("6").update({ email: "fails@example.com" });
    const removed = [1, 6, 11, 16];
    const stay = players.filter((player) => !removed.includes(player.id));
    const sent: OutgoingEmail[] = [];
    setMailTransportForTests(async (email) => {
      if (email.to === "fails@example.com") throw new Error("SMTP down");
      sent.push(email);
    });
    try {
      const result = await withdrawPlayers({
        tournamentId: id, numTries: 1, fromRound: 2, players: stay, tables: search(stay, await playedTables(ref, 2), [2, 3], false),
        removedSlotIds: removed, keepResults: false, teamPointsByRound: true, sendEmails: true, uid: "u-admin",
      });
      const to = (address: string) => sent.find((email) => email.to === address);
      // The organization is in Spain: Spanish.
      assert.match(to("stays@example.com")?.subject ?? "", /^Mesas nuevas en /);
      assert.match(to("stays@example.com")?.text ?? "", /las mesas de las rondas 2 a 3 se han sorteado de nuevo/);
      assert.match(to("stays@example.com")?.text ?? "", /\/\?tournament=/);
      assert.match(to("leaves@example.com")?.subject ?? "", /^Ya no juegas en /);
      assert.match(to("leaves@example.com")?.text ?? "", /desde la ronda 2\./);
      assert.match(to("leaves@example.com")?.text ?? "", /quedan anulados/);
      assert.match(to("leaves@example.com")?.text ?? "", /org@example\.com/);
      assert.ok(sent.every((email) => email.replyTo === "org@example.com"));
      // 20 people with a person: 2 sent, 1 failed, 17 without an address. A failed email never undoes the change.
      assert.equal(result.emails.sent, 2);
      assert.equal(result.emails.failed.length, 1);
      assert.equal(result.emails.noEmail.length, 17);
      assert.equal((await ref.get()).get("numPlayers"), 16);
    } finally {
      setMailTransportForTests(null);
    }
  });

  it("with teams, tells the person who changes team the name of the new one", async () => {
    const { id, ref, players } = await create(true);
    await play(ref, 1);
    const teamA = players.filter((player) => player.team === players[0].team).map((player) => player.id);
    const teamB = players.find((player) => player.team !== players[0].team)!.team;
    const fromB = players.find((player) => player.team === teamB)!.id;
    const removed = [...teamA.slice(0, 3), fromB].sort((a, b) => a - b);
    const mover = teamA[3];
    await ref.collection("teams").doc(String(teamB)).set({ name: "Dragons" }, { merge: true });
    await ref.collection("players").doc(String(mover)).update({ email: "mover@example.com" });
    const stay = players.filter((player) => !removed.includes(player.id)).map((player) => (player.id === mover ? { ...player, team: teamB } : player));
    const sent: OutgoingEmail[] = [];
    setMailTransportForTests(async (email) => { sent.push(email); });
    try {
      await withdrawPlayers({
        tournamentId: id, numTries: 1, fromRound: 2, players: stay, tables: search(stay, await playedTables(ref, 2), [2, 3], true),
        removedSlotIds: removed, keepResults: true, teamPointsByRound: true, sendEmails: true, uid: "u-admin",
      });
      const text = sent.find((email) => email.to === "mover@example.com")?.text ?? "";
      assert.match(text, /las mesas de las rondas 2 a 3 se han sorteado de nuevo/);
      assert.match(text, /Ahora juegas en el equipo Dragons\./);
    } finally {
      setMailTransportForTests(null);
    }
  });
});
