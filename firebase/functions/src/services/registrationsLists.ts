import { Timestamp } from "firebase-admin/firestore";

import { db } from "../firebase";
import {
  EMA_PLAYER_REGISTRY_COLLECTION,
  publicPhotoOf,
  readAccountPhoto,
  toPlayer,
  type AccountPhoto,
} from "./playersService";
import type { RegistrationSettingsView } from "./registrationSettings";
import { foodTermsAccepted } from "./registrationsFood";
import {
  type AdminRegistration,
  answersOf,
  listStored,
  listTeams,
  loadTournament,
  missing,
  PERSON_PRIVATE,
  publicRegistrationLink,
  type PublicRegistrations,
  REGISTRATIONS,
  type RegistrationTeamView,
  toPublic,
  withPositions,
} from "./registrationsCore";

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
  const photos = await photosOf(registrations.map((registration) => registration.emaId));
  return {
    settings: tournament.settings,
    isTeams: tournament.isTeams,
    registrations: withPositions(registrations).map((registration) => ({ ...toPublic(registration), photoUrl: photos.get(registration.emaId) ?? null })),
    teams: await listTeams(tournament, registrations),
  };
}

/**
 * The food restrictions that the old registrations kept by person, in `personPrivate/{id}`, until
 * [migrateLegacyFoodRestrictions] moves them into the registrations.
 */
export async function legacyFoodOf(emaIds: string[]): Promise<Map<string, string>> {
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
  /** The organization accepted to use the food restrictions only for the food ([foodTermsAccepted]); before, none show. */
  foodTermsAccepted: boolean;
  registrations: AdminRegistration[];
  teams: RegistrationTeamView[];
}> {
  const tournament = await loadTournament(tournamentId);
  const stored = await listStored(tournament);
  const emaIds = stored.map((registration) => registration.emaId);
  const [food, accounts, photos, docs, termsAccepted] = await Promise.all([
    legacyFoodOf(stored.filter((registration) => registration.foodRestrictions == null).map((registration) => registration.emaId)),
    accountsOf(emaIds),
    photosOf(emaIds),
    tournament.ref.collection(REGISTRATIONS).select("createdAt", "importFood").get(),
    foodTermsAccepted(tournament),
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
    foodTermsAccepted: termsAccepted,
    registrations: withPositions(stored).map((registration) => {
      const created = createdAt.get(registration.emaId);
      return {
        ...toPublic(registration),
        photoUrl: photos.get(registration.emaId) ?? null,
        status: registration.status,
        email: registration.email,
        paid: registration.paid,
        foodRestrictions: termsAccepted ? registration.foodRestrictions ?? food.get(registration.emaId) ?? "" : "",
        source: registration.source,
        registeredAt: new Date(registration.order || (created instanceof Timestamp ? created.toMillis() : 0)).toISOString(),
        hasAccount: accounts.has(registration.emaId),
        sharedEmail: registration.email !== "" && emailCount.get(registration.email)! > 1,
        problems: registration.problems,
        fileEmaId: registration.fileEmaId,
        extras: answersOf(tournament, registration),
      };
    }),
    teams: await listTeams(tournament, nonPending),
  };
}
