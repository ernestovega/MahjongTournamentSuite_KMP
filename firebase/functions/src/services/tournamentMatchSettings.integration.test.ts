import assert from "node:assert/strict";
import { before, describe, it } from "node:test";

import { HttpError } from "../api/httpError";
import { db } from "../firebase";
import { requireEmulator } from "../testing/firestoreFixtures";
import { fullRoundSchedules } from "../testing/schedule";
import { createTournament, updateTournamentSettings } from "./tournamentsService";

function createRequest(extra: Record<string, unknown> = {}) {
  return {
    name: "Match settings open",
    shortName: "MS",
    eventStartDate: "2026-10-01",
    eventEndDate: "2026-10-02",
    hostCountry: "ES",
    hostCity: "Madrid",
    isTeams: false,
    numPlayers: 4,
    numRounds: 1,
    numTries: 0,
    players: [1, 2, 3, 4].map((id) => ({ id, team: 0, name: `Player ${id}`, country: "ES" })),
    tables: [{ roundId: 1, tableId: 1, playerIds: [1, 2, 3, 4] }],
    roundSchedules: fullRoundSchedules(1),
    createdByUid: "creator",
    ...extra,
  };
}

function updateRequest(tournamentId: string, extra: Record<string, unknown> = {}) {
  return {
    tournamentId,
    name: "Match settings open",
    shortName: "MS",
    eventStartDate: "2026-10-01",
    eventEndDate: "2026-10-02",
    hostCountry: "ES",
    hostCity: "Madrid",
    ...extra,
  };
}

async function badRequest(promise: Promise<unknown>): Promise<void> {
  await assert.rejects(promise, (error: unknown) => error instanceof HttpError && error.status === 400);
}

describe("tournament match settings", () => {
  before(requireEmulator);

  it("shows the table differences until an edit hides them, and keeps the choice on later edits", async () => {
    const tournament = await createTournament(createRequest());
    assert.equal(tournament.showTableDiffs, true);

    const hidden = await updateTournamentSettings(updateRequest(tournament.id, { showTableDiffs: false }));
    assert.equal(hidden.showTableDiffs, false);

    const kept = await updateTournamentSettings(updateRequest(tournament.id));
    assert.equal(kept.showTableDiffs, false);

    const shown = await updateTournamentSettings(updateRequest(tournament.id, { showTableDiffs: true }));
    assert.equal(shown.showTableDiffs, true);
  });

  it("keeps the prizes unsaid until an edit sets them, keeps them on later edits and takes none", async () => {
    const tournament = await createTournament(createRequest());
    assert.equal(tournament.prizes, null);

    const set = await updateTournamentSettings(updateRequest(tournament.id, {
      prizes: [{ category: "CHICKEN_HANDS", places: 1 }, { category: "RANKING", places: 3 }],
    }));
    assert.deepEqual(set.prizes, [{ category: "RANKING", places: 3 }, { category: "CHICKEN_HANDS", places: 1 }]);

    const kept = await updateTournamentSettings(updateRequest(tournament.id));
    assert.deepEqual(kept.prizes, set.prizes);

    const none = await updateTournamentSettings(updateRequest(tournament.id, { prizes: [] }));
    assert.deepEqual(none.prizes, []);

    await badRequest(updateTournamentSettings(updateRequest(tournament.id, { prizes: [{ category: "RANKING", places: 0 }] })));
  });

  it("creates a tournament with its prizes", async () => {
    const tournament = await createTournament(createRequest({ prizes: [{ category: "RANKING", places: 1 }] }));
    assert.deepEqual(tournament.prizes, [{ category: "RANKING", places: 1 }]);
    await badRequest(createTournament(createRequest({ prizes: [{ category: "TEAM_LADIES", places: 1 }] })));
  });

  it("uses the defaults when the request has no match settings", async () => {
    const tournament = await createTournament(createRequest());

    assert.equal(tournament.matchDurationMinutes, 120);
    assert.equal(tournament.matchEndMode, "STOP");
    assert.equal(tournament.matchExtraMinutes, 15);
    assert.equal(tournament.timeZone, null);
  });

  it("stores and returns the match settings of a new tournament", async () => {
    const tournament = await createTournament(createRequest({
      matchDurationMinutes: 115,
      matchEndMode: "FINISH_HAND",
      matchExtraMinutes: 10,
      timeZone: " Europe/Madrid ",
    }));

    const stored = (await db.doc(`tournaments/${tournament.id}`).get()).data() ?? {};
    assert.equal(stored.matchDurationMinutes, 115);
    assert.equal(stored.matchEndMode, "FINISH_HAND");
    assert.equal(stored.matchExtraMinutes, 10);
    assert.equal(stored.timeZone, "Europe/Madrid");
    assert.equal(tournament.matchExtraMinutes, 10);
  });

  it("refuses invalid match settings when it creates a tournament", async () => {
    await badRequest(createTournament(createRequest({ matchDurationMinutes: 0 })));
    await badRequest(createTournament(createRequest({ matchEndMode: "LATER" })));
    await badRequest(createTournament(createRequest({ matchExtraMinutes: 500 })));
    await badRequest(createTournament(createRequest({ timeZone: "Mars/Base" })));
  });

  it("changes the match settings and keeps them when a later update has none", async () => {
    const created = await createTournament(createRequest());

    const changed = await updateTournamentSettings(updateRequest(created.id, {
      matchDurationMinutes: 100,
      matchEndMode: "FINISH_HAND",
      matchExtraMinutes: 12,
      timeZone: "Europe/Lisbon",
    }));
    assert.equal(changed.matchDurationMinutes, 100);
    assert.equal(changed.matchEndMode, "FINISH_HAND");
    assert.equal(changed.matchExtraMinutes, 12);
    assert.equal(changed.timeZone, "Europe/Lisbon");

    const kept = await updateTournamentSettings(updateRequest(created.id, { name: "Renamed" }));
    assert.equal(kept.name, "Renamed");
    assert.equal(kept.matchDurationMinutes, 100);
    assert.equal(kept.matchEndMode, "FINISH_HAND");
    assert.equal(kept.matchExtraMinutes, 12);
    assert.equal(kept.timeZone, "Europe/Lisbon");
  });

  it("clears the time zone with an empty value and refuses invalid values on update", async () => {
    const created = await createTournament(createRequest({ timeZone: "Europe/Madrid" }));

    const cleared = await updateTournamentSettings(updateRequest(created.id, { timeZone: "" }));
    assert.equal(cleared.timeZone, null);

    await badRequest(updateTournamentSettings(updateRequest(created.id, { matchDurationMinutes: 601 })));
    await badRequest(updateTournamentSettings(updateRequest(created.id, { timeZone: "Nowhere/Land" })));
  });

  it("refuses an update that leaves a round without a date or a start time", async () => {
    const created = await createTournament(createRequest());

    await badRequest(updateTournamentSettings(updateRequest(created.id, {
      roundSchedules: [{ roundId: 1, date: "2026-10-01", startTime: null }],
    })));
    await badRequest(updateTournamentSettings(updateRequest(created.id, { roundSchedules: [] })));
    // New dates that leave the stored round outside the tournament also leave the round without a date.
    await badRequest(updateTournamentSettings(updateRequest(created.id, {
      eventStartDate: "2026-11-01", eventEndDate: "2026-11-02",
    })));

    const stored = (await db.doc(`tournaments/${created.id}`).get()).data() ?? {};
    assert.deepEqual(stored.roundSchedules, [{ roundId: 1, date: "2026-10-01", startTime: "08:00" }]);
  });

  it("makes an old tournament without round times complete them on its next edit", async () => {
    const created = await createTournament(createRequest());
    await db.doc(`tournaments/${created.id}`).update({ roundSchedules: [] });

    await badRequest(updateTournamentSettings(updateRequest(created.id, { name: "Renamed" })));

    const completed = await updateTournamentSettings(updateRequest(created.id, {
      name: "Renamed",
      roundSchedules: [{ roundId: 1, date: "2026-10-02", startTime: "16:30" }],
    }));
    assert.equal(completed.name, "Renamed");
    assert.deepEqual(completed.roundSchedules, [{ roundId: 1, date: "2026-10-02", startTime: "16:30" }]);
  });

  it("reads an old tournament document without the new fields", async () => {
    const created = await createTournament(createRequest());
    await db.doc(`tournaments/${created.id}`).update({
      matchDurationMinutes: null, matchEndMode: null, matchExtraMinutes: null, timeZone: null,
    });

    const updated = await updateTournamentSettings(updateRequest(created.id));

    assert.equal(updated.matchDurationMinutes, 120);
    assert.equal(updated.matchEndMode, "STOP");
    assert.equal(updated.matchExtraMinutes, 15);
    assert.equal(updated.timeZone, null);
  });
});
