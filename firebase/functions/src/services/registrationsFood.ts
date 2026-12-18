import { FieldValue } from "firebase-admin/firestore";

import { db } from "../firebase";
import { badRequest, notFound } from "../api/httpError";
import { normalizeFoodRestrictions } from "./registrationSettings";
import { readOrganizerIds } from "./organizationsService";
import { accountOfEma, emaIdOfUid, loadTournament, PERSON_PRIVATE, REGISTRATIONS, type TournamentForRegistrations } from "./registrationsCore";

/** The food restrictions can tell about health (allergies, intolerances), so they need the consent of the person. */
export function assertFoodConsent(food: string, consent: boolean): void {
  if (food !== "" && !consent) throw badRequest("The food restrictions need the consent", { code: "CONSENT_REQUIRED" });
}

/** The fields of a registration, or of a profile, with these food restrictions. An empty text removes them. */
export function foodFields(food: string): Record<string, unknown> {
  return food === ""
    ? { foodRestrictions: "", foodConsentAt: FieldValue.delete() }
    : { foodRestrictions: food, foodConsentAt: FieldValue.serverTimestamp() };
}

/**
 * The account whose profile keeps the food restrictions of a registration: the account that registered, or the account
 * of its EMA number. None for a registration without one.
 */
export async function profileUidOf(registration: { emaId: string; uid: string | null }): Promise<string | null> {
  if (registration.uid != null) return registration.uid;
  if (!/^\d+$/.test(registration.emaId)) return null;
  return (await accountOfEma(registration.emaId))?.uid ?? null;
}

/**
 * The person wrote its food restrictions in a registration: its profile keeps them for the next one, unless the person
 * chose to keep them only for this tournament ([save] false). A deleted account has no profile to keep them.
 */
export async function saveProfileFood(uid: string | null, food: string, save = true): Promise<void> {
  if (uid == null || !save) return;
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

/** A registration of the person in a tournament that has not ended, with the food restrictions it keeps. */
export type FoodRegistration = { tournamentId: string; tournamentName: string; foodRestrictions: string };

/** Where the food restrictions of a person are: its profile, and each registration of its tournaments that go on. */
export type FoodPlaces = { foodRestrictions: string; registrations: FoodRegistration[] };

/**
 * The registrations of an account in the tournaments that have not ended: the ones it made (`uid`) and the one of its
 * EMA number. A pending one is not a registration yet. When the person changes its food restrictions it chooses which
 * of them change too (Ernesto, 2026-12-02).
 */
export async function ownFoodRegistrations(uid: string, today: string = new Date().toISOString().slice(0, 10)): Promise<
  { ref: FirebaseFirestore.DocumentReference; registration: FoodRegistration }[]
> {
  const [tournaments, emaId] = await Promise.all([
    db.collection("tournaments").where("eventEndDate", ">=", today).get(),
    emaIdOfUid(uid),
  ]);
  // Every tournament at the same time: one after another took a round trip per tournament that goes on (audit, 2026-12-16).
  const perTournament = await Promise.all(
    tournaments.docs.map(async (tournament) => {
      const registrations = tournament.ref.collection(REGISTRATIONS);
      const [byUid, byEma] = await Promise.all([
        registrations.where("uid", "==", uid).get(),
        emaId == null ? null : registrations.doc(emaId).get(),
      ]);
      const docs = [...byUid.docs, ...(byEma?.exists ? [byEma] : [])];
      const seen = new Set<string>();
      const found: { ref: FirebaseFirestore.DocumentReference; registration: FoodRegistration }[] = [];
      for (const doc of docs) {
        if (seen.has(doc.id) || doc.get("status") === "PENDING") continue;
        seen.add(doc.id);
        found.push({
          ref: doc.ref,
          registration: {
            tournamentId: tournament.id,
            tournamentName: String(tournament.get("name") ?? ""),
            foodRestrictions: String(doc.get("foodRestrictions") ?? ""),
          },
        });
      }
      return found;
    }),
  );
  const found = perTournament.flat();
  return found.sort((a, b) => a.registration.tournamentName.localeCompare(b.registration.tournamentName));
}

/** The food restrictions of the profile and of the registrations of the account that go on. */
export async function foodPlacesOf(uid: string): Promise<FoodPlaces> {
  const [foodRestrictions, registrations] = await Promise.all([profileFoodOf(uid), ownFoodRegistrations(uid)]);
  return { foodRestrictions, registrations: registrations.map((it) => it.registration) };
}

/**
 * The person changes its food restrictions: in its profile ([profile], true for the apps that do not send it) and in
 * the registrations of the [tournaments] it picked. A tournament where it has no registration that goes on is left
 * alone: the registration may have gone meanwhile.
 */
export async function setProfileFood(uid: string, foodValue: unknown, consent: boolean, profile = true, tournaments: unknown = []): Promise<void> {
  const food = normalizeFoodRestrictions(foodValue);
  assertFoodConsent(food, consent);
  const picked = new Set(Array.isArray(tournaments) ? tournaments.filter((it): it is string => typeof it === "string") : []);
  const ref = db.doc(`users/${uid}`);
  if (!(await ref.get()).exists) throw notFound("User profile not found");
  if (profile) await ref.update({ ...foodFields(food), updatedAt: FieldValue.serverTimestamp() });
  if (picked.size === 0) return;
  for (const { ref: registration, registration: { tournamentId } } of await ownFoodRegistrations(uid)) {
    if (picked.has(tournamentId)) await registration.update({ ...foodFields(food), updatedAt: FieldValue.serverTimestamp() });
  }
}

/**
 * The organizers see the food restrictions only after their organization commits to use them only for the food of the
 * tournament (Ernesto, 2026-12-18; docs/registrations.md, "Food restrictions"). Each organization accepts once, for all
 * its tournaments. A tournament without an organization keeps the acceptance itself.
 */
export async function foodTermsAccepted(tournament: TournamentForRegistrations): Promise<boolean> {
  const organizerIds = readOrganizerIds(tournament.data.organizerIds);
  if (organizerIds.length === 0) return tournament.data.foodTermsAcceptedAt != null;
  const organizations = await db.getAll(...organizerIds.map((id) => db.doc(`organizations/${id}`)));
  return organizations.some((organization) => organization.exists && organization.get("foodTermsAcceptedAt") != null);
}

/** An organizer accepts the commitment for the organizations of the tournament: who and when stay with them. */
export async function acceptFoodTerms(tournamentId: string, uid: string): Promise<void> {
  const tournament = await loadTournament(tournamentId);
  const acceptance = { foodTermsAcceptedAt: FieldValue.serverTimestamp(), foodTermsAcceptedBy: uid };
  const organizerIds = readOrganizerIds(tournament.data.organizerIds);
  if (organizerIds.length === 0) {
    await tournament.ref.update(acceptance);
    return;
  }
  const organizations = await db.getAll(...organizerIds.map((id) => db.doc(`organizations/${id}`)));
  const batch = db.batch();
  organizations.filter((organization) => organization.exists && organization.get("foodTermsAcceptedAt") == null)
    .forEach((organization) => batch.update(organization.ref, acceptance));
  await batch.commit();
}
