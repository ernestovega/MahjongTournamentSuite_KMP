import { randomBytes } from "node:crypto";
import { FieldValue } from "firebase-admin/firestore";

import { auth, db } from "../firebase";
import { badRequest, conflict, HttpError, notFound } from "../api/httpError";
import { bumpGlobalDataVersion } from "./dataVersionsService";
import type { Language } from "./i18n";
import { LANGUAGES } from "./i18n";
import { sendEmail } from "./mailService";
import { EMA_PLAYER_REGISTRY_COLLECTION, toPlayer, validateEmaId } from "./playersService";
import {
  isValidEmail,
  localTime,
  readRegistrationSettings,
  type RegistrationSettingsView,
} from "./registrationSettings";
import { readExtraAnswers, type ExtraAnswers } from "./registrationExtras";
import { organizationLanguage, organizationPromotedEmail, promotedEmail } from "./registrationEmails";

/** The registrations: the types, the reads and the steps that the other registrationsX files share. */
export type RegistrationStatus = "PENDING" | "CONFIRMED" | "WAITING";
export type RegistrationSource = "SELF" | "ADMIN" | "IMPORT";

export type StoredRegistration = {
  emaId: string;
  name: string;
  country: string;
  email: string;
  status: RegistrationStatus;
  /** The order of the list: the time of the registration, in milliseconds. A promotion keeps it. */
  order: number;
  paid: boolean;
  teamId: string | null;
  language: Language;
  source: RegistrationSource;
  manageToken: string;
  /** Milliseconds after which a PENDING registration is removed. */
  pendingUntil: number | null;
  /**
   * What the import found wrong in the row of the file (INVALID_EMA, DUPLICATE_EMA, EMA_NOT_FOUND, INVALID_EMAIL).
   * The row is imported anyway and the organizer fixes it in the list. Without a valid EMA number the id of the
   * registration is `row-<line>` and [fileEmaId] keeps the text of the file.
   */
  problems: string[];
  fileEmaId: string | null;
  /** The answers to the extra options, as the document keeps them: [readExtraAnswers] checks them against the fields. */
  extras: unknown;
  /**
   * The food restrictions of this registration, for the organizers. Null for an old registration that kept them in
   * `personPrivate` ([legacyFoodOf]); a pending registration keeps them in `pendingFood` until its email is confirmed.
   */
  foodRestrictions: string | null;
  /** The account that registered, when it was signed in. */
  uid: string | null;
};

/**
 * The person registered without an EMA number and waits for it: the place is kept, and the draw waits for the number
 * (docs/registrations.md, "Without an EMA number").
 */
export const EMA_PENDING = "EMA_PENDING";

/** The problems that stop the draw: the person has no EMA number to play with. */
export const EMA_PROBLEMS = ["INVALID_EMA", "DUPLICATE_EMA", "EMA_NOT_FOUND", EMA_PENDING];

/** The id of a registration without an EMA number: `noema-` and random letters and digits. */
const NO_EMA_ID = /^noema-[a-z0-9]{8,24}$/;

/**
 * The id of a registration: its EMA number, `row-<line>` for a row of an import without a valid one, or `noema-...` for
 * a person who registered without one.
 */
export function validateRegistrationId(value: unknown): string {
  const id = String(value ?? "").trim();
  return /^row-\d{1,4}$/.test(id) || NO_EMA_ID.test(id) ? id : validateEmaId(id);
}

/** What everyone sees: no email, no payment, no food restrictions. */
export type PublicRegistration = {
  emaId: string;
  name: string;
  country: string;
  status: "CONFIRMED" | "WAITING";
  /** 1, 2, 3... in its list: the places or the waiting list. */
  position: number;
  teamId: string | null;
  /** The photo of the account of the person, or else the photo of its EMA player. Both are public. */
  photoUrl?: string | null;
  /** Only when true: the person registered without an EMA number and waits for it. Then [emaId] is `noema-...`. */
  emaPending?: boolean;
};

/** A team. `captainEmaId` is always empty since teams have no captain (2026-12-23); the apps before then read it. */
export type RegistrationTeamView = { id: string; name: string; captainEmaId: string; members: string[] };

export type PublicRegistrations = {
  settings: RegistrationSettingsView;
  isTeams: boolean;
  registrations: PublicRegistration[];
  teams: RegistrationTeamView[];
};

/** What the organizers see. */
export type AdminRegistration = Omit<PublicRegistration, "status"> & {
  status: RegistrationStatus;
  email: string;
  paid: boolean;
  foodRestrictions: string;
  source: RegistrationSource;
  registeredAt: string;
  hasAccount: boolean;
  /** Another registration of the list has the same email. One account cannot share an email. */
  sharedEmail: boolean;
  /** See [StoredRegistration.problems]. */
  problems: string[];
  fileEmaId: string | null;
  /** The answers to the extra options. Private. */
  extras: ExtraAnswers;
};

export type OwnRegistration = Omit<PublicRegistration, "status"> & {
  status: RegistrationStatus;
  email: string;
  foodRestrictions: string;
  /** The token of the links of the emails. The app keeps it to manage the registration without an account. */
  manageToken: string;
  /** Another registration of the tournament has the same email: the app tells the person that one email has one account. */
  sharedEmail: boolean;
  /** The answers to the extra options. Private. */
  extras: ExtraAnswers;
};

export const REGISTRATIONS = "registrations";
export const TEAMS = "registrationTeams";
export const LOG = "registrationLog";
export const SLUGS = "registrationSlugs";
export const PERSON_PRIVATE = "personPrivate";

/** A 404 with a code that the apps turn into a text. */
export function missing(message: string, details: { code: string }): HttpError {
  return new HttpError(404, "not_found", message, details);
}

function playerAppUrl(): string {
  return (process.env.PLAYER_APP_URL ?? "https://mts.mahjongmadrid.com").replace(/\/$/, "");
}

/** The link of the emails: it confirms a pending registration and opens the page to manage it. */
export function manageLink(tournamentId: string, token: string): string {
  return `${playerAppUrl()}/registration?t=${encodeURIComponent(tournamentId)}&k=${encodeURIComponent(token)}`;
}

/** The public link of a tournament, `/<slug>`: the registrations while they last, the tournament after the draw. */
export function publicRegistrationLink(slug: string): string {
  return `${playerAppUrl()}/${encodeURIComponent(slug)}`;
}

export function adminRegistrationsLink(tournamentId: string): string {
  return `${playerAppUrl()}/admin/?registrations=${encodeURIComponent(tournamentId)}`;
}

export function newToken(): string {
  return randomBytes(24).toString("base64url");
}

function readLanguage(value: unknown): Language {
  return (LANGUAGES as readonly string[]).includes(String(value)) ? value as Language : "en";
}

export function toStored(doc: FirebaseFirestore.DocumentSnapshot): StoredRegistration {
  const status = doc.get("status");
  const source = doc.get("source");
  return {
    emaId: doc.id,
    name: String(doc.get("name") ?? ""),
    country: String(doc.get("country") ?? ""),
    email: String(doc.get("email") ?? ""),
    status: status === "CONFIRMED" || status === "WAITING" ? status : "PENDING",
    order: Number(doc.get("order") ?? 0),
    paid: doc.get("paid") === true,
    teamId: typeof doc.get("teamId") === "string" && doc.get("teamId") !== "" ? String(doc.get("teamId")) : null,
    language: readLanguage(doc.get("language")),
    source: source === "ADMIN" || source === "IMPORT" ? source : "SELF",
    manageToken: String(doc.get("manageToken") ?? ""),
    pendingUntil: typeof doc.get("pendingUntil") === "number" ? Number(doc.get("pendingUntil")) : null,
    problems: Array.isArray(doc.get("problems")) ? (doc.get("problems") as unknown[]).map(String) : [],
    fileEmaId: typeof doc.get("fileEmaId") === "string" ? String(doc.get("fileEmaId")) : null,
    extras: doc.get("extras") ?? null,
    foodRestrictions: typeof doc.get("foodRestrictions") === "string" ? String(doc.get("foodRestrictions")) : null,
    uid: typeof doc.get("uid") === "string" && doc.get("uid") !== "" ? String(doc.get("uid")) : null,
  };
}

/** True while the person waits for its EMA number. */
export function isEmaPending(registration: { problems: string[] }): boolean {
  return registration.problems.includes(EMA_PENDING);
}

/** The local date of the venue today, yyyy-MM-dd. */
export function venueToday(tournament: TournamentForRegistrations): string {
  return localTime(new Date(), tournament.timeZone).date;
}

export function eventStartOf(tournament: TournamentForRegistrations): string | null {
  const value = tournament.data.eventStartDate;
  return typeof value === "string" && value !== "" ? value : null;
}

export function answersOf(tournament: TournamentForRegistrations, registration: StoredRegistration): ExtraAnswers {
  return readExtraAnswers(tournament.settings.extras, registration.extras);
}

export const byOrder = (left: StoredRegistration, right: StoredRegistration) => left.order - right.order || left.emaId.localeCompare(right.emaId);

/** Gives each confirmed and waiting registration its number in its list. */
export function withPositions(registrations: StoredRegistration[]): Array<StoredRegistration & { position: number }> {
  const counters: Record<RegistrationStatus, number> = { PENDING: 0, CONFIRMED: 0, WAITING: 0 };
  return [...registrations].sort(byOrder).map((registration) => ({
    ...registration,
    position: ++counters[registration.status],
  }));
}

export type TournamentForRegistrations = {
  ref: FirebaseFirestore.DocumentReference;
  name: string;
  isTeams: boolean;
  contactEmail: string;
  hostCountry: string;
  timeZone: string | null;
  drawPending: boolean;
  settings: RegistrationSettingsView;
  data: FirebaseFirestore.DocumentData;
};

export async function loadTournament(tournamentId: string): Promise<TournamentForRegistrations> {
  const ref = db.collection("tournaments").doc(tournamentId);
  const snapshot = await ref.get();
  if (!snapshot.exists) throw notFound("Tournament not found");
  const settings = readRegistrationSettings(snapshot.get("registration"));
  if (settings == null) throw missing("This tournament has no registrations", { code: "NO_REGISTRATIONS" });
  return {
    ref,
    name: String(snapshot.get("name") ?? ""),
    isTeams: snapshot.get("isTeams") === true,
    contactEmail: String(snapshot.get("contactEmail") ?? "").trim(),
    hostCountry: String(snapshot.get("hostCountry") ?? ""),
    timeZone: typeof snapshot.get("timeZone") === "string" ? String(snapshot.get("timeZone")) : null,
    drawPending: snapshot.get("drawPending") === true,
    settings,
    data: snapshot.data() as FirebaseFirestore.DocumentData,
  };
}

export async function listStored(tournament: TournamentForRegistrations): Promise<StoredRegistration[]> {
  const snapshot = await tournament.ref.collection(REGISTRATIONS).get();
  const now = Date.now();
  return snapshot.docs.map(toStored).filter((registration) => registration.status !== "PENDING" || (registration.pendingUntil ?? 0) > now);
}

export async function listTeams(tournament: TournamentForRegistrations, registrations: StoredRegistration[]): Promise<RegistrationTeamView[]> {
  if (!tournament.isTeams) return [];
  const snapshot = await tournament.ref.collection(TEAMS).get();
  return snapshot.docs.map((doc) => ({
    id: doc.id,
    name: String(doc.get("name") ?? ""),
    captainEmaId: "",
    members: registrations.filter((registration) => registration.teamId === doc.id && registration.status !== "PENDING")
      .sort(byOrder).map((registration) => registration.emaId),
  })).sort((left, right) => left.name.localeCompare(right.name));
}

export function toPublic(registration: StoredRegistration & { position: number }): PublicRegistration {
  return {
    emaId: registration.emaId,
    name: registration.name,
    country: registration.country,
    status: registration.status === "WAITING" ? "WAITING" : "CONFIRMED",
    position: registration.position,
    teamId: registration.teamId,
    ...(isEmaPending(registration) ? { emaPending: true } : {}),
  };
}

/** Writes the counters of the tournament, so the lists of tournaments show them without reading the registrations. */
export async function refreshCounters(tournament: TournamentForRegistrations): Promise<RegistrationSettingsView> {
  const stored = await listStored(tournament);
  const confirmed = stored.filter((registration) => registration.status === "CONFIRMED").length;
  const waiting = stored.filter((registration) => registration.status === "WAITING").length;
  await tournament.ref.update({ "registration.confirmed": confirmed, "registration.waiting": waiting, updatedAt: FieldValue.serverTimestamp() });
  await bumpGlobalDataVersion("tournaments");
  return { ...tournament.settings, confirmed, waiting };
}

export async function logChange(tournament: TournamentForRegistrations, kind: "registered" | "left" | "removed" | "promoted", registration: { emaId: string; name: string }) {
  await tournament.ref.collection(LOG).add({ kind, emaId: registration.emaId, name: registration.name, at: FieldValue.serverTimestamp() });
}

type RegistryPerson = { emaId: string; name: string; country: string };

export async function registryPerson(emaIdValue: unknown): Promise<RegistryPerson> {
  const emaId = validateEmaId(emaIdValue);
  const snapshot = await db.doc(`${EMA_PLAYER_REGISTRY_COLLECTION}/${emaId}`).get();
  if (!snapshot.exists) throw missing("EMA player not found", { code: "EMA_NOT_FOUND" });
  const player = toPlayer(emaId, snapshot.data() as FirebaseFirestore.DocumentData);
  if (player.disabled) throw missing("EMA player not found", { code: "EMA_NOT_FOUND" });
  return { emaId, name: `${player.firstName} ${player.lastName}`.trim(), country: player.country };
}

export async function accountOfEma(emaId: string): Promise<{ uid: string; email: string | null } | null> {
  const index = await db.doc(`emaIdIndex/${emaId}`).get();
  if (!index.exists) return null;
  const uid = String(index.get("uid") ?? "");
  try {
    const user = await auth.getUser(uid);
    return { uid, email: user.email?.toLowerCase() ?? null };
  } catch {
    return null;
  }
}

export async function emaIdOfUid(uid: string): Promise<string | null> {
  const emaId = (await db.doc(`users/${uid}`).get()).get("emaId");
  return typeof emaId === "string" && emaId !== "" ? emaId : null;
}

export function normalizedEmail(value: unknown): string {
  const email = String(value ?? "").trim().toLowerCase();
  if (!isValidEmail(email)) throw badRequest("Invalid email", { code: "INVALID_EMAIL" });
  return email;
}

export function assertOpen(tournament: TournamentForRegistrations): void {
  if (!tournament.drawPending) throw conflict("The draw is made: the registrations are over", { code: "DRAW_MADE" });
  if (tournament.settings.status !== "OPEN") throw conflict("The registrations are closed", { code: "REGISTRATION_CLOSED" });
}

export function assertBeforeDraw(tournament: TournamentForRegistrations): void {
  if (!tournament.drawPending) throw conflict("The draw is made: the registrations are over", { code: "DRAW_MADE" });
}

/**
 * Gives the registration its place or the waiting list, in a transaction, so two people never take the last place.
 * Returns the status and the position in its list.
 */
export async function placeRegistration(
  tournament: TournamentForRegistrations,
  emaId: string,
  data: Record<string, unknown>,
  forced?: "CONFIRMED" | "WAITING",
): Promise<{ status: "CONFIRMED" | "WAITING"; position: number }> {
  const result = await db.runTransaction(async (transaction) => {
    const [tournamentSnapshot, all] = await Promise.all([
      transaction.get(tournament.ref),
      transaction.get(tournament.ref.collection(REGISTRATIONS)),
    ]);
    const settings = readRegistrationSettings(tournamentSnapshot.get("registration"));
    const others = all.docs.map(toStored).filter((registration) => registration.emaId !== emaId);
    const confirmed = others.filter((registration) => registration.status === "CONFIRMED").length;
    const full = settings?.maxPlayers != null && confirmed >= settings.maxPlayers;
    const status = forced ?? (full ? "WAITING" : "CONFIRMED");
    const order = Number(data.order ?? Date.now());
    transaction.set(tournament.ref.collection(REGISTRATIONS).doc(emaId), {
      ...data, status, order, pendingUntil: FieldValue.delete(), updatedAt: FieldValue.serverTimestamp(),
    }, { merge: true });
    const sameList = others.filter((registration) => registration.status === status && (registration.order < order
      || (registration.order === order && registration.emaId < emaId)));
    return { status, position: sameList.length + 1 };
  });
  return result;
}

/**
 * Fills the free places with the waiting list, first come first served, in a transaction, so a place is never given
 * twice. Only while the tournament waits for its draw and has a number of places: without one, a person is on the
 * waiting list only because an organizer put it there. Each promoted person gets an email, and the organization one
 * email with all of them, unless [organizationEmail] is false (a cancellation tells the organization in its own email).
 */
export async function promoteFromWaitingList(
  tournament: TournamentForRegistrations,
  options: { organizationEmail: boolean } = { organizationEmail: true },
): Promise<StoredRegistration[]> {
  const promoted = await db.runTransaction(async (transaction) => {
    const [tournamentSnapshot, all] = await Promise.all([
      transaction.get(tournament.ref),
      transaction.get(tournament.ref.collection(REGISTRATIONS)),
    ]);
    if (tournamentSnapshot.get("drawPending") !== true) return [];
    const settings = readRegistrationSettings(tournamentSnapshot.get("registration"));
    if (settings?.maxPlayers == null) return [];
    const stored = all.docs.map(toStored);
    const free = settings.maxPlayers - stored.filter((registration) => registration.status === "CONFIRMED").length;
    if (free <= 0) return [];
    const chosen = stored.filter((registration) => registration.status === "WAITING").sort(byOrder).slice(0, free);
    for (const registration of chosen) {
      transaction.update(tournament.ref.collection(REGISTRATIONS).doc(registration.emaId), {
        status: "CONFIRMED", promotedAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp(),
      });
    }
    return chosen;
  });
  if (promoted.length === 0) return [];
  const settings = await refreshCounters(tournament);
  for (const registration of promoted) await logChange(tournament, "promoted", registration);
  await Promise.all(promoted.map((registration) => sendSafely(registration.email, promotedEmail(registration.language, {
    tournament: tournament.name, person: registration.name, link: manageLink(tournament.ref.id, registration.manageToken),
  }))));
  if (options.organizationEmail) {
    await sendSafely(tournament.contactEmail, organizationPromotedEmail(organizationLanguage(tournament.hostCountry), {
      tournament: tournament.name,
      promoted: promoted.map(personLabel),
      confirmed: settings.confirmed,
      waiting: settings.waiting,
    }));
  }
  return promoted;
}

export function personLabel(registration: { name: string; emaId: string }): string {
  return `${registration.name} (${registration.emaId})`;
}

export async function sendSafely(to: string, email: { subject: string; text: string; html: string }, replyTo?: string): Promise<boolean> {
  if (to === "") return false;
  try {
    await sendEmail({ to, ...email, replyTo });
    return true;
  } catch (error) {
    console.error("A registration email failed", error);
    return false;
  }
}

export type RegisterResult = {
  /** PENDING: the person must open the link of the email. */
  status: RegistrationStatus;
  position: number | null;
  /** The email that got the link, partly hidden, for example "er***@gmail.com". */
  emailHint: string;
  /** Only for a signed-in person: the app keeps it to open the registration later. */
  manageToken: string | null;
};

export function emailHint(email: string): string {
  const [user, domain] = email.split("@");
  if (!domain) return "";
  return `${user.slice(0, 2)}***@${domain}`;
}
