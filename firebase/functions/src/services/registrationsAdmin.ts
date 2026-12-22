import { FieldValue, Timestamp } from "firebase-admin/firestore";

import { db } from "../firebase";
import { badRequest, conflict, HttpError, notFound } from "../api/httpError";
import { bumpGlobalDataVersion } from "./dataVersionsService";
import type { Language } from "./i18n";
import {
  MAX_SLUG_LENGTH,
  normalizeFoodRestrictions,
  parseTeamName,
  type RegistrationSettingsView,
} from "./registrationSettings";
import { newFields, parseExtraAnswers, type ExtraField } from "./registrationExtras";
import { emaAssignedEmail } from "./registrationEmaEmails";
import { extrasAddedEmail, promotedEmail, registeredEmail, removedEmail } from "./registrationEmails";
import {
  accountOfEma,
  type AdminRegistration,
  assertBeforeDraw,
  EMA_PROBLEMS,
  isEmaPending,
  listStored,
  loadTournament,
  LOG,
  logChange,
  manageLink,
  missing,
  newToken,
  normalizedEmail,
  PERSON_PRIVATE,
  placeRegistration,
  promoteFromWaitingList,
  refreshCounters,
  REGISTRATIONS,
  registryPerson,
  sendSafely,
  SLUGS,
  TEAMS,
  toStored,
  type TournamentForRegistrations,
  validateRegistrationId,
} from "./registrationsCore";
import { foodFields, foodTermsAccepted } from "./registrationsFood";
import { adminRegistrations, legacyFoodOf } from "./registrationsLists";
import { deleteEmaRequestPhoto, deleteNoEmaData } from "./registrationsNoEma";
import { assertTeams, joinTeam, leaveTeamOf } from "./registrationsOwn";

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
export async function adminSetTeam(tournament: TournamentForRegistrations, emaId: string, teamName: unknown): Promise<void> {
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
  // Before the organization accepts the use of the food restrictions the list sends them empty: an app that saves the
  // empty text back must not delete what the person wrote.
  if (params.foodRestrictions !== undefined && !(await foodTermsAccepted(tournament))) params = { ...params, foodRestrictions: undefined };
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
export async function changeEmaNumber(tournament: TournamentForRegistrations, id: string, newEmaId: unknown): Promise<string> {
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
  /** What the fee includes. Undefined keeps what the tournament has (an older Manager does not send it). */
  includes?: string[];
  notify: boolean;
}): Promise<{ settings: RegistrationSettingsView; notified: number }> {
  const tournament = await loadTournament(params.tournamentId);
  await tournament.ref.update({
    "registration.feeCents": params.feeCents,
    "registration.currency": params.currency,
    "registration.extras": params.extras,
    ...(params.includes !== undefined ? { "registration.includes": params.includes } : {}),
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
  const settings = {
    ...tournament.settings, feeCents: params.feeCents, currency: params.currency, extras: params.extras,
    includes: params.includes ?? tournament.settings.includes,
  };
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
