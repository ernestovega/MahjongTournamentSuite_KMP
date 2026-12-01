import assert from "node:assert/strict";
import { after, before, describe, it } from "node:test";

import { db } from "../firebase";
import { ACTIVITY_COLLECTION } from "../services/activityLog";
import { createTournament } from "../services/tournamentsService";
import { createAccount, requireAuthEmulator, startServer, type TestAccount, type TestServer } from "../testing/authFixtures";
import { searchRoundsLeft, validDrawTables } from "../testing/draw";
import { seedOrganization } from "../testing/firestoreFixtures";
import { fullRoundSchedules } from "../testing/schedule";

/**
 * The route that changes the number of players of a tournament before its first hand, through the real app: who
 * may call it, how it reads the body, and what it records. The service rules are in playerCountChange.integration.
 */
describe("change of the number of players through the API", () => {
  let server: TestServer;
  let superAdmin: TestAccount;
  let clubAdmin: TestAccount;
  let foreignClubAdmin: TestAccount;
  let player: TestAccount;

  before(async () => {
    requireAuthEmulator();
    await seedOrganization({ id: "org-es", country: "ES" });
    await seedOrganization({ id: "org-se", country: "SE" });
    server = await startServer();
    superAdmin = await createAccount({ role: "SUPER_ADMIN" });
    clubAdmin = await createAccount({ role: "CLUB_ADMIN", organizations: ["org-es"] });
    foreignClubAdmin = await createAccount({ role: "CLUB_ADMIN", organizations: ["org-se"] });
    player = await createAccount({ role: "PLAYER" });
  });
  after(async () => server.close());

  async function tournamentOf(numPlayers: number) {
    const tournament = await createTournament({
      name: "Player count API", shortName: "PCAPI", organizerIds: ["org-es"], eventStartDate: "2027-02-01", eventEndDate: "2027-02-01",
      hostCountry: "ES", hostCity: "Madrid", isTeams: false, numPlayers, numRounds: 2, numTries: 1,
      players: Array.from({ length: numPlayers }, (_, index) => ({ id: index + 1, team: 0 })),
      tables: validDrawTables(numPlayers, 2), roundSchedules: fullRoundSchedules(2, "2027-02-01"), createdByUid: superAdmin.uid,
    });
    return tournament.id;
  }

  const body = (numPlayers: number, removedSlotIds: number[] = []) => ({
    numTries: 12,
    players: Array.from({ length: numPlayers }, (_, index) => ({ id: index + 1, team: 0 })),
    tables: validDrawTables(numPlayers, 2),
    removedSlotIds,
    waitingEmaIds: [],
  });

  it("lets an admin and the club admin of the organizer change it, and records the activity", async () => {
    const id = await tournamentOf(20);
    const reply = await server.request("POST", `/tournaments/${id}/player-count`, { token: clubAdmin.token, body: body(16, [17, 18, 19, 20]) });
    assert.equal(reply.status, 200, JSON.stringify(reply.body));
    const answer = reply.body as { tournament: { numPlayers: number }; emails: { sent: number; noEmail: string[]; failed: string[] } };
    assert.equal(answer.tournament.numPlayers, 16);
    // The slots of this tournament have no people: nobody to tell.
    assert.deepEqual(answer.emails, { sent: 0, noEmail: [], failed: [] });
    assert.equal((reply.body as { tournament: { hasTableData: boolean } }).tournament.hasTableData, false);

    const again = await server.request("POST", `/tournaments/${id}/player-count`, { token: superAdmin.token, body: body(20) });
    assert.equal(again.status, 200, JSON.stringify(again.body));
    assert.equal((again.body as { tournament: { numPlayers: number } }).tournament.numPlayers, 20);

    const activity = await db.collection(ACTIVITY_COLLECTION).where("tournamentId", "==", id).get();
    const entries = activity.docs.map((doc) => doc.data()).filter((entry) => entry.action === "tournament.playerCount");
    assert.equal(entries.length, 2);
    assert.deepEqual(entries.map((entry) => [entry.details.from, entry.details.to]).sort(), [[16, 20], [20, 16]]);
    const removal = entries.find((entry) => entry.details.to === 16);
    assert.deepEqual(removal?.details.removed, ["#17", "#18", "#19", "#20"]);
    assert.equal(removal?.details.notified, 0);
    assert.deepEqual(removal?.details.notNotified, []);
  });

  it("refuses people without the permission in that tournament", async () => {
    const id = await tournamentOf(20);
    const anonymous = await server.request("POST", `/tournaments/${id}/player-count`, { token: null, body: body(16, [1, 2, 3, 4]) });
    assert.equal(anonymous.status, 401);
    for (const account of [foreignClubAdmin, player]) {
      const reply = await server.request("POST", `/tournaments/${id}/player-count`, { token: account.token, body: body(16, [1, 2, 3, 4]) });
      assert.equal(reply.status, 403, JSON.stringify(reply.body));
    }
    assert.equal((await db.doc(`tournaments/${id}`).get()).get("numPlayers"), 20);
  });

  it("answers 400 to a body that is not a draw, and 409 once a table has data", async () => {
    const id = await tournamentOf(20);
    const api = (payload: unknown) => server.request("POST", `/tournaments/${id}/player-count`, { token: superAdmin.token, body: payload });
    assert.equal((await api({ ...body(16, [1, 2, 3, 4]), players: "x" })).status, 400);
    assert.equal((await api({ ...body(16, [1, 2, 3, 4]), removedSlotIds: ["a"] })).status, 400);
    assert.equal((await api({ ...body(24), waitingEmaIds: ["not-an-ema"] })).status, 400);
    const badTable = body(16, [1, 2, 3, 4]);
    badTable.tables[0] = { ...badTable.tables[0], playerIds: [1, 2, 3] };
    assert.equal((await api(badTable)).status, 400);

    await db.doc(`tournaments/${id}`).update({ tablesWithProgress: 1 });
    const started = await api(body(16, [1, 2, 3, 4]));
    assert.equal(started.status, 409);
    assert.equal((started.body as { details?: { code?: string } }).details?.code ?? (started.body as { code?: string }).code, "TOURNAMENT_STARTED");
  });
  it("during the tournament draws only the rounds left, sends the emails only when asked, and records the round", async () => {
    const id = await tournamentOf(20);
    const api = (payload: unknown) => server.request("POST", `/tournaments/${id}/player-count`, { token: clubAdmin.token, body: payload });
    const stay = Array.from({ length: 20 }, (_, index) => ({ id: index + 1, team: 0 })).filter((player) => player.id > 4);
    const during = (tables: unknown) => ({ numTries: 2, players: stay, tables, removedSlotIds: [1, 2, 3, 4], waitingEmaIds: [], fromRound: 2, keepResults: false });

    // Before the first hand, a change during the tournament is refused: that change draws every round.
    const early = await api(during([]));
    assert.equal(early.status, 409);
    assert.equal((early.body as { details?: { code?: string } }).details?.code, "TOURNAMENT_NOT_STARTED");

    const round1 = await db.collection(`tournaments/${id}/tables`).where("roundId", "==", 1).get();
    for (const table of round1.docs) await table.ref.update({ hasProgress: true });
    const played = round1.docs.map((doc) => ({ roundId: 1, tableId: Number(doc.get("tableId")), playerIds: doc.get("playerIds") as number[] }));
    const tables = searchRoundsLeft(stay, played, [2], false);

    // Nobody of the waiting list comes during the tournament.
    const waiting = await api({ ...during(tables), waitingEmaIds: ["10000001"] });
    assert.equal(waiting.status, 400);

    const reply = await api(during(tables));
    assert.equal(reply.status, 200, JSON.stringify(reply.body));
    const answer = reply.body as { tournament: { numPlayers: number }; emails: { sent: number; noEmail: string[]; failed: string[] } };
    assert.equal(answer.tournament.numPlayers, 16);
    assert.deepEqual(answer.emails, { sent: 0, noEmail: [], failed: [] });
    const slot = await db.doc(`tournaments/${id}/players/1`).get();
    assert.deepEqual(slot.get("withdrawal"), { fromRound: 2, keepsResults: false });

    const activity = await db.collection(ACTIVITY_COLLECTION).where("tournamentId", "==", id).get();
    const entry = activity.docs.map((doc) => doc.data()).find((each) => each.action === "tournament.playerCount");
    assert.equal(entry?.details.fromRound, 2);
    assert.equal(entry?.details.keepResults, false);
    assert.deepEqual([entry?.details.from, entry?.details.to], [20, 16]);
    assert.equal(entry?.details.notified, 0);
  });
});
