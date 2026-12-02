import { randomBytes } from "node:crypto";
import { FieldValue } from "firebase-admin/firestore";

import { auth, db, storage } from "../firebase";
import { badRequest, conflict, HttpError } from "../api/httpError";
import type { Language } from "./i18n";
import { threeLetterCountryCodeToIso2, WORLD_COUNTRY_CODES } from "./countryCodes";
import { normalizeFoodRestrictions, PENDING_HOURS } from "./registrationSettings";
import { parseExtraAnswers } from "./registrationExtras";
import { organizationCloseReportEmail, organizationEmaSentEmail } from "./registrationEmaEmails";
import { noEmaNumberEmail, organizationLanguage, registeredEmail, verifyEmail } from "./registrationEmails";
import { changeEmaNumber } from "./registrationsAdmin";
import {
  assertBeforeDraw,
  assertOpen,
  byOrder,
  EMA_PENDING,
  emaIdOfUid,
  emailHint,
  isEmaPending,
  loadTournament,
  logChange,
  manageLink,
  newToken,
  normalizedEmail,
  type OwnRegistration,
  PERSON_PRIVATE,
  personLabel,
  placeRegistration,
  refreshCounters,
  type RegisterResult,
  REGISTRATIONS,
  sendSafely,
  type StoredRegistration,
  toStored,
  type TournamentForRegistrations,
} from "./registrationsCore";
import { assertFoodConsent, foodFields, saveProfileFood } from "./registrationsFood";
import { emaNoteOf, ownView, resolveOwnRegistration, sendEmaRequest } from "./registrationsOwn";

/** Someone without an EMA number asks the organization to register it. The organization gets an email. */
export async function requestWithoutEmaNumber(params: {
  tournamentId: string; name: unknown; country: unknown; email: unknown; message: unknown;
}): Promise<void> {
  const tournament = await loadTournament(params.tournamentId);
  assertOpen(tournament);
  const name = String(params.name ?? "").trim().replace(/\s+/g, " ").slice(0, 100);
  if (name.length < 2) throw badRequest("Write your name", { code: "INVALID_NAME" });
  const email = normalizedEmail(params.email);
  const country = String(params.country ?? "").trim().toUpperCase().slice(0, 2);
  const message = String(params.message ?? "").trim().slice(0, 2000);
  if (tournament.contactEmail === "") throw conflict("The tournament has no contact email", { code: "NO_CONTACT" });
  const sent = await sendSafely(tournament.contactEmail, noEmaNumberEmail(organizationLanguage(tournament.hostCountry), {
    tournament: tournament.name, person: `${name}${country ? ` (${country})` : ""} <${email}>`, message,
  }), email);
  if (!sent) throw new HttpError(502, "email_failed", "The email could not be sent. Try again.");
}

/**
 * A person without an EMA number registers (Ernesto, 2026-12-01). The place is kept with the EMA number pending, so the
 * draw waits for it (EMA_PENDING). Only the federation of the country of the person registers it at the EMA. The app
 * asks for no national ID, address, phone or photo (Ernesto, 2026-12-02): the person writes to its federation
 * privately, gives it those details, and writes the number in its registration (setOwnEmaNumber). The organization
 * can write it too. At the close nobody is removed: the organization gets who still has no number (reportAtClose) and
 * decides before the draw (Ernesto, 2026-12-02).
 * As any registration without an account, it waits for the link of the email. A signed-in account confirms at once
 * with the email of the account.
 */
export async function registerWithoutEma(params: {
  tournamentId: string;
  uid: string | null;
  name: unknown;
  country: unknown;
  email: unknown;
  foodRestrictions: unknown;
  consent: boolean;
  /** False when the person keeps its food restrictions only for this tournament. Old apps do not send it: true. */
  saveToProfile?: boolean;
  extras?: unknown;
  language: Language;
}): Promise<RegisterResult> {
  const tournament = await loadTournament(params.tournamentId);
  assertOpen(tournament);
  const extras = parseExtraAnswers(tournament.settings.extras, params.extras ?? {}, true);
  const name = String(params.name ?? "").trim().replace(/\s+/g, " ").slice(0, 100);
  if (name.length < 2) throw badRequest("Write your name", { code: "INVALID_NAME" });
  const country = String(params.country ?? "").trim().toUpperCase();
  if (!/^[A-Z]{3}$/.test(country) || threeLetterCountryCodeToIso2[country] == null || !WORLD_COUNTRY_CODES.has(threeLetterCountryCodeToIso2[country])) {
    throw badRequest("Choose your country", { code: "INVALID_COUNTRY" });
  }
  const food = normalizeFoodRestrictions(params.foodRestrictions);
  assertFoodConsent(food, params.consent);
  const accountEmail = params.uid == null ? null : (await auth.getUser(params.uid).catch(() => null))?.email?.toLowerCase() ?? null;
  const email = accountEmail ?? normalizedEmail(params.email);
  // An account with an EMA number registers with it: a second registration without one would give it two places.
  if (params.uid != null && (await emaIdOfUid(params.uid)) != null) {
    throw conflict("The account has an EMA number", { code: "HAS_EMA_NUMBER" });
  }
  // One person, one registration: the same email and name without an EMA number count as the same person, and so does
  // the same account.
  const all = (await tournament.ref.collection(REGISTRATIONS).get()).docs.map(toStored);
  const accountRegistration = params.uid == null ? null : (await tournament.ref.collection(REGISTRATIONS).where("uid", "==", params.uid).limit(1).get()).docs[0];
  const same = (accountRegistration == null ? null : all.find((other) => other.emaId === accountRegistration.id))
    ?? all.find((other) => isEmaPending(other) && other.email === email && other.name.toLowerCase() === name.toLowerCase());
  if (same != null && same.status !== "PENDING") throw conflict("You are already registered", { code: "ALREADY_REGISTERED" });
  const id = same?.emaId ?? `noema-${randomBytes(9).toString("hex").slice(0, 16)}`;
  const sharedEmail = all.some((other) => other.emaId !== id && other.email === email);
  const token = newToken();
  const base = {
    emaId: id,
    name,
    country,
    email,
    paid: false,
    teamId: null,
    language: params.language,
    source: "SELF",
    manageToken: token,
    extras,
    problems: [EMA_PENDING],
    ...(params.uid != null ? { uid: params.uid } : {}),
    ...(same == null ? { createdAt: FieldValue.serverTimestamp() } : {}),
  };
  const registration: StoredRegistration = {
    emaId: id, name, country, email, status: "PENDING", order: 0, paid: false, teamId: null, language: params.language,
    source: "SELF", manageToken: token, pendingUntil: null, problems: [EMA_PENDING], fileEmaId: null, extras,
    foodRestrictions: food, uid: params.uid,
  };
  if (accountEmail != null) {
    const placed = await placeRegistration(tournament, id, { ...base, ...foodFields(food) });
    await saveProfileFood(params.uid, food, params.saveToProfile !== false);
    await refreshCounters(tournament);
    await logChange(tournament, "registered", registration);
    await sendSafely(email, registeredEmail(params.language, {
      tournament: tournament.name, person: name, link: manageLink(tournament.ref.id, token),
      waitingPosition: placed.status === "WAITING" ? placed.position : null, sharedEmail, note: emaNoteOf(tournament, registration),
    }));
    await sendEmaRequest(tournament, registration);
    return { status: placed.status, position: placed.position, emailHint: emailHint(email), manageToken: token };
  }
  await tournament.ref.collection(REGISTRATIONS).doc(id).set({
    ...base,
    status: "PENDING",
    order: Date.now(),
    pendingUntil: Date.now() + PENDING_HOURS * 3_600_000,
    pendingFood: food,
    pendingConsent: params.consent,
    updatedAt: FieldValue.serverTimestamp(),
  }, { merge: true });
  const sent = await sendSafely(email, verifyEmail(params.language, {
    tournament: tournament.name, person: name, link: manageLink(tournament.ref.id, token), sharedEmail,
  }));
  if (!sent) throw new HttpError(502, "email_failed", "The email could not be sent. Try again.");
  return { status: "PENDING", position: null, emailHint: emailHint(email), manageToken: null };
}

/**
 * Deletes what a registration without an EMA number keeps outside its document: the photo for the EMA registration and,
 * for an old registration, the food restrictions under its id (`personPrivate/noema-...`). Nobody else uses them, so
 * they go with the registration.
 */
export async function deleteNoEmaData(tournamentId: string, registrationId: string): Promise<void> {
  if (!registrationId.startsWith("noema-")) return;
  await deleteEmaRequestPhoto(tournamentId, registrationId);
  try {
    await db.doc(`${PERSON_PRIVATE}/${registrationId}`).delete();
  } catch (error) {
    console.error("Deleting the food restrictions of a registration without an EMA number failed", error);
  }
}

/**
 * The folder of the photos for the EMA registration: `<tournamentId>_<registrationId>.<extension>`. The app stopped
 * asking for them on 2026-12-02, before they reached production; this only cleans what staging kept.
 */
const EMA_REQUEST_PHOTOS = "emaRequestPhotos";

/** Deletes the photo for the EMA registration of a registration, if it has one. */
export async function deleteEmaRequestPhoto(tournamentId: string, registrationId: string): Promise<void> {
  if (!registrationId.startsWith("noema-")) return;
  try {
    await storage.deleteFiles({ prefix: `${EMA_REQUEST_PHOTOS}/${tournamentId}_${registrationId}.` });
  } catch (error) {
    console.error("Deleting the photo for an EMA registration failed", error);
  }
}

/**
 * The person writes the EMA number that its federation gave it. The registration moves to the
 * number, with the name and country of the EMA registry, and the organization gets an email to check it.
 */
export async function setOwnEmaNumber(params: { tournamentId: string; uid: string | null; token: string | null; emaId: unknown }): Promise<OwnRegistration> {
  const { tournament, registration } = await resolveOwnRegistration(params);
  assertBeforeDraw(tournament);
  if (!isEmaPending(registration)) throw conflict("The registration has an EMA number", { code: "HAS_EMA_NUMBER" });
  if (registration.status === "PENDING") throw conflict("Confirm the registration first", { code: "PENDING" });
  const newId = await changeEmaNumber(tournament, registration.emaId, params.emaId);
  const moved = toStored(await tournament.ref.collection(REGISTRATIONS).doc(newId).get());
  await sendSafely(tournament.contactEmail, organizationEmaSentEmail(organizationLanguage(tournament.hostCountry), {
    tournament: tournament.name, person: registration.name, emaId: newId, registryName: moved.name,
  }), registration.email);
  return ownView(tournament, moved);
}

/**
 * The registrations closed (Ernesto, 2026-12-02): nobody is removed for a missing EMA number. The organization gets one email
 * with who still has no EMA number and the waiting list in order, to decide before the draw. Nothing is sent when there
 * is nothing to decide. Returns whether it was sent.
 */
export async function reportAtClose(tournament: TournamentForRegistrations, link: string): Promise<boolean> {
  const all = (await tournament.ref.collection(REGISTRATIONS).get()).docs.map(toStored).filter((registration) => registration.status !== "PENDING");
  const emaPending = all.filter(isEmaPending).sort(byOrder);
  const waiting = all.filter((registration) => registration.status === "WAITING").sort(byOrder);
  if (emaPending.length === 0 && waiting.length === 0) return false;
  const settings = await refreshCounters(tournament);
  return sendSafely(tournament.contactEmail, organizationCloseReportEmail(organizationLanguage(tournament.hostCountry), {
    tournament: tournament.name,
    emaPending: emaPending.map((registration) => ({ label: registration.name, email: registration.email })),
    waiting: waiting.map(personLabelOf),
    confirmed: settings.confirmed,
    places: tournament.settings.maxPlayers,
    link,
  }));
}

/** The name of a person for the organization: with the EMA number, or alone while it is pending. */
function personLabelOf(registration: StoredRegistration): string {
  return isEmaPending(registration) ? registration.name : personLabel(registration);
}
