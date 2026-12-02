import assert from "node:assert/strict";
import { randomUUID } from "node:crypto";
import { after, before, describe, it } from "node:test";

import { db } from "../firebase";
import { setMailTransportForTests } from "../services/mailService";
import { createAccount, requireAuthEmulator, startServer, type TestAccount, type TestServer } from "../testing/authFixtures";
import { seedOrganization } from "../testing/firestoreFixtures";
import { fullRoundSchedules } from "../testing/schedule";

type Row = { emaId: string; name: string; country: string; position: number; photoUrl?: string | null };

/**
 * A person who asked to stay hidden from the public (`hiddenFromPublic` in the EMA registry, privacy policy) is only a
 * number in the public list of registrations, as in the players of a tournament. In a file of its own: the writes of an
 * address have a limit per minute that the other registration tests use up.
 */
describe("registrations of a person hidden from the public", () => {
  let server: TestServer;
  let admin: TestAccount;
  const tag = randomUUID().replace(/[^0-9]/g, "").padEnd(4, "5").slice(0, 3);
  let counter = 0;

  async function newEma(firstName: string, extra: Record<string, unknown> = {}): Promise<string> {
    counter++;
    const emaId = `6${tag}${String(counter).padStart(4, "0")}`;
    await db.doc(`emaPlayerRegistry/${emaId}`).set({ firstName, lastName: `Privada ${counter}`, country: "ESP", ...extra });
    return emaId;
  }

  before(async () => {
    requireAuthEmulator();
    server = await startServer();
    await seedOrganization({ id: "org-es" });
    admin = await createAccount({ role: "SUPER_ADMIN" });
    setMailTransportForTests(async () => {});
  });
  after(async () => {
    setMailTransportForTests(null);
    await server.close();
  });

  it("shows the person only as its place in the list, and the organizers see it", async () => {
    const created = await server.request("POST", "/tournaments", {
      token: admin.token,
      body: {
        name: "Privacy", shortName: "PRIV", organizerIds: ["org-es"], eventStartDate: "2027-04-10", eventEndDate: "2027-04-11",
        hostCountry: "ES", hostCity: "Madrid", venueName: "Club", venueAddress: "Calle 1", contactEmail: "org@example.test",
        isTeams: false, numRounds: 2, roundSchedules: fullRoundSchedules(2, "2027-04-10"), timeZone: "Europe/Madrid",
        registration: { maxPlayers: null, closesOn: null, slug: `priv-${randomUUID().slice(0, 8)}` },
      },
    });
    assert.equal(created.status, 200, JSON.stringify(created.body));
    const id = (created.body as { id: string }).id;
    const visible = await newEma("Vera");
    const hidden = await newEma("Oculta", { hiddenFromPublic: true, photoUrl: "https://example.test/oculta.png" });
    for (const emaId of [visible, hidden]) {
      const added = await server.request("POST", `/tournaments/${id}/registrations`, {
        token: admin.token, body: { emaId, email: `${emaId}@example.test`, notify: false },
      });
      assert.equal(added.status, 200, JSON.stringify(added.body));
    }

    const rows = ((await server.request("GET", `/public/tournaments/${id}/registrations`)).body as { registrations: Row[] }).registrations;
    const masked = rows.find((row) => row.emaId === hidden)!;
    assert.deepEqual([masked.name, masked.country, masked.photoUrl], ["#2", "", null]);
    assert.match(rows.find((row) => row.emaId === visible)!.name, /Vera/);
    assert.equal(JSON.stringify(rows).includes("Oculta"), false);

    const admins = ((await server.request("GET", `/tournaments/${id}/registrations`, { token: admin.token })).body as { registrations: Row[] }).registrations;
    assert.match(admins.find((row) => row.emaId === hidden)!.name, /Oculta/);
  });
});
