import assert from "node:assert/strict";
import { randomUUID } from "node:crypto";
import { before, describe, it } from "node:test";

import { db } from "../firebase";
import { createAccount, giveEmaIdToAccount, requireAuthEmulator } from "../testing/authFixtures";
import { runRegistrationsHour } from "./registrationJobs";
import { adminRegistrations, migrateLegacyFoodRestrictions, ownRegistration } from "./registrationsService";

const tag = randomUUID().replace(/[^0-9]/g, "").padEnd(6, "3").slice(0, 6);

/**
 * Before 2026-12-02 the food restrictions were kept by person in `personPrivate/{id}`. The registrations read them there
 * until the hourly job moves them into the registrations and into the profiles of the accounts.
 */
describe("the old food restrictions of a person", () => {
  before(() => requireAuthEmulator());

  it("show in the old registrations, and move into them and into an empty profile", async () => {
    const current = `food-move-${tag}`;
    const ended = `food-ended-${tag}`;
    await db.doc(`tournaments/${current}`).set({ name: current, eventStartDate: "2099-01-01", eventEndDate: "2099-01-02", registration: { status: "OPEN" }, foodTermsAcceptedAt: new Date(0) });
    await db.doc(`tournaments/${ended}`).set({ name: ended, eventStartDate: "2000-01-01", eventEndDate: "2000-01-02" });
    const [withAccount, keepsProfile, alone, pending, registered] = ["1", "2", "3", "4", "5"].map((n) => `8${tag}${n}`);
    const rows = db.collection(`tournaments/${current}/registrations`);
    for (const emaId of [withAccount, keepsProfile, alone]) {
      await rows.doc(emaId).set({ emaId, name: emaId, status: "CONFIRMED", order: 1, manageToken: `token-${emaId}` });
    }
    await rows.doc(pending).set({ emaId: pending, name: pending, status: "PENDING", pendingUntil: Date.now() + 60_000, pendingFood: "New" });
    await rows.doc(registered).set({ emaId: registered, name: registered, status: "CONFIRMED", order: 2, foodRestrictions: "Own", uid: "gone-account" });
    await db.doc(`tournaments/${ended}/registrations/${alone}`).set({ emaId: alone, status: "CONFIRMED" });
    const consentAt = new Date("2026-11-01T10:00:00Z");
    for (const emaId of [withAccount, keepsProfile, alone, pending, registered]) {
      await db.doc(`personPrivate/${emaId}`).set({ foodRestrictions: `Legacy ${emaId}`, foodConsentAt: consentAt });
    }
    await db.doc(`personPrivate/empty-${tag}`).set({ foodConsentAt: consentAt });
    const account = await createAccount({ role: "PLAYER" });
    await giveEmaIdToAccount(account.uid, withAccount);
    const other = await createAccount({ role: "PLAYER" });
    await giveEmaIdToAccount(other.uid, keepsProfile);
    // The person cleared the food of its profile: the old text does not come back.
    await db.doc(`users/${other.uid}`).set({ foodRestrictions: "" }, { merge: true });

    // Until they move, the organizers and the person see the old ones.
    const before = new Map((await adminRegistrations(current)).registrations.map((row) => [row.emaId, row.foodRestrictions]));
    assert.equal(before.get(withAccount), `Legacy ${withAccount}`);
    assert.equal(before.get(registered), "Own");
    assert.equal((await ownRegistration({ tournamentId: current, uid: null, token: `token-${alone}` })).foodRestrictions, `Legacy ${alone}`);

    const ranAt = new Date("2099-01-01T10:00:00Z");
    await runRegistrationsHour(ranAt);

    for (const emaId of [withAccount, keepsProfile, alone]) {
      const row = await rows.doc(emaId).get();
      assert.equal(row.get("foodRestrictions"), `Legacy ${emaId}`);
      assert.equal(row.get("foodConsentAt").toDate().toISOString(), consentAt.toISOString());
    }
    assert.equal((await rows.doc(pending).get()).get("foodRestrictions"), undefined, "a pending registration waits for its email");
    assert.equal((await rows.doc(registered).get()).get("foodRestrictions"), "Own");
    assert.equal((await db.doc(`tournaments/${ended}/registrations/${alone}`).get()).get("foodRestrictions"), undefined);
    assert.equal((await db.doc(`users/${account.uid}`).get()).get("foodRestrictions"), `Legacy ${withAccount}`);
    assert.equal((await db.doc(`users/${other.uid}`).get()).get("foodRestrictions"), "");
    assert.equal((await db.doc("users/gone-account").get()).exists, false);
    const left = await db.collection("personPrivate").get();
    assert.deepEqual(left.docs.map((doc) => doc.id).filter((id) => id.includes(tag)), []);

    // Once moved, there is nothing to read.
    let asked = false;
    const nothing = await migrateLegacyFoodRestrictions(async () => {
      asked = true;
      return [];
    });
    assert.deepEqual([nothing, asked], [{ people: 0, registrations: 0, profiles: 0 }, false]);
  });

  it("moves them also without a tournament that uses them", async () => {
    await db.doc(`personPrivate/9${tag}1`).set({ foodRestrictions: "Old" });
    const moved = await migrateLegacyFoodRestrictions(async () => []);
    assert.ok(moved.people >= 1);
    assert.equal((await db.doc(`personPrivate/9${tag}1`).get()).exists, false);
  });
});
