import assert from "node:assert/strict";
import { randomUUID } from "node:crypto";
import { after, afterEach, before, beforeEach, describe, it } from "node:test";
import { FieldValue } from "firebase-admin/firestore";

import { db } from "../firebase";
import { setMailTransportForTests, type OutgoingEmail } from "../services/mailService";
import { runRegistrationsHour } from "../services/registrationJobs";
import { validateRegistrationId } from "../services/registrationsService";
import { createAccount, requireAuthEmulator, startServer, type TestAccount, type TestServer } from "../testing/authFixtures";
import { seedOrganization } from "../testing/firestoreFixtures";
import { fullRoundSchedules } from "../testing/schedule";

type Row = { emaId: string; name: string; status: string; position: number; emaPending?: boolean };
type AdminRow = Row & { problems: string[] };
const linkIn = (email: OutgoingEmail) => email.text.match(/https?:\/\/\S+\/registration\?\S+/)?.[0] ?? "";
const tokenOf = (link: string) => new URL(link).searchParams.get("k") ?? "";

/**
 * A person without an EMA number registers with the number pending (Ernesto, 2026-12-01): the place is kept, the draw
 * waits. The person asks its federation for the number privately and writes it in its registration, or the
 * organization writes it (Ernesto, 2026-12-02: the app asks for no national ID, address, phone or photo). At the close
 * nobody is removed: the organization decides. In a file of its own: the writes of an address have a limit per minute that the
 * other registration tests use up.
 */
describe("registrations without an EMA number", () => {
  let server: TestServer;
  let admin: TestAccount;
  const sent: OutgoingEmail[] = [];
  const tag = randomUUID().replace(/[^0-9]/g, "").padEnd(4, "7").slice(0, 3);
  let counter = 0;

  async function newEma(): Promise<string> {
    counter++;
    const emaId = `7${tag}${String(counter).padStart(4, "0")}`;
    await db.doc(`emaPlayerRegistry/${emaId}`).set({ firstName: "Nueva", lastName: `Jugadora ${counter}`, country: "FRA" });
    return emaId;
  }

  async function createTournament(maxPlayers: number | null = null, name = "No EMA Open"): Promise<string> {
    const response = await server.request("POST", "/tournaments", {
      token: admin.token,
      body: {
        name, shortName: "NOEMA", organizerIds: ["org-es"], eventStartDate: "2027-03-20", eventEndDate: "2027-03-21",
        hostCountry: "ES", hostCity: "Madrid", venueName: "Club", venueAddress: "Calle 1", contactEmail: "org@example.test",
        isTeams: false, numRounds: 2, roundSchedules: fullRoundSchedules(2, "2027-03-20"), timeZone: "Europe/Madrid",
        registration: { maxPlayers, closesOn: null, slug: `noema-${randomUUID().slice(0, 8)}` },
      },
    });
    assert.equal(response.status, 200, JSON.stringify(response.body));
    return (response.body as { id: string }).id;
  }

  const spanish = (extra: Record<string, unknown> = {}) => ({
    register: true, name: "Lucía Pérez", country: "ESP", email: "lucia@example.test", foodRestrictions: "", consent: false, ...extra,
  });
  const french = (extra: Record<string, unknown> = {}) => ({
    register: true, name: "Jean Martin", country: "FRA", email: "jean@example.test", foodRestrictions: "", consent: false, ...extra,
  });

  /** Registers without an EMA number and opens the link of the email. Returns the token of the links. */
  async function registerAndConfirm(id: string, body: Record<string, unknown>): Promise<string> {
    const response = await server.request("POST", `/registrations/${id}/no-ema`, { body });
    assert.equal(response.status, 200, JSON.stringify(response.body));
    assert.equal((response.body as { status: string }).status, "PENDING");
    const token = tokenOf(linkIn(sent.find((email) => email.to === body.email)!));
    sent.length = 0;
    const confirmed = await server.request("POST", `/registrations/${id}/confirm`, { body: { token } });
    assert.equal(confirmed.status, 200, JSON.stringify(confirmed.body));
    return token;
  }

  const adminList = async (id: string) =>
    ((await server.request("GET", `/tournaments/${id}/registrations`, { token: admin.token })).body as { registrations: AdminRow[] }).registrations;
  const publicList = async (id: string) =>
    ((await server.request("GET", `/public/tournaments/${id}/registrations`)).body as { registrations: Row[] }).registrations;

  before(async () => {
    requireAuthEmulator();
    await seedOrganization({ id: "org-es", foodTermsAccepted: true });
    admin = await createAccount({ role: "SUPER_ADMIN" });
    setMailTransportForTests(async (email) => {
      sent.push(email);
    });
  });
  // A new server for each test: each one has its own limits of requests per address.
  beforeEach(async () => {
    sent.length = 0;
    server = await startServer();
  });
  afterEach(async () => {
    await server.close();
  });
  after(() => {
    setMailTransportForTests(null);
  });

  it("keeps the place with the EMA number pending, and the organizer writes the number when it arrives", async () => {
    const id = await createTournament();
    // An old staging app could still send the private details: they are never kept nor sent.
    await registerAndConfirm(id, spanish({ nationalId: "12345678Z", address: "Calle Mayor 1", phone: "+34 600 000 000" }));

    // The person reads that it asks its own federation privately and writes the number in its registration.
    const own = sent.find((email) => email.to === "lucia@example.test")!;
    assert.match(own.subject, /You are registered in No EMA Open/);
    assert.match(own.text, /Write to your federation yourself, privately/);
    // The organization learns it, in the language of the host country, with no private details.
    const organization = sent.find((email) => email.to === "org@example.test")!;
    assert.match(organization.subject, /Inscripción con número EMA pendiente en No EMA Open: Lucía Pérez/);
    assert.match(organization.text, /la persona la pide en privado/);
    for (const value of ["12345678Z", "Calle Mayor 1", "+34 600 000 000"]) assert.ok(!organization.text.includes(value), value);
    assert.equal(organization.replyTo, "lucia@example.test");

    const [row] = await publicList(id);
    assert.match(row.emaId, /^noema-[a-z0-9]+$/);
    assert.deepEqual([row.status, row.emaPending, row.name], ["CONFIRMED", true, "Lucía Pérez"]);
    const [adminRow] = await adminList(id);
    assert.deepEqual(adminRow.problems, ["EMA_PENDING"]);
    assert.equal("emaRequest" in adminRow, false);
    const stored = (await db.collection(`tournaments/${id}/registrations`).get()).docs[0];
    for (const field of ["emaRequest", "nationalId", "address", "phone"]) assert.equal(stored.get(field), undefined, field);

    // The number arrives: the organizer writes it and the person gets it.
    const emaId = await newEma();
    sent.length = 0;
    const changed = await server.request("PUT", `/tournaments/${id}/registrations/${row.emaId}`, { token: admin.token, body: { newEmaId: emaId } });
    assert.equal(changed.status, 200, JSON.stringify(changed.body));
    const moved = changed.body as AdminRow;
    assert.deepEqual([moved.emaId, moved.problems, moved.status], [emaId, [], "CONFIRMED"]);
    const assigned = sent.find((email) => email.to === "lucia@example.test")!;
    assert.equal(assigned.subject, `Your EMA number: ${emaId}`);
    assert.match(linkIn(assigned), /registration\?t=/);
    assert.equal((await publicList(id))[0].emaPending, undefined);
  });

  it("refuses a wrong name, country or food restrictions without consent", async () => {
    const id = await createTournament();
    let attempt = 0;
    const refused = async (body: Record<string, unknown>) => {
      // Another email each time: one email registers a few times an hour at most.
      const response = await server.request("POST", `/registrations/${id}/no-ema`, { body: { ...body, email: `try${++attempt}@example.test` } });
      return [response.status, (response.body as { details?: { code?: string } }).details?.code];
    };
    assert.deepEqual(await refused(spanish({ country: "XX" })), [400, "INVALID_COUNTRY"]);
    assert.deepEqual(await refused(spanish({ name: "A" })), [400, "INVALID_NAME"]);
    assert.deepEqual(await refused(spanish({ foodRestrictions: "Vegan" })), [400, "CONSENT_REQUIRED"]);
    assert.equal(sent.length, 0);
  });

  it("registers the same person once, and a link asked again replaces the first", async () => {
    const id = await createTournament();
    await server.request("POST", `/registrations/${id}/no-ema`, { body: spanish() });
    await server.request("POST", `/registrations/${id}/no-ema`, { body: spanish() });
    const pending = await db.collection(`tournaments/${id}/registrations`).get();
    assert.equal(pending.size, 1);
    const token = tokenOf(linkIn(sent[sent.length - 1]));
    assert.equal((await server.request("POST", `/registrations/${id}/confirm`, { body: { token } })).status, 200);
    const again = await server.request("POST", `/registrations/${id}/no-ema`, { body: spanish() });
    assert.equal(again.status, 409);
  });

  it("tells the person the close date, and takes the number that it writes", async () => {
    const id = await createTournament();
    await db.doc(`tournaments/${id}`).update({ "registration.closesOn": "2027-03-01" });
    const token = await registerAndConfirm(id, french());
    const own = sent.find((email) => email.to === "jean@example.test")!;
    assert.match(own.text, /Only the federation of your country can register you at the EMA/);
    assert.match(own.text, /\(2027-03-01\)/);
    const own1 = await server.request("GET", `/registrations/${id}/me`, { headers: { "x-registration-token": token } });
    assert.equal((own1.body as Row).emaPending, true);

    // The number comes from the federation of the person: it writes it in its registration.
    const emaId = await newEma();
    sent.length = 0;
    const missing = await server.request("PUT", `/registrations/${id}/me/ema`, { headers: { "x-registration-token": token }, body: { emaId: "99999998" } });
    assert.equal(missing.status, 404);
    const set = await server.request("PUT", `/registrations/${id}/me/ema`, { headers: { "x-registration-token": token }, body: { emaId } });
    assert.equal(set.status, 200, JSON.stringify(set.body));
    assert.deepEqual([(set.body as Row).emaId, (set.body as Row).emaPending, (set.body as Row).name], [emaId, undefined, `Nueva Jugadora ${counter}`]);
    const organizationSent = sent.find((email) => email.to === "org@example.test")!;
    assert.match(organizationSent.subject, /Número EMA recibido en No EMA Open: Jean Martin/);
    assert.match(organizationSent.text, new RegExp(`${emaId} es Nueva Jugadora`));
    // Once it has its number, it cannot write another one.
    const again = await server.request("PUT", `/registrations/${id}/me/ema`, { headers: { "x-registration-token": token }, body: { emaId } });
    assert.equal(again.status, 409);
  });

  it("at the close moves nobody: the organization gets who has no EMA number and the waiting list, once", async () => {
    const id = await createTournament(4, "Close Open");
    const adminAdd = async () => {
      const emaId = await newEma();
      assert.equal((await server.request("POST", `/tournaments/${id}/registrations`, {
        token: admin.token, body: { emaId, email: `${emaId}@example.test`, notify: false },
      })).status, 200);
      return emaId;
    };
    const jean = await registerAndConfirm(id, french());
    await registerAndConfirm(id, spanish());
    await adminAdd();
    await adminAdd();
    await registerAndConfirm(id, french({ name: "Marie Durand", email: "marie@example.test" }));
    const waiting = await adminAdd();
    await db.doc(`tournaments/${id}`).update({ "registration.closesOn": "2027-03-01" });
    sent.length = 0;

    const results = await runRegistrationsHour(new Date("2027-03-02T10:00:00Z"));
    const result = results.find((one) => one.tournamentId === id)!;
    assert.deepEqual([result.closed, result.closeReport], [true, true]);
    // Nobody leaves and nobody comes in: the organizer decides.
    const rows = await publicList(id);
    assert.deepEqual(rows.map((row) => [row.name, row.status]).slice(0, 2), [["Jean Martin", "CONFIRMED"], ["Lucía Pérez", "CONFIRMED"]]);
    assert.deepEqual(rows.map((row) => row.status), ["CONFIRMED", "CONFIRMED", "CONFIRMED", "CONFIRMED", "WAITING", "WAITING"]);
    assert.equal(sent.filter((email) => email.to !== "org@example.test").length, 0, "no email to the people");
    const report = sent.filter((email) => email.to === "org@example.test");
    assert.equal(report.length, 1);
    assert.match(report[0].subject, /Inscripciones de Close Open cerradas: decide antes del sorteo/);
    assert.ok(report[0].text.includes("• Jean Martin · jean@example.test\n• Lucía Pérez · lucia@example.test\n"), report[0].text);
    assert.ok(report[0].text.includes("1. Marie Durand\n2. "), report[0].text);
    assert.ok(report[0].text.includes(waiting) && report[0].text.includes("Plazas ocupadas: 4 de 4."), report[0].text);

    sent.length = 0;
    const second = await runRegistrationsHour(new Date("2027-03-02T11:00:00Z"));
    assert.equal(second.find((one) => one.tournamentId === id)?.closeReport, false, "once per close date");
    assert.equal(sent.filter((email) => email.subject.includes("Close Open")).length, 0);

    // A person with a place leaves after the close and before the draw: the first of the waiting list takes it.
    const left = await server.request("DELETE", `/registrations/${id}/me`, { headers: { "x-registration-token": jean } });
    assert.equal(left.status, 200, JSON.stringify(left.body));
    const after = await publicList(id);
    assert.deepEqual(after.map((row) => [row.name, row.status]).find((row) => row[0] === "Marie Durand"), ["Marie Durand", "CONFIRMED"]);
  });

  it("sends nothing at the close when there is nothing to decide", async () => {
    const id = await createTournament(null, "Quiet Open");
    const emaId = await newEma();
    await server.request("POST", `/tournaments/${id}/registrations`, { token: admin.token, body: { emaId, email: "a@example.test", notify: false } });
    await db.doc(`tournaments/${id}`).update({ "registration.closesOn": "2027-03-01" });
    sent.length = 0;
    const results = await runRegistrationsHour(new Date("2027-03-02T10:00:00Z"));
    assert.equal(results.find((one) => one.tournamentId === id)?.closeReport, false);
    assert.equal(sent.filter((email) => email.subject.includes("Quiet Open")).length, 0);
  });

  it("registers a signed-in account without an EMA number at once, with the email of the account", async () => {
    const id = await createTournament();
    const account = await createAccount({ role: "PLAYER" });
    const response = await server.request("POST", `/registrations/${id}/no-ema`, { token: account.token, body: french({ email: "other@example.test" }) });
    assert.equal(response.status, 200, JSON.stringify(response.body));
    assert.deepEqual([(response.body as { status: string }).status, (response.body as { position: number }).position], ["CONFIRMED", 1]);
    assert.ok(sent.some((email) => email.to === account.email && /registered in No EMA Open/.test(email.subject)));
    assert.equal(sent.some((email) => email.to === "other@example.test"), false);
  });

  it("registers a signed-in account once, and never an account that has an EMA number", async () => {
    const id = await createTournament();
    const account = await createAccount({ role: "PLAYER" });
    assert.equal((await server.request("POST", `/registrations/${id}/no-ema`, { token: account.token, body: french() })).status, 200);
    // The same account with another name is the same person.
    const again = await server.request("POST", `/registrations/${id}/no-ema`, { token: account.token, body: french({ name: "Jean Autre" }) });
    assert.equal(again.status, 409);
    assert.equal((again.body as { details: { code: string } }).details.code, "ALREADY_REGISTERED");
    assert.equal((await publicList(id)).length, 1);

    const withEma = await createAccount({ role: "PLAYER" });
    await db.doc(`users/${withEma.uid}`).set({ emaId: await newEma() }, { merge: true });
    const refused = await server.request("POST", `/registrations/${id}/no-ema`, { token: withEma.token, body: french({ name: "Con Número" }) });
    assert.equal(refused.status, 409);
    assert.equal((refused.body as { details: { code: string } }).details.code, "HAS_EMA_NUMBER");
  });

  it("keeps the food restrictions in the registration without an EMA number, and they go with it", async () => {
    const id = await createTournament();
    const token = await registerAndConfirm(id, french({ foodRestrictions: "Sin gluten", consent: true }));
    const [row] = await adminList(id);
    assert.equal((row as unknown as { foodRestrictions: string }).foodRestrictions, "Sin gluten");
    const stored = await db.doc(`tournaments/${id}/registrations/${row.emaId}`).get();
    assert.equal(stored.get("foodRestrictions"), "Sin gluten");
    assert.equal((await db.doc(`personPrivate/${row.emaId}`).get()).exists, false);
    // An old registration kept them outside: they go with it too, and move with a new EMA number.
    await db.doc(`personPrivate/${row.emaId}`).set({ foodRestrictions: "Old" });
    assert.equal((await server.request("DELETE", `/registrations/${id}/me`, { headers: { "x-registration-token": token } })).status, 200);
    assert.equal((await db.doc(`personPrivate/${row.emaId}`).get()).exists, false);
    sent.length = 0;
    const second = await registerAndConfirm(id, french({ foodRestrictions: "", consent: false }));
    const [old] = await adminList(id);
    await db.doc(`tournaments/${id}/registrations/${old.emaId}`).update({ foodRestrictions: FieldValue.delete() });
    await db.doc(`personPrivate/${old.emaId}`).set({ foodRestrictions: "Old vegan" });
    assert.equal(((await adminList(id))[0] as unknown as { foodRestrictions: string }).foodRestrictions, "Old vegan");
    const emaId = await newEma();
    const set = await server.request("PUT", `/registrations/${id}/me/ema`, { headers: { "x-registration-token": second }, body: { emaId } });
    assert.equal(set.status, 200, JSON.stringify(set.body));
    assert.equal((set.body as { foodRestrictions: string }).foodRestrictions, "Old vegan");
    assert.equal((await db.doc(`tournaments/${id}/registrations/${emaId}`).get()).get("foodRestrictions"), "Old vegan");
    assert.equal((await db.doc(`personPrivate/${old.emaId}`).get()).exists, false);
  });

  it("starts a signed-in account without an EMA number with the food of its profile, and keeps what it writes there", async () => {
    const id = await createTournament();
    const account = await createAccount({ role: "PLAYER" });
    const response = await server.request("POST", `/registrations/${id}/no-ema`, {
      token: account.token, body: french({ foodRestrictions: "Lactose free", consent: true }),
    });
    assert.equal(response.status, 200, JSON.stringify(response.body));
    const me = (await server.request("GET", "/auth/me", { token: account.token })).body as { foodRestrictions: string };
    assert.equal(me.foodRestrictions, "Lactose free");
    // A change in the registration goes to the profile too.
    const changed = await server.request("PUT", `/registrations/${id}/me`, {
      token: account.token, headers: { "x-registration-token": (response.body as { manageToken: string }).manageToken },
      body: { foodRestrictions: "", consent: false },
    });
    assert.equal(changed.status, 200, JSON.stringify(changed.body));
    assert.equal(((await server.request("GET", "/auth/me", { token: account.token })).body as { foodRestrictions: string }).foodRestrictions, "");
    // Only for this tournament: the profile keeps what it had, and the account finds the registration by its uid.
    const other = await createTournament();
    const onlyHere = await server.request("POST", `/registrations/${other}/no-ema`, {
      token: account.token, body: french({ foodRestrictions: "Kosher", consent: true, saveToProfile: false }),
    });
    assert.equal(onlyHere.status, 200, JSON.stringify(onlyHere.body));
    const places = (await server.request("GET", "/auth/me/food-restrictions", { token: account.token })).body as {
      foodRestrictions: string; registrations: Array<{ tournamentId: string; foodRestrictions: string }>;
    };
    assert.equal(places.foodRestrictions, "");
    assert.deepEqual(places.registrations.map((it) => [it.tournamentId, it.foodRestrictions]).sort(), [[id, ""], [other, "Kosher"]].sort());
  });

  it("keeps the message of the old apps", async () => {
    const id = await createTournament();
    const old = await server.request("POST", `/registrations/${id}/no-ema`, { body: { name: "Ana Ruiz", country: "ES", email: "ana@example.test", message: "Hola" } });
    assert.equal(old.status, 200);
    assert.match(sent[0].subject, /Inscripción sin número EMA en No EMA Open/);
  });

  it("knows the ids", () => {
    assert.equal(validateRegistrationId("noema-abcdef1234"), "noema-abcdef1234");
    assert.throws(() => validateRegistrationId("noema-x"));
  });
});
