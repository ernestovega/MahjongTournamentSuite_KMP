import { FieldValue } from "firebase-admin/firestore";

import { db } from "../firebase";
import { badRequest } from "../api/httpError";
import type { Language } from "./i18n";
import { EMA_PLAYER_REGISTRY_COLLECTION, toPlayer } from "./playersService";
import { readSpreadsheetRecords } from "./playerImport";
import { readFormRows, type FormRow } from "./registrationImport";
import { adminSetTeam } from "./registrationsAdmin";
import {
  assertBeforeDraw,
  loadTournament,
  logChange,
  newToken,
  placeRegistration,
  refreshCounters,
  REGISTRATIONS,
  TEAMS,
  toStored,
  type TournamentForRegistrations,
} from "./registrationsCore";
import { foodFields } from "./registrationsFood";
import { deleteNoEmaData } from "./registrationsNoEma";
import { leaveTeamOf } from "./registrationsOwn";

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
