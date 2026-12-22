import assert from "node:assert/strict";
import { randomUUID } from "node:crypto";
import { after, before, describe, it } from "node:test";

import { db, storage } from "../firebase";
import { createAccount, requireAuthEmulator, startServer, type TestAccount, type TestServer } from "../testing/authFixtures";
import { seedOrganization } from "../testing/firestoreFixtures";
import { fullRoundSchedules } from "../testing/schedule";

const PNG = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==";
const JPEG = Buffer.from([0xff, 0xd8, 0xff, 0xe0, 0, 16, 74, 70, 73, 70, 0]).toString("base64");
const GIF = Buffer.from("GIF89a\u0001\u0000\u0001\u0000\u0000\u0000\u0000;", "latin1").toString("base64");

const filesIn = async (prefix: string) => (await storage.getFiles({ prefix }))[0].map((file) => file.name);

/** The files that the backend keeps in Storage: the own photo of an account, the photo of an EMA player and the logo of an organization. */
describe("stored files", () => {
  let server: TestServer;
  let admin: TestAccount;
  let player: TestAccount;

  before(async () => {
    requireAuthEmulator();
    server = await startServer();
    admin = await createAccount({ role: "SUPER_ADMIN" });
    player = await createAccount({ role: "PLAYER" });
  });
  after(async () => {
    await server.close();
  });

  it("saves, replaces and removes the own photo of an account", async () => {
    const put = await server.request("PUT", "/auth/me/photo", { token: player.token, body: { contentType: "image/png", dataBase64: PNG } });
    assert.equal(put.status, 200, JSON.stringify(put.body));
    assert.equal((put.body as { hasOwnPhoto: boolean }).hasOwnPhoto, true);
    assert.deepEqual(await filesIn(`userPhotos/${player.uid}.`), [`userPhotos/${player.uid}.png`]);

    // A photo of another type replaces the old file.
    const replaced = await server.request("PUT", "/auth/me/photo", { token: player.token, body: { contentType: "image/gif", dataBase64: GIF } });
    assert.equal(replaced.status, 200, JSON.stringify(replaced.body));
    assert.deepEqual(await filesIn(`userPhotos/${player.uid}.`), [`userPhotos/${player.uid}.gif`]);

    const removed = await server.request("DELETE", "/auth/me/photo", { token: player.token });
    assert.equal(removed.status, 200, JSON.stringify(removed.body));
    assert.equal((removed.body as { hasOwnPhoto: boolean }).hasOwnPhoto, false);
    assert.deepEqual(await filesIn(`userPhotos/${player.uid}.`), []);
  });

  it("lets a super admin set and remove the photo of another account", async () => {
    const path = `/admin/users/${player.uid}/photo`;
    const put = await server.request("PUT", path, { token: admin.token, body: { contentType: "image/jpeg", dataBase64: JPEG } });
    assert.equal(put.status, 200, JSON.stringify(put.body));
    assert.equal((put.body as { hasOwnPhoto: boolean }).hasOwnPhoto, true);
    assert.equal((await server.request("DELETE", path, { token: admin.token })).status, 200);
    assert.equal((await db.doc(`users/${player.uid}`).get()).get("photoUrl"), undefined);
  });

  it("saves the photo of an EMA player", async () => {
    const emaId = "07680001";
    await db.doc(`emaPlayerRegistry/${emaId}`).set({ firstName: "Photo", lastName: "Player", country: "ES" });
    const put = await server.request("PUT", `/ema-player-registry/${emaId}/photo`, { token: admin.token, body: { contentType: "image/png", dataBase64: PNG } });
    assert.equal(put.status, 200, JSON.stringify(put.body));
    assert.match(String((await db.doc(`emaPlayerRegistry/${emaId}`).get()).get("photoUrl")), /firebasestorage/);
  });

  it("keeps the logo of an organization through its changes and its removal", async () => {
    const body = { name: `Logo club ${randomUUID().slice(0, 6)}`, type: "CLUB", country: "ES" };
    const created = await server.request("POST", "/admin/organizations", {
      token: admin.token, body: { ...body, logoContentType: "image/png", logoDataBase64: PNG },
    });
    assert.equal(created.status, 201, JSON.stringify(created.body));
    const id = (created.body as { id: string }).id;
    const firstLogo = String((await db.doc(`organizations/${id}`).get()).get("logoPath"));
    assert.deepEqual(await filesIn(firstLogo), [firstLogo]);

    // A new logo takes the place of the old file.
    const changed = await server.request("PUT", `/admin/organizations/${id}`, {
      token: admin.token, body: { ...body, logoContentType: "image/jpeg", logoDataBase64: JPEG },
    });
    assert.equal(changed.status, 200, JSON.stringify(changed.body));
    const secondLogo = String((await db.doc(`organizations/${id}`).get()).get("logoPath"));
    assert.notEqual(secondLogo, firstLogo);
    assert.deepEqual(await filesIn(firstLogo), []);

    const removed = await server.request("PUT", `/admin/organizations/${id}`, { token: admin.token, body: { ...body, removeLogo: true } });
    assert.equal(removed.status, 200, JSON.stringify(removed.body));
    assert.equal((removed.body as { logoUrl: string | null }).logoUrl, null);
    assert.deepEqual(await filesIn(secondLogo), []);

    const again = await server.request("PUT", `/admin/organizations/${id}`, {
      token: admin.token, body: { ...body, logoContentType: "image/png", logoDataBase64: PNG },
    });
    assert.equal(again.status, 200, JSON.stringify(again.body));
    const lastLogo = String((await db.doc(`organizations/${id}`).get()).get("logoPath"));
    const deleted = await server.request("DELETE", `/admin/organizations/${id}`, { token: admin.token });
    assert.equal(deleted.status, 200, JSON.stringify(deleted.body));
    assert.deepEqual(await filesIn(lastLogo), []);
  });

  it("keeps the poster of a tournament through its changes, its removal and the removal of the tournament", async () => {
    await seedOrganization({ id: "org-poster" });
    const created = await server.request("POST", "/tournaments", {
      token: admin.token,
      body: {
        name: "Poster Open", shortName: "PST", organizerIds: ["org-poster"], eventStartDate: "2030-06-01", eventEndDate: "2030-06-02",
        hostCountry: "ES", hostCity: "Madrid", isTeams: false, numRounds: 1, roundSchedules: fullRoundSchedules(1, "2030-06-01"),
        timeZone: "Europe/Madrid", registration: { maxPlayers: null, closesOn: null, slug: `pst-${randomUUID().slice(0, 8)}` },
      },
    });
    assert.equal(created.status, 200, JSON.stringify(created.body));
    const id = (created.body as { id: string; posterUrl: string | null }).id;
    assert.equal((created.body as { posterUrl: string | null }).posterUrl, null);

    const gif = await server.request("PUT", `/tournaments/${id}/poster`, { token: admin.token, body: { contentType: "image/gif", dataBase64: GIF } });
    assert.equal(gif.status, 400);
    const fake = await server.request("PUT", `/tournaments/${id}/poster`, { token: admin.token, body: { contentType: "image/png", dataBase64: JPEG } });
    assert.equal(fake.status, 400);
    const empty = await server.request("PUT", `/tournaments/${id}/poster`, { token: admin.token, body: { contentType: "image/png" } });
    assert.equal(empty.status, 400);
    const huge = Buffer.alloc(4 * 1024 * 1024 + 1, 1);
    Buffer.from(PNG, "base64").copy(huge);
    const tooLarge = await server.request("PUT", `/tournaments/${id}/poster`, { token: admin.token, body: { contentType: "image/png", dataBase64: huge.toString("base64") } });
    assert.equal(tooLarge.status, 400);
    const missing = await server.request("PUT", "/tournaments/nobody/poster", { token: admin.token, body: { contentType: "image/png", dataBase64: PNG } });
    assert.notEqual(missing.status, 200);

    const put = await server.request("PUT", `/tournaments/${id}/poster`, { token: admin.token, body: { contentType: "image/png", dataBase64: PNG } });
    assert.equal(put.status, 200, JSON.stringify(put.body));
    assert.match((put.body as { posterUrl: string }).posterUrl, /firebasestorage/);
    const firstPoster = String((await db.doc(`tournaments/${id}`).get()).get("posterPath"));
    assert.deepEqual(await filesIn(firstPoster), [firstPoster]);
    const shown = await server.request("GET", `/public/tournaments/${id}`);
    assert.equal((shown.body as { posterUrl: string }).posterUrl, (put.body as { posterUrl: string }).posterUrl);

    // A new poster takes the place of the old file.
    const changed = await server.request("PUT", `/tournaments/${id}/poster`, { token: admin.token, body: { contentType: "image/jpeg", dataBase64: JPEG } });
    assert.equal(changed.status, 200, JSON.stringify(changed.body));
    const secondPoster = String((await db.doc(`tournaments/${id}`).get()).get("posterPath"));
    assert.notEqual(secondPoster, firstPoster);
    assert.deepEqual(await filesIn(firstPoster), []);

    const removed = await server.request("DELETE", `/tournaments/${id}/poster`, { token: admin.token });
    assert.equal(removed.status, 200, JSON.stringify(removed.body));
    assert.deepEqual(await filesIn(secondPoster), []);
    assert.equal(((await server.request("GET", `/public/tournaments/${id}`)).body as { posterUrl: string | null }).posterUrl, null);
    // Removing it again changes nothing.
    assert.equal((await server.request("DELETE", `/tournaments/${id}/poster`, { token: admin.token })).status, 200);
    assert.notEqual((await server.request("DELETE", "/tournaments/nobody/poster", { token: admin.token })).status, 200);

    await server.request("PUT", `/tournaments/${id}/poster`, { token: admin.token, body: { contentType: "image/png", dataBase64: PNG } });
    const lastPoster = String((await db.doc(`tournaments/${id}`).get()).get("posterPath"));
    const deleted = await server.request("DELETE", `/tournaments/${id}`, { token: admin.token });
    assert.equal(deleted.status, 200, JSON.stringify(deleted.body));
    assert.deepEqual(await filesIn(lastPoster), []);
  });
});
