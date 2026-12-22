import assert from "node:assert/strict";
import { randomUUID } from "node:crypto";
import { after, before, beforeEach, describe, it } from "node:test";

import { db } from "../firebase";
import { setMailTransportForTests, type OutgoingEmail } from "../services/mailService";
import { createAccount, giveEmaIdToAccount, requireAuthEmulator, startServer, type TestAccount, type TestServer } from "../testing/authFixtures";
import { seedOrganization } from "../testing/firestoreFixtures";
import { fullRoundSchedules } from "../testing/schedule";

type Refusal = { details?: { code?: string } };
const codeOf = (body: unknown) => (body as Refusal).details?.code;

type Answer = { optionIds?: string[]; text?: string };
type Field = { id: string; title: string; type: string; options: Array<{ id: string; label: string; priceCents: number }>; changeUntil: string | null };
type Settings = { feeCents: number | null; currency: string; extras: Field[] };

let emaCounter = 0;
const tag = randomUUID().slice(0, 4).replace(/[^0-9]/g, "5").padEnd(4, "1");
async function newEma(): Promise<string> {
  emaCounter++;
  const emaId = `7${tag.slice(0, 3)}${String(emaCounter).padStart(4, "0")}`;
  await db.doc(`emaPlayerRegistry/${emaId}`).set({ firstName: "Iris", lastName: `Extra ${emaCounter}`, country: "ES" });
  return emaId;
}

/** The fee and the extra options of the registrations (docs/registrations.md, "Fee and extra options"). */
describe("registration fee and extra options", () => {
  let server: TestServer;
  let admin: TestAccount;
  const sent: OutgoingEmail[] = [];

  const asAdmin = (method: string, path: string, body?: unknown) => server.request(method, path, { token: admin.token, body });

  async function createTournament(): Promise<string> {
    const response = await asAdmin("POST", "/tournaments", {
      name: "Extras Open", shortName: "EXO", organizerIds: ["org-exo"], eventStartDate: "2030-06-01", eventEndDate: "2030-06-02",
      hostCountry: "ES", hostCity: "Madrid", venueName: "Club", venueAddress: "Calle 1", contactEmail: "org@example.test",
      isTeams: false, numRounds: 1, roundSchedules: fullRoundSchedules(1, "2030-06-01"), timeZone: "Europe/Madrid",
      registration: { maxPlayers: null, closesOn: null, slug: `exo-${randomUUID().slice(0, 8)}` },
    });
    assert.equal(response.status, 200, JSON.stringify(response.body));
    return (response.body as { id: string }).id;
  }

  /** Lunch (yes or no, −15 without it), a dinner that adds 35 and its required menu, and a text that closed long ago. */
  const extras = [
    { title: "Lunch", type: "YES_NO", options: [{ id: "yes" }, { id: "no", priceCents: -1500 }], defaultOptionIds: ["yes"] },
    { id: "dinner", title: "Dinner", type: "YES_NO", options: [{ id: "yes", priceCents: 3500 }, { id: "no" }] },
    { id: "menu", title: "Menu", type: "ONE", options: [{ id: "meat", label: "Meat" }, { id: "fish", label: "Fish" }], required: true, dependsOn: "dinner" },
    { id: "arrival", title: "Arrival", type: "TEXT", changeUntil: "2020-01-01" },
  ];

  async function withOptions(): Promise<{ id: string; settings: Settings }> {
    const id = await createTournament();
    const response = await asAdmin("PUT", `/tournaments/${id}/registration-options`, { feeCents: 6000, currency: "eur", extras });
    assert.equal(response.status, 200, JSON.stringify(response.body));
    return { id, settings: (response.body as { settings: Settings }).settings };
  }

  async function signedIn(id: string, answers: Record<string, Answer>): Promise<{ account: TestAccount; emaId: string; status: number; body: unknown }> {
    const account = await createAccount({ role: "PLAYER" });
    const emaId = await newEma();
    await giveEmaIdToAccount(account.uid, emaId);
    const response = await server.request("POST", `/registrations/${id}`, { token: account.token, body: { extras: answers } });
    return { account, emaId, status: response.status, body: response.body };
  }

  before(async () => {
    requireAuthEmulator();
    server = await startServer();
    await seedOrganization({ id: "org-exo" });
    admin = await createAccount({ role: "SUPER_ADMIN" });
    setMailTransportForTests(async (email) => {
      sent.push(email);
    });
  });
  beforeEach(() => {
    sent.length = 0;
  });
  after(async () => {
    setMailTransportForTests(null);
    await server.close();
  });

  it("saves the fee and the options, gives ids to the new ones, and shows them to everybody", async () => {
    const { id, settings } = await withOptions();
    assert.equal(settings.feeCents, 6000);
    assert.equal(settings.currency, "EUR");
    assert.deepEqual(settings.extras.map((field) => field.id).slice(1), ["dinner", "menu", "arrival"]);
    assert.match(settings.extras[0].id, /^[a-z0-9]{1,24}$/);

    const shown = ((await server.request("GET", `/public/tournaments/${id}`)).body as { registration: Settings }).registration;
    assert.equal(shown.feeCents, 6000);
    assert.deepEqual(shown.extras.map((field) => field.title), ["Lunch", "Dinner", "Menu", "Arrival"]);

    // What the fee includes stays when a call leaves it out, and changes when it comes.
    const includes = await asAdmin("PUT", `/tournaments/${id}/registration-options`, { feeCents: 6000, currency: "EUR", extras, includes: ["Lunch", " ", "Trophies"] });
    assert.deepEqual((includes.body as { settings: Settings & { includes: string[] } }).settings.includes, ["Lunch", "Trophies"]);
    const kept = await asAdmin("PUT", `/tournaments/${id}/registration-options`, { feeCents: 6000, currency: "EUR", extras });
    assert.deepEqual((kept.body as { settings: Settings & { includes: string[] } }).settings.includes, ["Lunch", "Trophies"]);
    const shownIncludes = ((await server.request("GET", `/public/tournaments/${id}`)).body as { registration: { includes: string[] } }).registration;
    assert.deepEqual(shownIncludes.includes, ["Lunch", "Trophies"]);
    const badIncludes = await asAdmin("PUT", `/tournaments/${id}/registration-options`, { feeCents: 6000, currency: "EUR", extras, includes: "Lunch" });
    assert.equal(codeOf(badIncludes.body), "INVALID_FEE_INCLUDES");

    const bad = await asAdmin("PUT", `/tournaments/${id}/registration-options`, { feeCents: -1, currency: "EUR", extras: [] });
    assert.equal(codeOf(bad.body), "INVALID_FEE");
    const orphan = await asAdmin("PUT", `/tournaments/${id}/registration-options`, { feeCents: null, currency: "EUR", extras: [{ title: "Menu", type: "TEXT", dependsOn: "nobody" }] });
    assert.equal(codeOf(orphan.body), "INVALID_EXTRAS");
  });

  it("asks the required question of a yes, refuses an option that is gone, and keeps the answers", async () => {
    const { id, settings } = await withOptions();
    const lunch = settings.extras[0].id;

    const missing = await signedIn(id, { [lunch]: { optionIds: ["no"] }, dinner: { optionIds: ["yes"] } });
    assert.equal(codeOf(missing.body), "EXTRAS_REQUIRED");
    const gone = await signedIn(id, { dinner: { optionIds: ["yes"] }, menu: { optionIds: ["tofu"] } });
    assert.equal(codeOf(gone.body), "EXTRAS_CHANGED");

    const person = await signedIn(id, { [lunch]: { optionIds: ["no"] }, dinner: { optionIds: ["yes"] }, menu: { optionIds: ["fish"] } });
    assert.equal(person.status, 200, JSON.stringify(person.body));
    const own = (await server.request("GET", `/registrations/${id}/me`, { token: person.account.token })).body as { extras: Record<string, Answer> };
    assert.deepEqual(own.extras.menu.optionIds, ["fish"]);

    // A "no" to the dinner hides the menu: its answer goes away.
    const changed = await server.request("PUT", `/registrations/${id}/me`, {
      token: person.account.token, body: { extras: { [lunch]: { optionIds: ["no"] }, dinner: { optionIds: ["no"] }, menu: { optionIds: ["fish"] } } },
    });
    assert.equal(changed.status, 200, JSON.stringify(changed.body));
    assert.equal((changed.body as { extras: Record<string, Answer> }).extras.menu, undefined);

    const organizer = (await asAdmin("GET", `/tournaments/${id}/registrations`)).body as { registrations: Array<{ emaId: string; extras: Record<string, Answer> }> };
    assert.deepEqual(organizer.registrations.find((row) => row.emaId === person.emaId)?.extras.dinner.optionIds, ["no"]);
  });

  it("closes an answer after its last day for the person, but not for the organizer", async () => {
    const { id } = await withOptions();
    const person = await signedIn(id, { arrival: { text: "Friday" } });
    assert.equal(person.status, 200, JSON.stringify(person.body));

    const late = await server.request("PUT", `/registrations/${id}/me`, { token: person.account.token, body: { extras: { arrival: { text: "Saturday" } } } });
    assert.equal(codeOf(late.body), "EXTRAS_LOCKED");
    // The same answer again is no change: the other answers still save.
    const same = await server.request("PUT", `/registrations/${id}/me`, { token: person.account.token, body: { extras: { arrival: { text: "Friday" }, dinner: { optionIds: ["no"] } } } });
    assert.equal(same.status, 200, JSON.stringify(same.body));

    const organizer = await asAdmin("PUT", `/tournaments/${id}/registrations/${person.emaId}`, { extras: { arrival: { text: "Saturday" } } });
    assert.equal(organizer.status, 200, JSON.stringify(organizer.body));
    assert.equal((organizer.body as { extras: Record<string, Answer> }).extras.arrival.text, "Saturday");
  });

  it("keeps the answers and the payments open after the draw, but not the places", async () => {
    const { id } = await withOptions();
    const person = await signedIn(id, {});
    assert.equal(person.status, 200, JSON.stringify(person.body));
    await db.doc(`tournaments/${id}`).update({ drawPending: false });

    const own = await server.request("PUT", `/registrations/${id}/me`, { token: person.account.token, body: { extras: { dinner: { optionIds: ["yes"] }, menu: { optionIds: ["meat"] } } } });
    assert.equal(own.status, 200, JSON.stringify(own.body));
    const paid = await asAdmin("PUT", `/tournaments/${id}/registrations/${person.emaId}`, { paid: true, extras: { dinner: { optionIds: ["no"] } } });
    assert.equal(paid.status, 200, JSON.stringify(paid.body));
    const email = await asAdmin("PUT", `/tournaments/${id}/registrations/${person.emaId}`, { email: "new@example.test" });
    assert.equal(codeOf(email.body), "DRAW_MADE");
    const options = await asAdmin("PUT", `/tournaments/${id}/registration-options`, { feeCents: 6500, currency: "EUR", extras });
    assert.equal(options.status, 200, JSON.stringify(options.body));
  });

  it("tells the people with a registration about a new option, only when the organizer asks", async () => {
    const { id, settings } = await withOptions();
    const person = await signedIn(id, {});
    assert.equal(person.status, 200, JSON.stringify(person.body));
    const current = settings.extras;

    sent.length = 0;
    const quiet = await asAdmin("PUT", `/tournaments/${id}/registration-options`, { feeCents: 6000, currency: "EUR", extras: [...current, { title: "T-shirt", type: "YES_NO" }] });
    assert.equal((quiet.body as { notified: number }).notified, 0);
    const withShirt = (quiet.body as { settings: Settings }).settings.extras;

    const told = await asAdmin("PUT", `/tournaments/${id}/registration-options`, {
      feeCents: 6000, currency: "EUR", extras: [...withShirt, { title: "Excursion", type: "YES_NO", options: [{ id: "yes", priceCents: 2000 }, { id: "no" }] }], notify: true,
    });
    assert.equal((told.body as { notified: number }).notified, 1);
    const email = sent.find((item) => item.text.includes("Excursion"));
    assert.ok(email, JSON.stringify(sent.map((item) => item.subject)));
    assert.ok(!email.text.includes("T-shirt"), "only the new options");
  });
});
