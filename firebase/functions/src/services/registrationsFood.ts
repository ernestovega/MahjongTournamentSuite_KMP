import { FieldValue } from "firebase-admin/firestore";

import { db } from "../firebase";
import { badRequest, notFound } from "../api/httpError";
import { normalizeFoodRestrictions } from "./registrationSettings";
import { accountOfEma, PERSON_PRIVATE, REGISTRATIONS } from "./registrationsCore";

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
 * The person wrote its food restrictions in a registration: its profile keeps them for the next one. A deleted account
 * has no profile to keep them.
 */
export async function saveProfileFood(uid: string | null, food: string): Promise<void> {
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
