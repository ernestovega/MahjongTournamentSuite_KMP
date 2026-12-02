import { FieldValue } from "firebase-admin/firestore";

import { db } from "../firebase";
import { badRequest, conflict, forbidden, HttpError } from "../api/httpError";
import type { Language } from "./i18n";
import { validateEmaId } from "./playersService";
import { normalizeFoodRestrictions, parseTeamName, PENDING_HOURS, TEAM_SIZE } from "./registrationSettings";
import { assertChangesOpen, parseExtraAnswers, type ExtraAnswers } from "./registrationExtras";
import { emaPendingParagraph, emaRequestEmail } from "./registrationEmaEmails";
import {
  leftEmail,
  organizationLanguage,
  organizationLeftEmail,
  registeredEmail,
  teamAddedEmail,
  verifyEmail,
} from "./registrationEmails";
import {
  accountOfEma,
  answersOf,
  assertBeforeDraw,
  assertOpen,
  byOrder,
  emaIdOfUid,
  emailHint,
  eventStartOf,
  isEmaPending,
  listStored,
  loadTournament,
  logChange,
  manageLink,
  missing,
  newToken,
  normalizedEmail,
  type OwnRegistration,
  personLabel,
  placeRegistration,
  promoteFromWaitingList,
  refreshCounters,
  type RegisterResult,
  REGISTRATIONS,
  registryPerson,
  sendSafely,
  type StoredRegistration,
  TEAMS,
  toPublic,
  toStored,
  type TournamentForRegistrations,
  venueToday,
  withPositions,
} from "./registrationsCore";
import { assertFoodConsent, foodFields, profileFoodOf, profileUidOf, saveProfileFood } from "./registrationsFood";
import { legacyFoodOf } from "./registrationsLists";
import { deleteNoEmaData } from "./registrationsNoEma";

/**
 * Whether an account owns the EMA number, so the registration form asks the person to sign in instead of asking for
 * its data again. It tells nothing else of the account: no email and no name. Only to the account itself
 * ([uid] owns the EMA number) it gives the food restrictions of its profile, so the form starts with them.
 */
export async function emaAccount(params: { uid: string | null; emaId: unknown }): Promise<{ hasAccount: boolean; foodRestrictions: string | null }> {
  const person = await registryPerson(params.emaId);
  const account = await accountOfEma(person.emaId);
  const own = account != null && params.uid != null && account.uid === params.uid;
  return { hasAccount: account != null, foodRestrictions: own ? await profileFoodOf(account.uid) : null };
}

/**
 * Registers a person.
 * - A signed-in account with an EMA number registers itself: the place is confirmed at once.
 * - Without an account, the person picks its EMA number and writes an email. It gets a link to confirm.
 * - An EMA number that an account owns registers only from that account, signed in (SIGN_IN_REQUIRED): its data is
 *   there, and nobody registers another person with an own email.
 */
export async function register(params: {
  tournamentId: string;
  uid: string | null;
  emaId: unknown;
  email: unknown;
  foodRestrictions: unknown;
  consent: boolean;
  /** False when the person keeps its food restrictions only for this tournament. Old apps do not send it: true. */
  saveToProfile?: boolean;
  /** The answers to the extra options. Every required one needs an answer. */
  extras?: unknown;
  language: Language;
}): Promise<RegisterResult> {
  const tournament = await loadTournament(params.tournamentId);
  assertOpen(tournament);
  const extras = parseExtraAnswers(tournament.settings.extras, params.extras ?? {}, true);
  const signedInEma = params.uid == null ? null : await emaIdOfUid(params.uid);
  if (params.uid != null && signedInEma == null && (params.emaId == null || params.emaId === "")) {
    throw badRequest("The account has no EMA number", { code: "NO_EMA_ID" });
  }
  const person = await registryPerson(signedInEma ?? params.emaId);
  const existingDoc = await tournament.ref.collection(REGISTRATIONS).doc(person.emaId).get();
  const existing = existingDoc.exists ? toStored(existingDoc) : null;
  if (existing != null && existing.status !== "PENDING") {
    throw conflict("This EMA number is already registered", { code: "ALREADY_REGISTERED" });
  }
  const food = normalizeFoodRestrictions(params.foodRestrictions);
  const account = await accountOfEma(person.emaId);
  const ownAccount = params.uid != null && signedInEma === person.emaId;
  // A person with an account signs in to register: its data is there already, and nobody else registers it.
  if (account != null && !ownAccount) throw conflict("This EMA number has an account. Sign in to register", { code: "SIGN_IN_REQUIRED" });
  const email = ownAccount ? account?.email ?? "" : normalizedEmail(params.email);
  assertFoodConsent(food, params.consent);
  // Allowed, for example a parent who registers a child, but the email tells it: one email has only one account.
  const sharedEmail = email !== "" && (await listStored(tournament)).some((other) => other.emaId !== person.emaId && other.email === email);
  // A pending registration that another email asks for again gets a new link: the link of the first email must never
  // reach a second address, or whoever types any email could manage the registration of another person.
  const sameAddress = existing != null && existing.email === email;
  const token = (sameAddress ? existing?.manageToken : null) || newToken();
  const base = {
    emaId: person.emaId,
    name: person.name,
    country: person.country,
    email,
    paid: existing?.paid ?? false,
    teamId: null,
    language: params.language,
    source: "SELF",
    manageToken: token,
    extras,
    ...(params.uid != null ? { uid: params.uid } : {}),
    ...(existing == null ? { createdAt: FieldValue.serverTimestamp() } : {}),
  };
  if (ownAccount) {
    const placed = await placeRegistration(tournament, person.emaId, { ...base, ...foodFields(food) });
    await saveProfileFood(params.uid, food, params.saveToProfile !== false);
    await refreshCounters(tournament);
    await logChange(tournament, "registered", person);
    await sendSafely(email, registeredEmail(params.language, {
      tournament: tournament.name, person: person.name, link: manageLink(tournament.ref.id, token),
      waitingPosition: placed.status === "WAITING" ? placed.position : null, sharedEmail,
    }));
    return { status: placed.status, position: placed.position, emailHint: emailHint(email), manageToken: token };
  }
  // Without an account the registration waits for the email. The food restrictions wait with it.
  await tournament.ref.collection(REGISTRATIONS).doc(person.emaId).set({
    ...base,
    status: "PENDING",
    order: Date.now(),
    pendingUntil: Date.now() + PENDING_HOURS * 3_600_000,
    pendingFood: food,
    pendingConsent: params.consent,
    updatedAt: FieldValue.serverTimestamp(),
  }, { merge: true });
  const sent = await sendSafely(email, verifyEmail(params.language, {
    tournament: tournament.name, person: person.name, link: manageLink(tournament.ref.id, token), sharedEmail,
  }));
  if (!sent) throw new HttpError(502, "email_failed", "The email could not be sent. Try again.");
  return { status: "PENDING", position: null, emailHint: emailHint(email), manageToken: null };
}

/** The registration of the caller: by the token of the links, or by the EMA number of the signed-in account. */
export async function resolveOwnRegistration(params: {
  tournamentId: string;
  uid: string | null;
  token: string | null;
}): Promise<{ tournament: TournamentForRegistrations; registration: StoredRegistration }> {
  const tournament = await loadTournament(params.tournamentId);
  if (params.token != null && params.token !== "") {
    const found = await tournament.ref.collection(REGISTRATIONS).where("manageToken", "==", params.token).limit(1).get();
    if (!found.empty) return { tournament, registration: toStored(found.docs[0]) };
    throw missing("Registration not found", { code: "REGISTRATION_NOT_FOUND" });
  }
  if (params.uid != null) {
    const emaId = await emaIdOfUid(params.uid);
    if (emaId != null) {
      const doc = await tournament.ref.collection(REGISTRATIONS).doc(emaId).get();
      if (doc.exists) return { tournament, registration: toStored(doc) };
    }
    throw missing("Registration not found", { code: "REGISTRATION_NOT_FOUND" });
  }
  throw forbidden("Sign in or open the link of your email");
}

export async function ownView(tournament: TournamentForRegistrations, registration: StoredRegistration): Promise<OwnRegistration> {
  const all = await listStored(tournament);
  const positioned = withPositions(all).find((item) => item.emaId === registration.emaId);
  const pendingFood = registration.status === "PENDING"
    ? String((await tournament.ref.collection(REGISTRATIONS).doc(registration.emaId).get()).get("pendingFood") ?? "")
    : null;
  return {
    ...toPublic({ ...registration, position: positioned?.position ?? 0 }),
    status: registration.status,
    email: registration.email,
    foodRestrictions: pendingFood ?? registration.foodRestrictions ?? (await legacyFoodOf([registration.emaId])).get(registration.emaId) ?? "",
    manageToken: registration.manageToken,
    sharedEmail: registration.email !== "" && all.some((other) => other.emaId !== registration.emaId && other.email === registration.email),
    extras: answersOf(tournament, registration),
  };
}

export async function ownRegistration(params: { tournamentId: string; uid: string | null; token: string | null }): Promise<OwnRegistration> {
  const { tournament, registration } = await resolveOwnRegistration(params);
  return ownView(tournament, registration);
}

/** The link of the email confirms a pending registration. Opening it again changes nothing. */
export async function confirmRegistration(params: { tournamentId: string; token: string }): Promise<OwnRegistration> {
  const { tournament, registration } = await resolveOwnRegistration({ tournamentId: params.tournamentId, uid: null, token: params.token });
  if (registration.status !== "PENDING") return ownView(tournament, registration);
  if ((registration.pendingUntil ?? 0) < Date.now()) throw missing("The link is too old. Register again.", { code: "LINK_EXPIRED" });
  assertOpen(tournament);
  const doc = await tournament.ref.collection(REGISTRATIONS).doc(registration.emaId).get();
  const food = String(doc.get("pendingFood") ?? "");
  const placed = await placeRegistration(tournament, registration.emaId, {
    ...foodFields(food), order: Date.now(), pendingFood: FieldValue.delete(), pendingConsent: FieldValue.delete(), confirmedAt: FieldValue.serverTimestamp(),
  });
  // An account that came after the registration keeps them too.
  await saveProfileFood(await profileUidOf(registration), food);
  await refreshCounters(tournament);
  await logChange(tournament, "registered", registration);
  await sendSafely(registration.email, registeredEmail(registration.language, {
    tournament: tournament.name, person: registration.name, link: manageLink(tournament.ref.id, registration.manageToken),
    waitingPosition: placed.status === "WAITING" ? placed.position : null, note: emaNoteOf(tournament, registration),
  }));
  if (isEmaPending(registration)) await sendEmaRequest(tournament, registration);
  return ownView(tournament, { ...registration, status: placed.status, foodRestrictions: food });
}

/** The paragraph about the pending EMA number in the emails of the person, or nothing. */
export function emaNoteOf(tournament: TournamentForRegistrations, registration: StoredRegistration): string | undefined {
  if (!isEmaPending(registration)) return undefined;
  return emaPendingParagraph(registration.language, { closesOn: tournament.settings.closesOn });
}

/** The organization learns that a person without an EMA number has a place, and asks its federation for it. */
export async function sendEmaRequest(tournament: TournamentForRegistrations, registration: StoredRegistration): Promise<void> {
  await sendSafely(tournament.contactEmail, emaRequestEmail(organizationLanguage(tournament.hostCountry), {
    tournament: tournament.name,
    person: registration.name,
    country: registration.country,
    email: registration.email,
  }), registration.email);
}

/**
 * The person changes its food restrictions or its answers to the extra options. Each one is optional: an app that
 * does not send [extras] keeps them. A changed answer needs its option still open (registrationExtras.isLocked), also
 * after the draw, until the tournament starts. The food restrictions change always, and go to the profile of the
 * account too unless the person keeps them only for this tournament (Ernesto, 2026-12-02).
 */
export async function updateOwnRegistration(params: {
  tournamentId: string; uid: string | null; token: string | null; foodRestrictions?: unknown; consent: boolean; extras?: unknown;
  /** False when the person changes its food restrictions only for this tournament. Old apps do not send it: true. */
  saveToProfile?: boolean;
}): Promise<OwnRegistration> {
  const { tournament, registration } = await resolveOwnRegistration(params);
  if (registration.status === "PENDING") throw conflict("Confirm the registration first", { code: "PENDING" });
  const food = params.foodRestrictions === undefined ? null : normalizeFoodRestrictions(params.foodRestrictions);
  let extras: ExtraAnswers | null = null;
  if (params.extras !== undefined) {
    const fields = tournament.settings.extras;
    extras = parseExtraAnswers(fields, params.extras, true);
    assertChangesOpen(fields, answersOf(tournament, registration), extras, venueToday(tournament), eventStartOf(tournament));
  }
  if (food != null) assertFoodConsent(food, params.consent);
  if (food == null && extras == null) return ownView(tournament, registration);
  await tournament.ref.collection(REGISTRATIONS).doc(registration.emaId).update({
    ...(food != null ? foodFields(food) : {}),
    ...(extras != null ? { extras } : {}),
    updatedAt: FieldValue.serverTimestamp(),
  });
  if (food != null && params.saveToProfile !== false) await saveProfileFood(await profileUidOf(registration), food);
  return ownView(tournament, {
    ...registration,
    ...(food != null ? { foodRestrictions: food } : {}),
    ...(extras != null ? { extras } : {}),
  });
}

/** Removes the person from its team. A captain hands the team to the next member, and an empty team goes away. */
export async function leaveTeamOf(tournament: TournamentForRegistrations, registration: StoredRegistration): Promise<void> {
  if (registration.teamId == null) return;
  const teamRef = tournament.ref.collection(TEAMS).doc(registration.teamId);
  await db.runTransaction(async (transaction) => {
    const [team, members] = await Promise.all([
      transaction.get(teamRef),
      transaction.get(tournament.ref.collection(REGISTRATIONS).where("teamId", "==", registration.teamId)),
    ]);
    const rest = members.docs.map(toStored).filter((member) => member.emaId !== registration.emaId).sort(byOrder);
    transaction.update(tournament.ref.collection(REGISTRATIONS).doc(registration.emaId), { teamId: null, updatedAt: FieldValue.serverTimestamp() });
    if (!team.exists) return;
    if (rest.length === 0) {
      transaction.delete(teamRef);
    } else if (team.get("captainEmaId") === registration.emaId) {
      transaction.update(teamRef, { captainEmaId: rest[0].emaId, updatedAt: FieldValue.serverTimestamp() });
    }
  });
}

/** The person leaves the tournament. The organization gets an email with the new counts. */
export async function cancelOwnRegistration(params: { tournamentId: string; uid: string | null; token: string | null }): Promise<void> {
  const { tournament, registration } = await resolveOwnRegistration(params);
  assertBeforeDraw(tournament);
  await leaveTeamOf(tournament, registration);
  await tournament.ref.collection(REGISTRATIONS).doc(registration.emaId).delete();
  await deleteNoEmaData(tournament.ref.id, registration.emaId);
  if (registration.status === "PENDING") return;
  await logChange(tournament, "left", registration);
  // The place that is free goes to the first of the waiting list: the organization reads both in one email.
  const promoted = registration.status === "CONFIRMED" ? await promoteFromWaitingList(tournament, { organizationEmail: false }) : [];
  const settings = await refreshCounters(tournament);
  const language = organizationLanguage(tournament.hostCountry);
  await Promise.all([
    sendSafely(registration.email, leftEmail(registration.language, { tournament: tournament.name })),
    sendSafely(tournament.contactEmail, organizationLeftEmail(language, {
      tournament: tournament.name,
      person: personLabel(registration),
      promoted: promoted.map(personLabel),
      confirmed: settings.confirmed,
      waiting: settings.waiting,
    })),
  ]);
}

async function assertTeamNameFree(tournament: TournamentForRegistrations, name: string, exceptId?: string): Promise<void> {
  const teams = await tournament.ref.collection(TEAMS).get();
  if (teams.docs.some((team) => team.id !== exceptId && String(team.get("name") ?? "").toLowerCase() === name.toLowerCase())) {
    throw conflict("Another team has this name", { code: "TEAM_NAME_TAKEN" });
  }
}

export function assertTeams(tournament: TournamentForRegistrations): void {
  if (!tournament.isTeams) throw badRequest("This tournament has no teams", { code: "NO_TEAMS" });
}

/** A registered person makes a team and becomes its captain. */
export async function createOwnTeam(params: { tournamentId: string; uid: string | null; token: string | null; name: unknown }): Promise<OwnRegistration> {
  const { tournament, registration } = await resolveOwnRegistration(params);
  assertTeams(tournament);
  assertBeforeDraw(tournament);
  if (registration.status === "PENDING") throw conflict("Confirm the registration first", { code: "PENDING" });
  if (registration.teamId != null) throw conflict("You are already in a team", { code: "ALREADY_IN_TEAM" });
  const name = parseTeamName(params.name);
  await assertTeamNameFree(tournament, name);
  const teamRef = tournament.ref.collection(TEAMS).doc();
  const batch = db.batch();
  batch.set(teamRef, { name, captainEmaId: registration.emaId, createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp() });
  batch.update(tournament.ref.collection(REGISTRATIONS).doc(registration.emaId), { teamId: teamRef.id, updatedAt: FieldValue.serverTimestamp() });
  await batch.commit();
  return ownView(tournament, { ...registration, teamId: teamRef.id });
}

export async function renameOwnTeam(params: { tournamentId: string; uid: string | null; token: string | null; name: unknown }): Promise<OwnRegistration> {
  const { tournament, registration } = await resolveOwnRegistration(params);
  const team = await captainTeam(tournament, registration);
  const name = parseTeamName(params.name);
  await assertTeamNameFree(tournament, name, team.id);
  await team.ref.update({ name, updatedAt: FieldValue.serverTimestamp() });
  return ownView(tournament, registration);
}

async function captainTeam(tournament: TournamentForRegistrations, registration: StoredRegistration): Promise<FirebaseFirestore.DocumentSnapshot> {
  assertTeams(tournament);
  assertBeforeDraw(tournament);
  if (registration.teamId == null) throw conflict("You are not in a team", { code: "NO_TEAM" });
  const team = await tournament.ref.collection(TEAMS).doc(registration.teamId).get();
  if (!team.exists || team.get("captainEmaId") !== registration.emaId) throw forbidden("Only the captain changes the team");
  return team;
}

/** Puts a registered person without a team into a team. Returns false when the team is full. */
export async function joinTeam(tournament: TournamentForRegistrations, teamId: string, emaId: string): Promise<StoredRegistration> {
  return db.runTransaction(async (transaction) => {
    const [member, members] = await Promise.all([
      transaction.get(tournament.ref.collection(REGISTRATIONS).doc(emaId)),
      transaction.get(tournament.ref.collection(REGISTRATIONS).where("teamId", "==", teamId)),
    ]);
    if (!member.exists) throw missing("Registration not found", { code: "REGISTRATION_NOT_FOUND" });
    const stored = toStored(member);
    if (stored.status === "PENDING") throw conflict("That person has not confirmed the registration", { code: "PENDING" });
    if (stored.teamId === teamId) return stored;
    if (stored.teamId != null) throw conflict("That person is already in a team", { code: "ALREADY_IN_TEAM" });
    if (members.size >= TEAM_SIZE) throw conflict(`A team has ${TEAM_SIZE} players`, { code: "TEAM_FULL" });
    transaction.update(member.ref, { teamId, updatedAt: FieldValue.serverTimestamp() });
    return { ...stored, teamId };
  });
}

/** The captain adds a registered person without a team. That person gets an email and can leave the team. */
export async function addOwnTeamMember(params: { tournamentId: string; uid: string | null; token: string | null; emaId: unknown }): Promise<OwnRegistration> {
  const { tournament, registration } = await resolveOwnRegistration(params);
  const team = await captainTeam(tournament, registration);
  const emaId = validateEmaId(params.emaId);
  const member = await joinTeam(tournament, team.id, emaId);
  await sendSafely(member.email, teamAddedEmail(member.language, {
    tournament: tournament.name,
    team: String(team.get("name") ?? ""),
    captain: registration.name,
    link: manageLink(tournament.ref.id, member.manageToken),
  }));
  return ownView(tournament, registration);
}

export async function removeOwnTeamMember(params: { tournamentId: string; uid: string | null; token: string | null; emaId: unknown }): Promise<OwnRegistration> {
  const { tournament, registration } = await resolveOwnRegistration(params);
  const team = await captainTeam(tournament, registration);
  const emaId = validateEmaId(params.emaId);
  if (emaId === registration.emaId) throw badRequest("Leave the team instead", { code: "USE_LEAVE" });
  const doc = await tournament.ref.collection(REGISTRATIONS).doc(emaId).get();
  if (!doc.exists || doc.get("teamId") !== team.id) throw missing("That person is not in your team", { code: "NOT_IN_TEAM" });
  await leaveTeamOf(tournament, toStored(doc));
  return ownView(tournament, registration);
}

export async function leaveOwnTeam(params: { tournamentId: string; uid: string | null; token: string | null }): Promise<OwnRegistration> {
  const { tournament, registration } = await resolveOwnRegistration(params);
  assertTeams(tournament);
  assertBeforeDraw(tournament);
  await leaveTeamOf(tournament, registration);
  return ownView(tournament, { ...registration, teamId: null });
}
