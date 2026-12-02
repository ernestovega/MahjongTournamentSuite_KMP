import { randomBytes } from "node:crypto";
import { FieldValue, Timestamp } from "firebase-admin/firestore";

import { auth, db, storage } from "../firebase";
import { badRequest, conflict, forbidden, HttpError, notFound } from "../api/httpError";
import { bumpGlobalDataVersion } from "./dataVersionsService";
import type { Language } from "./i18n";
import { LANGUAGES } from "./i18n";
import { sendEmail } from "./mailService";
import { EMA_PLAYER_REGISTRY_COLLECTION, listHiddenEmaIds, publicPhotoOf, readAccountPhoto, storePhotoFile, toPlayer, validateEmaId, type AccountPhoto } from "./playersService";
import { threeLetterCountryCodeToIso2, WORLD_COUNTRY_CODES } from "./countryCodes";
import { readSpreadsheetRecords } from "./playerImport";
import {
  isValidEmail,
  MAX_SLUG_LENGTH,
  normalizeFoodRestrictions,
  parseTeamName,
  PENDING_HOURS,
  localTime,
  readRegistrationSettings,
  TEAM_SIZE,
  type RegistrationSettingsView,
} from "./registrationSettings";
import { readFormRows, type FormRow } from "./registrationImport";
import {
  assertChangesOpen,
  newFields,
  parseExtraAnswers,
  readExtraAnswers,
  type ExtraAnswers,
  type ExtraField,
} from "./registrationExtras";
import {
  emaAssignedEmail,
  emaPendingParagraph,
  emaRequestEmail,
  organizationCloseReportEmail,
  organizationEmaSentEmail,
  type EmaRequestDetails,
} from "./registrationEmaEmails";
import {
  extrasAddedEmail,
  leftEmail,
  noEmaNumberEmail,
  organizationLanguage,
  organizationLeftEmail,
  organizationPromotedEmail,
  promotedEmail,
  registeredEmail,
  removedEmail,
  teamAddedEmail,
  verifyEmail,
} from "./registrationEmails";

/**
 * The registrations of a tournament before its draw. One document per person:
 * `tournaments/{id}/registrations/{emaId}`. The EMA number is the key, so a person registers once.
 * - PENDING: registered without an account. It waits for the link of its email ([PENDING_HOURS] hours).
 * - CONFIRMED: has a place. WAITING: on the waiting list, because the places were full.
 * The food restrictions (Ernesto, 2026-12-02): each registration keeps its own, for the organizers of its tournament, and
 * goes away with them. An account keeps the last ones in its profile (`users/{uid}`): the form of the next registration
 * starts with them, and each change that the person makes in a registration goes to the profile too. They can change
 * with time, or only for one tournament. A changed text of the organizers stays in the registration. The account starts
 * without them. Before, they were kept by person in `personPrivate/{emaId}`: [migrateLegacyFoodRestrictions] moves them.
 * Teams: `tournaments/{id}/registrationTeams/{teamId}` with a name and a captain. The members are the
 * registrations with that teamId. The draw turns them into the teams of the tournament.
 * See docs/registrations.md.
 */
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
   * Registered without an EMA number ([EMA_PENDING] in [problems]) by a person from another country than the
   * tournament: it gets the number itself. Nobody is removed at the close for a missing number: the organization decides
   * before the draw (reportAtClose).
   */
  emaSelfManaged: boolean;
  /** The details for the EMA registration of a person from the country of the tournament. Only the organizers see them. */
  emaRequest: EmaRequestDetails | null;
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
  /** Only with [emaPending]: see [StoredRegistration.emaSelfManaged] and [StoredRegistration.emaRequest]. */
  emaSelfManaged?: boolean;
  emaRequest?: EmaRequestDetails | null;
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
  /** Only with [emaPending]: the person gets its EMA number itself, and writes it here when it has it. */
  emaSelfManaged?: boolean;
};

const REGISTRATIONS = "registrations";
const TEAMS = "registrationTeams";
const LOG = "registrationLog";
const SLUGS = "registrationSlugs";
const PERSON_PRIVATE = "personPrivate";

/** A 404 with a code that the apps turn into a text. */
function missing(message: string, details: { code: string }): HttpError {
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

function adminRegistrationsLink(tournamentId: string): string {
  return `${playerAppUrl()}/admin/?registrations=${encodeURIComponent(tournamentId)}`;
}

function newToken(): string {
  return randomBytes(24).toString("base64url");
}

function readLanguage(value: unknown): Language {
  return (LANGUAGES as readonly string[]).includes(String(value)) ? value as Language : "en";
}

function toStored(doc: FirebaseFirestore.DocumentSnapshot): StoredRegistration {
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
    emaSelfManaged: doc.get("emaSelfManaged") === true,
    emaRequest: readEmaRequest(doc.get("emaRequest")),
    foodRestrictions: typeof doc.get("foodRestrictions") === "string" ? String(doc.get("foodRestrictions")) : null,
    uid: typeof doc.get("uid") === "string" && doc.get("uid") !== "" ? String(doc.get("uid")) : null,
  };
}

function readEmaRequest(value: unknown): EmaRequestDetails | null {
  if (value == null || typeof value !== "object") return null;
  const map = value as Record<string, unknown>;
  return {
    nationalId: String(map.nationalId ?? ""),
    address: String(map.address ?? ""),
    postalCode: String(map.postalCode ?? ""),
    phone: String(map.phone ?? ""),
    photoUrl: typeof map.photoUrl === "string" && map.photoUrl !== "" ? map.photoUrl : null,
  };
}

/** True while the person waits for its EMA number. */
export function isEmaPending(registration: { problems: string[] }): boolean {
  return registration.problems.includes(EMA_PENDING);
}

/** The local date of the venue today, yyyy-MM-dd. */
function venueToday(tournament: TournamentForRegistrations): string {
  return localTime(new Date(), tournament.timeZone).date;
}

function eventStartOf(tournament: TournamentForRegistrations): string | null {
  const value = tournament.data.eventStartDate;
  return typeof value === "string" && value !== "" ? value : null;
}

function answersOf(tournament: TournamentForRegistrations, registration: StoredRegistration): ExtraAnswers {
  return readExtraAnswers(tournament.settings.extras, registration.extras);
}

const byOrder = (left: StoredRegistration, right: StoredRegistration) => left.order - right.order || left.emaId.localeCompare(right.emaId);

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

async function listStored(tournament: TournamentForRegistrations): Promise<StoredRegistration[]> {
  const snapshot = await tournament.ref.collection(REGISTRATIONS).get();
  const now = Date.now();
  return snapshot.docs.map(toStored).filter((registration) => registration.status !== "PENDING" || (registration.pendingUntil ?? 0) > now);
}

async function listTeams(tournament: TournamentForRegistrations, registrations: StoredRegistration[]): Promise<RegistrationTeamView[]> {
  if (!tournament.isTeams) return [];
  const snapshot = await tournament.ref.collection(TEAMS).get();
  return snapshot.docs.map((doc) => ({
    id: doc.id,
    name: String(doc.get("name") ?? ""),
    captainEmaId: String(doc.get("captainEmaId") ?? ""),
    members: registrations.filter((registration) => registration.teamId === doc.id && registration.status !== "PENDING")
      .sort(byOrder).map((registration) => registration.emaId),
  })).sort((left, right) => left.name.localeCompare(right.name));
}

function toPublic(registration: StoredRegistration & { position: number }): PublicRegistration {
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

/** How long the photos of the people of a list stay in memory: the list is read again every minute by every viewer. */
const PHOTOS_TTL_MS = 5 * 60_000;
const photoCache = new Map<string, { at: number; url: string | null }>();

/**
 * The photo of each person, by EMA number: the photo of its account when it has one, or else the photo of its EMA
 * player (the same order as the profile of an account). A person without either, or who chose not to show a photo
 * publicly, has no entry.
 */
export async function photosOf(emaIds: string[]): Promise<Map<string, string>> {
  const now = Date.now();
  const result = new Map<string, string>();
  const missing = [...new Set(emaIds)].filter((emaId) => {
    const cached = photoCache.get(emaId);
    if (cached == null || now - cached.at > PHOTOS_TTL_MS) return true;
    if (cached.url != null) result.set(emaId, cached.url);
    return false;
  });
  if (missing.length === 0) return result;
  const accounts = await accountsOf(missing);
  const accountPhotos = new Map<string, AccountPhoto>();
  const emaPhotos = new Map<string, string>();
  const uids = [...accounts.entries()].filter(([, uid]) => uid !== "");
  for (let start = 0; start < uids.length; start += 300) {
    const chunk = uids.slice(start, start + 300);
    (await db.getAll(...chunk.map(([, uid]) => db.doc(`users/${uid}`)))).forEach((snapshot, index) => {
      if (snapshot.exists) accountPhotos.set(chunk[index][0], readAccountPhoto(snapshot.data()));
    });
  }
  // The EMA photo is read only for the people whose account gives no photo and does not hide it.
  const withoutAccountPhoto = missing.filter((emaId) => {
    const account = accountPhotos.get(emaId);
    return account == null || (account.publicPhoto && account.photoUrl == null);
  });
  for (let start = 0; start < withoutAccountPhoto.length; start += 300) {
    const chunk = withoutAccountPhoto.slice(start, start + 300);
    (await db.getAll(...chunk.map((emaId) => db.doc(`${EMA_PLAYER_REGISTRY_COLLECTION}/${emaId}`)))).forEach((snapshot, index) => {
      const url = snapshot.exists ? toPlayer(chunk[index], snapshot.data() as FirebaseFirestore.DocumentData).photoUrl : null;
      if (url) emaPhotos.set(chunk[index], url);
    });
  }
  missing.forEach((emaId) => {
    const url = publicPhotoOf(emaPhotos.get(emaId) ?? null, accountPhotos.get(emaId));
    photoCache.set(emaId, { at: now, url });
    if (url != null) result.set(emaId, url);
  });
  return result;
}

/** The list that everyone sees. Pending registrations stay out until their email is confirmed. */
export async function publicRegistrations(tournamentId: string): Promise<PublicRegistrations> {
  const tournament = await loadTournament(tournamentId);
  const registrations = (await listStored(tournament)).filter((registration) => registration.status !== "PENDING");
  const [photos, hidden] = await Promise.all([photosOf(registrations.map((registration) => registration.emaId)), listHiddenEmaIds()]);
  return {
    settings: tournament.settings,
    isTeams: tournament.isTeams,
    // A person who asked to stay hidden from the public is only a number in its list, as in the players of a tournament.
    registrations: withPositions(registrations).map((registration) => (hidden.has(registration.emaId)
      ? { ...toPublic(registration), name: `#${registration.position}`, country: "", photoUrl: null }
      : { ...toPublic(registration), photoUrl: photos.get(registration.emaId) ?? null })),
    teams: await listTeams(tournament, registrations),
  };
}

/**
 * The food restrictions that the old registrations kept by person, in `personPrivate/{id}`, until
 * [migrateLegacyFoodRestrictions] moves them into the registrations.
 */
async function legacyFoodOf(emaIds: string[]): Promise<Map<string, string>> {
  const result = new Map<string, string>();
  for (let start = 0; start < emaIds.length; start += 300) {
    const refs = emaIds.slice(start, start + 300).map((emaId) => db.doc(`${PERSON_PRIVATE}/${emaId}`));
    (await db.getAll(...refs)).forEach((snapshot) => {
      if (snapshot.exists) result.set(snapshot.id, String(snapshot.get("foodRestrictions") ?? ""));
    });
  }
  return result;
}

async function accountsOf(emaIds: string[]): Promise<Map<string, string>> {
  const uids = new Map<string, string>();
  for (let start = 0; start < emaIds.length; start += 300) {
    const refs = emaIds.slice(start, start + 300).map((emaId) => db.doc(`emaIdIndex/${emaId}`));
    (await db.getAll(...refs)).forEach((snapshot) => {
      if (snapshot.exists) uids.set(snapshot.id, String(snapshot.get("uid") ?? ""));
    });
  }
  return uids;
}

/** The list of the organizers, with emails, payments and food restrictions. */
export async function adminRegistrations(tournamentId: string): Promise<{
  settings: RegistrationSettingsView;
  isTeams: boolean;
  drawPending: boolean;
  /** The public link of the registrations, for the organizers to share. */
  publicLink: string;
  registrations: AdminRegistration[];
  teams: RegistrationTeamView[];
}> {
  const tournament = await loadTournament(tournamentId);
  const stored = await listStored(tournament);
  const emaIds = stored.map((registration) => registration.emaId);
  const [food, accounts, photos, docs] = await Promise.all([
    legacyFoodOf(stored.filter((registration) => registration.foodRestrictions == null).map((registration) => registration.emaId)),
    accountsOf(emaIds),
    photosOf(emaIds),
    tournament.ref.collection(REGISTRATIONS).select("createdAt", "importFood").get(),
  ]);
  const createdAt = new Map(docs.docs.map((doc) => [doc.id, doc.get("createdAt")]));
  // An old import kept the food restrictions of a row without a valid EMA number in `importFood`.
  docs.docs.forEach((doc) => {
    if (typeof doc.get("importFood") === "string" && !food.has(doc.id)) food.set(doc.id, String(doc.get("importFood")));
  });
  const emailCount = new Map<string, number>();
  stored.forEach((registration) => {
    if (registration.email !== "") emailCount.set(registration.email, (emailCount.get(registration.email) ?? 0) + 1);
  });
  const nonPending = stored.filter((registration) => registration.status !== "PENDING");
  return {
    settings: tournament.settings,
    isTeams: tournament.isTeams,
    drawPending: tournament.drawPending,
    publicLink: publicRegistrationLink(tournament.settings.slug),
    registrations: withPositions(stored).map((registration) => {
      const created = createdAt.get(registration.emaId);
      return {
        ...toPublic(registration),
        photoUrl: photos.get(registration.emaId) ?? null,
        status: registration.status,
        email: registration.email,
        paid: registration.paid,
        foodRestrictions: registration.foodRestrictions ?? food.get(registration.emaId) ?? "",
        source: registration.source,
        registeredAt: new Date(registration.order || (created instanceof Timestamp ? created.toMillis() : 0)).toISOString(),
        hasAccount: accounts.has(registration.emaId),
        sharedEmail: registration.email !== "" && emailCount.get(registration.email)! > 1,
        problems: registration.problems,
        fileEmaId: registration.fileEmaId,
        extras: answersOf(tournament, registration),
        ...(isEmaPending(registration) ? { emaSelfManaged: registration.emaSelfManaged, emaRequest: registration.emaRequest } : {}),
      };
    }),
    teams: await listTeams(tournament, nonPending),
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

async function logChange(tournament: TournamentForRegistrations, kind: "registered" | "left" | "removed" | "promoted", registration: { emaId: string; name: string }) {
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

async function emaIdOfUid(uid: string): Promise<string | null> {
  const emaId = (await db.doc(`users/${uid}`).get()).get("emaId");
  return typeof emaId === "string" && emaId !== "" ? emaId : null;
}

/** The food restrictions can tell about health (allergies, intolerances), so they need the consent of the person. */
function assertFoodConsent(food: string, consent: boolean): void {
  if (food !== "" && !consent) throw badRequest("The food restrictions need the consent", { code: "CONSENT_REQUIRED" });
}

/** The fields of a registration, or of a profile, with these food restrictions. An empty text removes them. */
function foodFields(food: string): Record<string, unknown> {
  return food === ""
    ? { foodRestrictions: "", foodConsentAt: FieldValue.delete() }
    : { foodRestrictions: food, foodConsentAt: FieldValue.serverTimestamp() };
}

/**
 * The account whose profile keeps the food restrictions of a registration: the account that registered, or the account
 * of its EMA number. None for a registration without one.
 */
async function profileUidOf(registration: { emaId: string; uid: string | null }): Promise<string | null> {
  if (registration.uid != null) return registration.uid;
  if (!/^\d+$/.test(registration.emaId)) return null;
  return (await accountOfEma(registration.emaId))?.uid ?? null;
}

/**
 * The person wrote its food restrictions in a registration: its profile keeps them for the next one. A deleted account
 * has no profile to keep them.
 */
async function saveProfileFood(uid: string | null, food: string): Promise<void> {
  if (uid == null) return;
  try {
    await db.doc(`users/${uid}`).update({ ...foodFields(food), updatedAt: FieldValue.serverTimestamp() });
  } catch (error) {
    if ((error as { code?: unknown }).code !== 5) throw error;
  }
}

/** What [migrateLegacyFoodRestrictions] moved. */
export type FoodMigration = { people: number; registrations: number; profiles: number };

/**
 * Moves the food restrictions that were kept by person (`personPrivate/{id}`) into its registrations in the tournaments
 * that still use them ([currentTournaments]), and into the profile of the account of the person when the profile has
 * none. Then deletes the old document. The hourly job runs it: once everything is moved, it reads one empty query.
 */
export async function migrateLegacyFoodRestrictions(
  currentTournaments: () => Promise<FirebaseFirestore.DocumentReference[]>,
): Promise<FoodMigration> {
  const result: FoodMigration = { people: 0, registrations: 0, profiles: 0 };
  const legacy = await db.collection(PERSON_PRIVATE).limit(200).get();
  if (legacy.empty) return result;
  const tournaments = await currentTournaments();
  for (const person of legacy.docs) {
    const food = String(person.get("foodRestrictions") ?? "");
    let uid: string | null = null;
    if (food !== "") {
      const registrations = tournaments.length === 0 ? []
        : await db.getAll(...tournaments.map((tournament) => tournament.collection(REGISTRATIONS).doc(person.id)));
      for (const doc of registrations) {
        if (!doc.exists) continue;
        uid ??= typeof doc.get("uid") === "string" && doc.get("uid") !== "" ? String(doc.get("uid")) : null;
        if (typeof doc.get("foodRestrictions") === "string" || doc.get("status") === "PENDING") continue;
        await doc.ref.update({ foodRestrictions: food, foodConsentAt: person.get("foodConsentAt") ?? FieldValue.serverTimestamp() });
        result.registrations++;
      }
      uid ??= await profileUidOf({ emaId: person.id, uid: null });
      if (uid != null) {
        const profile = await db.doc(`users/${uid}`).get();
        if (profile.exists && typeof profile.get("foodRestrictions") !== "string") {
          await profile.ref.update({ foodRestrictions: food, foodConsentAt: person.get("foodConsentAt") ?? FieldValue.serverTimestamp() });
          result.profiles++;
        }
      }
    }
    await person.ref.delete();
    result.people++;
  }
  return result;
}

/** The food restrictions of the profile of an account. Empty for a new account (Ernesto, 2026-12-02). */
export async function profileFoodOf(uid: string): Promise<string> {
  return String((await db.doc(`users/${uid}`).get()).get("foodRestrictions") ?? "");
}

/** The person changes the food restrictions of its profile, outside a registration. The registrations keep theirs. */
export async function setProfileFood(uid: string, foodValue: unknown, consent: boolean): Promise<void> {
  const food = normalizeFoodRestrictions(foodValue);
  assertFoodConsent(food, consent);
  const ref = db.doc(`users/${uid}`);
  if (!(await ref.get()).exists) throw notFound("User profile not found");
  await ref.update({ ...foodFields(food), updatedAt: FieldValue.serverTimestamp() });
}

function normalizedEmail(value: unknown): string {
  const email = String(value ?? "").trim().toLowerCase();
  if (!isValidEmail(email)) throw badRequest("Invalid email", { code: "INVALID_EMAIL" });
  return email;
}

function assertOpen(tournament: TournamentForRegistrations): void {
  if (!tournament.drawPending) throw conflict("The draw is made: the registrations are over", { code: "DRAW_MADE" });
  if (tournament.settings.status !== "OPEN") throw conflict("The registrations are closed", { code: "REGISTRATION_CLOSED" });
}

function assertBeforeDraw(tournament: TournamentForRegistrations): void {
  if (!tournament.drawPending) throw conflict("The draw is made: the registrations are over", { code: "DRAW_MADE" });
}

/**
 * Gives the registration its place or the waiting list, in a transaction, so two people never take the last place.
 * Returns the status and the position in its list.
 */
async function placeRegistration(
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
async function promoteFromWaitingList(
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

function personLabel(registration: { name: string; emaId: string }): string {
  return `${registration.name} (${registration.emaId})`;
}

async function sendSafely(to: string, email: { subject: string; text: string; html: string }, replyTo?: string): Promise<boolean> {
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
    await saveProfileFood(params.uid, food);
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

async function ownView(tournament: TournamentForRegistrations, registration: StoredRegistration): Promise<OwnRegistration> {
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
    ...(isEmaPending(registration) ? { emaSelfManaged: registration.emaSelfManaged } : {}),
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
function emaNoteOf(tournament: TournamentForRegistrations, registration: StoredRegistration): string | undefined {
  if (!isEmaPending(registration)) return undefined;
  return emaPendingParagraph(registration.language, { selfManaged: registration.emaSelfManaged, closesOn: tournament.settings.closesOn });
}

/** The organization learns that a person without an EMA number has a place, with the details for the federation. */
async function sendEmaRequest(tournament: TournamentForRegistrations, registration: StoredRegistration): Promise<void> {
  await sendSafely(tournament.contactEmail, emaRequestEmail(organizationLanguage(tournament.hostCountry), {
    tournament: tournament.name,
    person: registration.name,
    country: registration.country,
    email: registration.email,
    selfManaged: registration.emaSelfManaged,
    details: registration.emaSelfManaged ? null : registration.emaRequest,
  }), registration.email);
}

/**
 * The person changes its food restrictions or its answers to the extra options. Each one is optional: an app that
 * does not send [extras] keeps them. A changed answer needs its option still open (registrationExtras.isLocked), also
 * after the draw, until the tournament starts. The food restrictions change always, and go to the profile of the
 * account too (Ernesto, 2026-12-02).
 */
export async function updateOwnRegistration(params: {
  tournamentId: string; uid: string | null; token: string | null; foodRestrictions?: unknown; consent: boolean; extras?: unknown;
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
  if (food != null) await saveProfileFood(await profileUidOf(registration), food);
  return ownView(tournament, {
    ...registration,
    ...(food != null ? { foodRestrictions: food } : {}),
    ...(extras != null ? { extras } : {}),
  });
}

/** Removes the person from its team. A captain hands the team to the next member, and an empty team goes away. */
async function leaveTeamOf(tournament: TournamentForRegistrations, registration: StoredRegistration): Promise<void> {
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

function assertTeams(tournament: TournamentForRegistrations): void {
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
async function joinTeam(tournament: TournamentForRegistrations, teamId: string, emaId: string): Promise<StoredRegistration> {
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

/** The longest text of each detail for the EMA registration. */
const MAX_EMA_DETAIL = { nationalId: 40, address: 200, postalCode: 20, phone: 40 };
/** The photo for the EMA registration: the app sends a small square image, so 1.5 MB is plenty. */
const MAX_EMA_PHOTO_BYTES = 1_500_000;

/** The two-letter code of a country (the host country of a tournament) from the three-letter code of a person. */
export function sameCountry(personCountry: string, hostCountry: string): boolean {
  const iso2 = threeLetterCountryCodeToIso2[personCountry.trim().toUpperCase()] ?? "";
  return iso2 !== "" && iso2 === hostCountry.trim().toUpperCase();
}

function emaDetail(value: unknown, max: number, code: string): string {
  const text = String(value ?? "").trim().replace(/\s+/g, " ");
  if (text === "") throw badRequest("Write all the details for the EMA registration", { code });
  return text.slice(0, max);
}

/**
 * A person without an EMA number registers (Ernesto, 2026-12-01). The place is kept with the EMA number pending, so the
 * draw waits for it (EMA_PENDING). Only the federation of the country of the person registers it at the EMA:
 * - From the country of the tournament: the person gives the details that the federation needs (national ID, address,
 *   postal code, phone and an optional photo). The organization gets them in an email, asks the federation, and writes
 *   the number in the registration when it arrives: the person gets it in an email.
 * - From another country ([StoredRegistration.emaSelfManaged]): the person gets the number from its own association or
 *   federation, and writes it in its registration. At the close nobody is removed: the organization gets who still has
 *   no number (reportAtClose) and decides before the draw (Ernesto, 2026-12-02).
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
  extras?: unknown;
  nationalId?: unknown;
  address?: unknown;
  postalCode?: unknown;
  phone?: unknown;
  photo?: unknown;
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
  const selfManaged = !sameCountry(country, tournament.hostCountry);
  let details: Omit<EmaRequestDetails, "photoUrl"> | null = null;
  let photo: { contentType: string; dataBase64: string } | null = null;
  if (!selfManaged) {
    details = {
      nationalId: emaDetail(params.nationalId, MAX_EMA_DETAIL.nationalId, "INVALID_NATIONAL_ID"),
      address: emaDetail(params.address, MAX_EMA_DETAIL.address, "INVALID_ADDRESS"),
      postalCode: emaDetail(params.postalCode, MAX_EMA_DETAIL.postalCode, "INVALID_POSTAL_CODE"),
      phone: emaDetail(params.phone, MAX_EMA_DETAIL.phone, "INVALID_PHONE"),
    };
    if (params.photo != null && typeof params.photo === "object") {
      const raw = params.photo as Record<string, unknown>;
      const dataBase64 = String(raw.dataBase64 ?? "").trim();
      if (dataBase64 !== "") {
        if (Buffer.byteLength(dataBase64, "base64") > MAX_EMA_PHOTO_BYTES) throw badRequest("The photo is too big", { code: "PHOTO_TOO_BIG" });
        photo = { contentType: String(raw.contentType ?? "").trim().toLowerCase(), dataBase64 };
      }
    }
  }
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
  const photoUrl = photo == null ? null : await storePhotoFile({ folder: EMA_REQUEST_PHOTOS, id: `${tournament.ref.id}_${id}`, ...photo });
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
    emaSelfManaged: selfManaged,
    emaRequest: details == null ? FieldValue.delete() : { ...details, photoUrl },
    ...(params.uid != null ? { uid: params.uid } : {}),
    ...(same == null ? { createdAt: FieldValue.serverTimestamp() } : {}),
  };
  const registration: StoredRegistration = {
    emaId: id, name, country, email, status: "PENDING", order: 0, paid: false, teamId: null, language: params.language,
    source: "SELF", manageToken: token, pendingUntil: null, problems: [EMA_PENDING], fileEmaId: null, extras,
    emaSelfManaged: selfManaged, emaRequest: details == null ? null : { ...details, photoUrl }, foodRestrictions: food,
    uid: params.uid,
  };
  if (accountEmail != null) {
    const placed = await placeRegistration(tournament, id, { ...base, ...foodFields(food) });
    await saveProfileFood(params.uid, food);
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

/** The folder of the photos for the EMA registration: `<tournamentId>_<registrationId>.<extension>`. */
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
 * The person from another country writes the EMA number that its federation gave it. The registration moves to the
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
    emaPending: emaPending.map((registration) => ({ label: registration.name, email: registration.email, selfManaged: registration.emaSelfManaged })),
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

// ---------------------------------------------------------------------------------------------------------------
// Organizers.

/** An organizer adds a person. The place is confirmed at once, or the waiting list when the places are full. */
export async function adminAddRegistration(params: {
  tournamentId: string; emaId: unknown; email: unknown; status?: unknown; paid?: unknown; foodRestrictions?: unknown;
  consent?: boolean; teamName?: unknown; notify?: boolean; extras?: unknown; language: Language;
}): Promise<AdminRegistration> {
  const tournament = await loadTournament(params.tournamentId);
  assertBeforeDraw(tournament);
  // The organizer may leave a required option without an answer: the person answers it later.
  const extras = parseExtraAnswers(tournament.settings.extras, params.extras ?? {}, false);
  const person = await registryPerson(params.emaId);
  const existing = await tournament.ref.collection(REGISTRATIONS).doc(person.emaId).get();
  if (existing.exists && toStored(existing).status !== "PENDING") throw conflict("This EMA number is already registered", { code: "ALREADY_REGISTERED" });
  const account = await accountOfEma(person.emaId);
  const typed = String(params.email ?? "").trim();
  const email = typed === "" ? account?.email ?? "" : normalizedEmail(typed);
  // The organizer writes what the person said, with the consent that the person gave to the organization. Only this
  // registration keeps it: the profile of the person keeps what the person writes.
  const food = normalizeFoodRestrictions(params.foodRestrictions);
  const token = existing.exists ? toStored(existing).manageToken || newToken() : newToken();
  const forced = params.status === "WAITING" ? "WAITING" : params.status === "CONFIRMED" ? "CONFIRMED" : undefined;
  const placed = await placeRegistration(tournament, person.emaId, {
    emaId: person.emaId, name: person.name, country: person.country, email, paid: params.paid === true, teamId: null,
    language: params.language, source: "ADMIN", manageToken: token, extras, ...foodFields(food), createdAt: FieldValue.serverTimestamp(),
  }, forced);
  if (params.teamName != null && String(params.teamName).trim() !== "") {
    await adminSetTeam(tournament, person.emaId, params.teamName);
  }
  await refreshCounters(tournament);
  await logChange(tournament, "registered", person);
  if (params.notify !== false && email !== "") {
    await sendSafely(email, registeredEmail(params.language, {
      tournament: tournament.name, person: person.name, link: manageLink(tournament.ref.id, token),
      waitingPosition: placed.status === "WAITING" ? placed.position : null,
    }));
  }
  return (await adminRegistrations(params.tournamentId)).registrations.find((item) => item.emaId === person.emaId) as AdminRegistration;
}

/** Puts a person in the team with this name, made when it does not exist. An empty name takes the person out of its team. */
async function adminSetTeam(tournament: TournamentForRegistrations, emaId: string, teamName: unknown): Promise<void> {
  assertTeams(tournament);
  const doc = await tournament.ref.collection(REGISTRATIONS).doc(emaId).get();
  if (!doc.exists) throw missing("Registration not found", { code: "REGISTRATION_NOT_FOUND" });
  const registration = toStored(doc);
  const text = String(teamName ?? "").trim();
  if (text === "") {
    await leaveTeamOf(tournament, registration);
    return;
  }
  const name = parseTeamName(text);
  const teams = await tournament.ref.collection(TEAMS).get();
  const found = teams.docs.find((team) => String(team.get("name") ?? "").toLowerCase() === name.toLowerCase());
  if (found?.id === registration.teamId) return;
  await leaveTeamOf(tournament, registration);
  if (found != null) {
    await joinTeam(tournament, found.id, emaId);
    return;
  }
  const teamRef = tournament.ref.collection(TEAMS).doc();
  const batch = db.batch();
  batch.set(teamRef, { name, captainEmaId: emaId, createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp() });
  batch.update(doc.ref, { teamId: teamRef.id, updatedAt: FieldValue.serverTimestamp() });
  await batch.commit();
}

/**
 * An organizer changes a registration: email, payment, team, food restrictions, extra options, or moves it between
 * the lists. The payment, the food restrictions and the extra options change after the draw too, without a deadline.
 */
export async function adminUpdateRegistration(params: {
  tournamentId: string; emaId: unknown; email?: unknown; status?: unknown; paid?: unknown; teamName?: unknown; foodRestrictions?: unknown;
  /** Another EMA number for the person, to fix a row of an import. */
  newEmaId?: unknown;
  extras?: unknown;
  /** True when the caller is a super admin or a club admin of an organizer, not only an editor. */
  callerIsAdmin?: boolean;
}): Promise<AdminRegistration> {
  const tournament = await loadTournament(params.tournamentId);
  // Once the tournament has started, only an admin changes what a registration says: payment, extras and food
  // (Ernesto, 2026-11-30). Before that an editor with the permission changes them too.
  const changesTheValues = params.paid !== undefined || params.extras !== undefined || params.foodRestrictions !== undefined;
  if (changesTheValues && params.callerIsAdmin !== true && Number(tournament.data.tablesWithProgress ?? 0) > 0) {
    throw new HttpError(403, "forbidden", "Only an admin changes a registration once the tournament has started", { code: "ADMIN_ONLY_AFTER_START" });
  }
  const changesTheDraw = params.email !== undefined || params.status !== undefined || params.teamName !== undefined
    || (params.newEmaId != null && String(params.newEmaId).trim() !== "");
  if (changesTheDraw) assertBeforeDraw(tournament);
  let emaId = validateRegistrationId(params.emaId);
  if (params.newEmaId != null && String(params.newEmaId).trim() !== "" && String(params.newEmaId).trim() !== emaId) {
    const old = await tournament.ref.collection(REGISTRATIONS).doc(emaId).get();
    const wasPending = old.exists && isEmaPending(toStored(old));
    emaId = await changeEmaNumber(tournament, emaId, params.newEmaId);
    if (wasPending) {
      // The EMA number arrived: the person gets it (Ernesto, 2026-12-01).
      const moved = toStored(await tournament.ref.collection(REGISTRATIONS).doc(emaId).get());
      await sendSafely(moved.email, emaAssignedEmail(moved.language, {
        tournament: tournament.name, person: moved.name, emaId, link: manageLink(tournament.ref.id, moved.manageToken),
      }));
    }
  }
  const ref = tournament.ref.collection(REGISTRATIONS).doc(emaId);
  const doc = await ref.get();
  if (!doc.exists) throw missing("Registration not found", { code: "REGISTRATION_NOT_FOUND" });
  const before = toStored(doc);
  const update: Record<string, unknown> = { updatedAt: FieldValue.serverTimestamp() };
  if (params.email !== undefined) {
    update.email = String(params.email ?? "").trim() === "" ? "" : normalizedEmail(params.email);
    if (before.problems.includes("INVALID_EMAIL")) update.problems = before.problems.filter((problem) => problem !== "INVALID_EMAIL");
  }
  if (params.paid !== undefined) update.paid = params.paid === true;
  if (params.extras !== undefined) update.extras = parseExtraAnswers(tournament.settings.extras, params.extras, false);
  // Only this registration: the profile of the person keeps what the person writes.
  if (params.foodRestrictions !== undefined) Object.assign(update, foodFields(normalizeFoodRestrictions(params.foodRestrictions)));
  let promoted = false;
  if (params.status !== undefined) {
    if (params.status !== "CONFIRMED" && params.status !== "WAITING") throw badRequest("status must be CONFIRMED or WAITING");
    // An organizer confirms a pending registration too, for example when the person never got the email.
    update.status = params.status;
    update.pendingUntil = FieldValue.delete();
    promoted = params.status === "CONFIRMED" && before.status === "WAITING";
  }
  await ref.update(update);
  if (params.teamName !== undefined) await adminSetTeam(tournament, emaId, params.teamName);
  if (params.status !== undefined) await refreshCounters(tournament);
  if (promoted) {
    await logChange(tournament, "promoted", before);
    const email = typeof update.email === "string" ? update.email : before.email;
    await sendSafely(email, promotedEmail(before.language, {
      tournament: tournament.name, person: before.name, link: manageLink(tournament.ref.id, before.manageToken),
    }));
  }
  return (await adminRegistrations(params.tournamentId)).registrations.find((item) => item.emaId === emaId) as AdminRegistration;
}

/**
 * Gives a registration of an import another EMA number: the registration moves to the new number, with the name and
 * the country of the EMA registry, and loses its problems with the EMA number. Returns the new id.
 */
async function changeEmaNumber(tournament: TournamentForRegistrations, id: string, newEmaId: unknown): Promise<string> {
  const person = await registryPerson(newEmaId);
  const oldRef = tournament.ref.collection(REGISTRATIONS).doc(id);
  const newRef = tournament.ref.collection(REGISTRATIONS).doc(person.emaId);
  const [oldDoc, taken] = await Promise.all([oldRef.get(), newRef.get()]);
  if (!oldDoc.exists) throw missing("Registration not found", { code: "REGISTRATION_NOT_FOUND" });
  if (taken.exists) throw conflict("This EMA number is already registered", { code: "ALREADY_REGISTERED" });
  const {
    fileEmaId: _fileEmaId, importFood: _importFood, emaSelfManaged: _selfManaged, emaRequest: _emaRequest, ...data
  } = oldDoc.data() as FirebaseFirestore.DocumentData;
  const problems = toStored(oldDoc).problems.filter((problem) => !EMA_PROBLEMS.includes(problem));
  // An old registration kept its food restrictions outside: an old import in `importFood`, a person without an EMA
  // number under the id of the registration.
  const food = typeof data.foodRestrictions === "string" ? null
    : typeof _importFood === "string" ? _importFood
      : (await legacyFoodOf([id])).get(id) ?? null;
  const batch = db.batch();
  batch.set(newRef, {
    ...data, ...(food != null ? { foodRestrictions: food } : {}),
    emaId: person.emaId, name: person.name, country: person.country, problems, updatedAt: FieldValue.serverTimestamp(),
  });
  batch.delete(oldRef);
  const teamId = typeof data.teamId === "string" && data.teamId !== "" ? data.teamId : null;
  if (teamId != null) {
    const team = await tournament.ref.collection(TEAMS).doc(teamId).get();
    if (team.exists && team.get("captainEmaId") === id) batch.update(team.ref, { captainEmaId: person.emaId });
  }
  if (id.startsWith("noema-")) batch.delete(db.doc(`${PERSON_PRIVATE}/${id}`));
  await batch.commit();
  await deleteEmaRequestPhoto(tournament.ref.id, id);
  return person.emaId;
}

/** An organizer removes a registration. The person gets an email, unless [notify] is false. */
export async function adminRemoveRegistration(params: { tournamentId: string; emaId: unknown; notify?: boolean }): Promise<void> {
  const tournament = await loadTournament(params.tournamentId);
  assertBeforeDraw(tournament);
  const emaId = validateRegistrationId(params.emaId);
  const doc = await tournament.ref.collection(REGISTRATIONS).doc(emaId).get();
  if (!doc.exists) throw missing("Registration not found", { code: "REGISTRATION_NOT_FOUND" });
  const registration = toStored(doc);
  await leaveTeamOf(tournament, registration);
  await doc.ref.delete();
  await deleteNoEmaData(tournament.ref.id, registration.emaId);
  await refreshCounters(tournament);
  if (registration.status === "PENDING") return;
  await logChange(tournament, "removed", registration);
  if (params.notify !== false) {
    await sendSafely(registration.email, removedEmail(registration.language, {
      tournament: tournament.name, contact: tournament.contactEmail || "—",
    }));
  }
  if (registration.status === "CONFIRMED") await promoteFromWaitingList(tournament);
}

/** Changes the state, places, close date or link name of the registrations. */
export async function updateRegistrationSettings(params: {
  tournamentId: string;
  status: "OPEN" | "CLOSED";
  maxPlayers: number | null;
  closesOn: string | null;
  slug: string;
}): Promise<RegistrationSettingsView> {
  const tournament = await loadTournament(params.tournamentId);
  assertBeforeDraw(tournament);
  await claimSlug(params.slug, tournament.ref.id, tournament.settings.slug);
  await tournament.ref.update({
    "registration.status": params.status,
    "registration.maxPlayers": params.maxPlayers,
    "registration.closesOn": params.closesOn,
    "registration.slug": params.slug,
    updatedAt: FieldValue.serverTimestamp(),
  });
  const updated = await loadTournament(params.tournamentId);
  // More places: the waiting list fills them at once.
  await promoteFromWaitingList(updated);
  return refreshCounters(updated);
}

/**
 * Changes the fee and the extra options, at any time (also after the draw, for example a dinner added later). The
 * answers to a removed option stay in the documents but nobody sees them. With [notify], the people with a place or on
 * the waiting list get an email with the new options. Returns the settings and how many emails went out.
 */
export async function updateRegistrationOptions(params: {
  tournamentId: string;
  feeCents: number | null;
  currency: string;
  extras: ExtraField[];
  notify: boolean;
}): Promise<{ settings: RegistrationSettingsView; notified: number }> {
  const tournament = await loadTournament(params.tournamentId);
  await tournament.ref.update({
    "registration.feeCents": params.feeCents,
    "registration.currency": params.currency,
    "registration.extras": params.extras,
    updatedAt: FieldValue.serverTimestamp(),
  });
  await bumpGlobalDataVersion("tournaments");
  const added = newFields(tournament.settings.extras, params.extras);
  let notified = 0;
  if (params.notify && added.length > 0) {
    const people = (await listStored(tournament)).filter((person) => person.status !== "PENDING" && person.email !== "");
    for (const person of people) {
      const sent = await sendSafely(person.email, extrasAddedEmail(person.language, {
        tournament: tournament.name, titles: added.map((field) => field.title), link: manageLink(tournament.ref.id, person.manageToken),
      }));
      if (sent) notified += 1;
    }
  }
  const settings = { ...tournament.settings, feeCents: params.feeCents, currency: params.currency, extras: params.extras };
  return { settings, notified };
}

/**
 * A free link name from [candidates] (shortest first): the first one that no other tournament uses, or the first one
 * with "-2", "-3"... The organizer did not type one, so the tournament gets one that works (the claim checks it again).
 */
export async function freeSlug(candidates: string[]): Promise<string> {
  const isFree = async (candidate: string) => {
    const current = await db.collection(SLUGS).doc(candidate).get();
    if (!current.exists) return true;
    const owner = await db.collection("tournaments").doc(String(current.get("tournamentId"))).get();
    return !owner.exists;
  };
  for (const candidate of candidates) if (await isFree(candidate)) return candidate;
  const base = candidates[0] ?? "";
  for (let n = 2; n <= 50 && base !== ""; n++) {
    const suffix = `-${n}`;
    const candidate = `${base.slice(0, MAX_SLUG_LENGTH - suffix.length).replace(/-+$/g, "")}${suffix}`;
    if (await isFree(candidate)) return candidate;
  }
  throw conflict("Another tournament uses this link", { code: "SLUG_TAKEN" });
}

/** Keeps the link name for one tournament. Another tournament cannot take it. */
export async function claimSlug(slug: string, tournamentId: string, previous: string | null): Promise<void> {
  await db.runTransaction(async (transaction) => {
    const ref = db.collection(SLUGS).doc(slug);
    const current = await transaction.get(ref);
    if (current.exists && current.get("tournamentId") !== tournamentId) {
      const owner = await transaction.get(db.collection("tournaments").doc(String(current.get("tournamentId"))));
      if (owner.exists) throw conflict("Another tournament uses this link", { code: "SLUG_TAKEN" });
    }
    transaction.set(ref, { tournamentId, updatedAt: FieldValue.serverTimestamp() });
    if (previous != null && previous !== "" && previous !== slug) transaction.delete(db.collection(SLUGS).doc(previous));
  });
}

export async function tournamentOfSlug(slug: string): Promise<string> {
  const doc = await db.collection(SLUGS).doc(slug.toLowerCase()).get();
  const tournamentId = doc.exists ? String(doc.get("tournamentId") ?? "") : "";
  if (tournamentId === "") throw notFound("Registration link not found");
  const tournament = await db.collection("tournaments").doc(tournamentId).get();
  if (!tournament.exists || tournament.get("isPublic") === false) throw notFound("Registration link not found");
  return tournamentId;
}

/**
 * The registrations of a person in the tournaments that wait for their draw, with a place or on the waiting list.
 * A pending registration (its email is not confirmed yet) is left out. After the draw the person has a slot instead.
 */
export async function registrationsOfEma(emaId: string): Promise<Array<{ tournamentId: string; status: "CONFIRMED" | "WAITING" }>> {
  if (emaId === "") return [];
  const pending = await db.collection("tournaments").where("drawPending", "==", true).get();
  if (pending.empty) return [];
  const snapshots = await db.getAll(...pending.docs.map((doc) => doc.ref.collection(REGISTRATIONS).doc(emaId)));
  return snapshots.flatMap((snapshot) => {
    const status = snapshot.exists ? snapshot.get("status") : null;
    const tournamentId = snapshot.ref.parent.parent?.id;
    if ((status !== "CONFIRMED" && status !== "WAITING") || tournamentId == null) return [];
    return [{ tournamentId, status }];
  });
}

/** Removes the pending registrations whose link is too old. */
export async function removeExpiredPending(tournament: TournamentForRegistrations, nowMs: number): Promise<number> {
  const pending = await tournament.ref.collection(REGISTRATIONS).where("status", "==", "PENDING").get();
  const expired = pending.docs.filter((doc) => Number(doc.get("pendingUntil") ?? 0) < nowMs);
  if (expired.length === 0) return 0;
  const batch = db.batch();
  expired.forEach((doc) => batch.delete(doc.ref));
  await batch.commit();
  for (const doc of expired) await deleteNoEmaData(tournament.ref.id, doc.id);
  return expired.length;
}

/** The changes of the last days, for the weekly report. */
export async function recentChanges(tournament: TournamentForRegistrations, sinceMs: number): Promise<{ registered: string[]; left: string[] }> {
  const log = await tournament.ref.collection(LOG).where("at", ">=", Timestamp.fromMillis(sinceMs)).get();
  const describe = (doc: FirebaseFirestore.QueryDocumentSnapshot) => `${String(doc.get("name") ?? "")} (${doc.get("emaId")})`;
  return {
    registered: log.docs.filter((doc) => doc.get("kind") === "registered").map(describe),
    left: log.docs.filter((doc) => doc.get("kind") === "left" || doc.get("kind") === "removed").map(describe),
  };
}

/** The Excel or CSV file of the form. 500 rows take far less. */
const MAX_IMPORT_FILE_BYTES = 5 * 1024 * 1024;

export type ImportRow = FormRow & {
  /** The name of the EMA registry, which the app uses instead of the name of the file. */
  registryName: string | null;
  registryCountry: string | null;
  /** Another row has the same email. */
  sharedEmail: boolean;
};

/**
 * Reads the answers of the old Google Form. Without [apply] it only checks them. With [apply] the file REPLACES the
 * list: every registration and team of now is removed (without an email), then every row is registered in the order
 * of the times of the form: places first, then the waiting list when the places are full. A row with problems is
 * registered too, with its problems, so the organizer fixes it in the list (see [StoredRegistration.problems]).
 * It sends no email: the people registered long ago. [replaced] is how many registrations the list has (preview) or
 * had (apply) before the import.
 */
export async function importRegistrations(params: {
  tournamentId: string; csv?: unknown; fileName?: unknown; dataBase64?: unknown; apply: boolean; language: Language;
}): Promise<{ rows: ImportRow[]; imported: number; replaced: number }> {
  const tournament = await loadTournament(params.tournamentId);
  assertBeforeDraw(tournament);
  let input: string | string[][];
  if (typeof params.dataBase64 === "string" && params.dataBase64 !== "") {
    const buffer = Buffer.from(params.dataBase64, "base64");
    if (buffer.length === 0) throw badRequest("Send the file", { code: "EMPTY_FILE" });
    if (buffer.length > MAX_IMPORT_FILE_BYTES) throw badRequest("The file is too large", { code: "TOO_MANY_ROWS" });
    input = await readSpreadsheetRecords(String(params.fileName ?? ""), buffer);
  } else if (typeof params.csv === "string" && params.csv.trim() !== "") {
    input = params.csv;
  } else {
    throw badRequest("Send the file", { code: "EMPTY_FILE" });
  }
  const formRows = readFormRows(input);
  const validIds = formRows.filter((row) => /^\d{8}$/.test(row.emaId)).map((row) => row.emaId);
  const registry = new Map<string, FirebaseFirestore.DocumentSnapshot>();
  const current = await tournament.ref.collection(REGISTRATIONS).get();
  for (let start = 0; start < validIds.length; start += 300) {
    const refs = validIds.slice(start, start + 300).map((emaId) => db.doc(`${EMA_PLAYER_REGISTRY_COLLECTION}/${emaId}`));
    (await db.getAll(...refs)).forEach((snapshot) => registry.set(snapshot.id, snapshot));
  }
  const emailCount = new Map<string, number>();
  formRows.forEach((row) => {
    if (row.email !== "") emailCount.set(row.email, (emailCount.get(row.email) ?? 0) + 1);
  });
  const rows: ImportRow[] = formRows.map((row) => {
    const snapshot = registry.get(row.emaId);
    const player = snapshot?.exists ? toPlayer(row.emaId, snapshot.data() as FirebaseFirestore.DocumentData) : null;
    const problems = [...row.problems];
    if (problems.length === 0 && (player == null || player.disabled)) problems.push("EMA_NOT_FOUND");
    return {
      ...row,
      problems,
      registryName: player == null ? null : `${player.firstName} ${player.lastName}`.trim(),
      registryCountry: player?.country ?? null,
      sharedEmail: row.email !== "" && emailCount.get(row.email)! > 1,
    };
  });
  const replaced = current.size;
  if (!params.apply) return { rows, imported: 0, replaced };
  await removeAllRegistrations(tournament, current.docs);
  let imported = 0;
  const ordered = [...rows]
    .sort((left, right) => (left.registeredAt ?? Number.MAX_SAFE_INTEGER) - (right.registeredAt ?? Number.MAX_SAFE_INTEGER) || left.line - right.line);
  for (const row of ordered) {
    const withoutEma = row.problems.includes("INVALID_EMA") || row.problems.includes("DUPLICATE_EMA");
    const id = withoutEma ? `row-${row.line}` : row.emaId;
    await placeRegistration(tournament, id, {
      emaId: id,
      name: row.registryName ?? (`${row.firstName} ${row.lastName}`.trim() || row.email || id),
      country: row.registryCountry ?? "",
      email: row.email,
      problems: row.problems,
      ...(withoutEma ? { fileEmaId: row.emaId } : {}),
      ...foodFields(row.foodRestrictions),
      paid: false,
      teamId: null,
      language: params.language,
      source: "IMPORT",
      manageToken: newToken(),
      order: row.registeredAt ?? Date.now() + row.line,
      createdAt: FieldValue.serverTimestamp(),
    });
    if (tournament.isTeams && row.team != null) {
      try {
        await adminSetTeam(tournament, id, row.team);
      } catch (error) {
        // A full team or a strange name leaves the person without a team. The organizer sees it in the list.
        console.warn("Import: the team of a row was not set", row.line, error);
      }
    }
    imported++;
  }
  await refreshCounters(tournament);
  return { rows, imported, replaced };
}

/** The import replaces the list: the registrations and teams of now go away, without emails. */
async function removeAllRegistrations(tournament: TournamentForRegistrations, docs: FirebaseFirestore.QueryDocumentSnapshot[]): Promise<void> {
  const teams = await tournament.ref.collection(TEAMS).get();
  const refs = [...docs.map((doc) => doc.ref), ...teams.docs.map((doc) => doc.ref)];
  for (let start = 0; start < refs.length; start += 400) {
    const batch = db.batch();
    refs.slice(start, start + 400).forEach((ref) => batch.delete(ref));
    await batch.commit();
  }
  for (const doc of docs) {
    const registration = toStored(doc);
    await deleteNoEmaData(tournament.ref.id, registration.emaId);
    if (registration.status !== "PENDING") await logChange(tournament, "removed", registration);
  }
}

/**
 * A change of the number of players after the draw (playerCountChange.ts). The people who leave the tournament lose
 * their registration, without an email: the organizer tells them. The people of the waiting list who take a new
 * slot get a place. When the registrations had a number of places, it becomes the new number of players.
 */
export async function applyPlayerCountToRegistrations(params: {
  tournamentId: string;
  removedEmaIds: string[];
  promotedEmaIds: string[];
  numPlayers: number;
}): Promise<void> {
  const tournament = await loadTournament(params.tournamentId);
  for (const emaId of params.removedEmaIds) {
    const doc = await tournament.ref.collection(REGISTRATIONS).doc(emaId).get();
    if (!doc.exists) continue;
    const registration = toStored(doc);
    await leaveTeamOf(tournament, registration);
    await doc.ref.delete();
    await deleteNoEmaData(tournament.ref.id, registration.emaId);
    if (registration.status !== "PENDING") await logChange(tournament, "removed", registration);
  }
  for (const emaId of params.promotedEmaIds) {
    const doc = await tournament.ref.collection(REGISTRATIONS).doc(emaId).get();
    if (!doc.exists) continue;
    await doc.ref.update({ status: "CONFIRMED", updatedAt: FieldValue.serverTimestamp() });
    await logChange(tournament, "promoted", toStored(doc));
  }
  if (tournament.settings.maxPlayers != null) {
    await tournament.ref.update({ "registration.maxPlayers": params.numPlayers });
    tournament.settings = { ...tournament.settings, maxPlayers: params.numPlayers };
  }
  await refreshCounters(tournament);
}

export { adminRegistrationsLink, listStored, toStored, REGISTRATIONS, TEAMS };
