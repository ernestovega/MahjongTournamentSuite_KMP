import { FieldValue } from "firebase-admin/firestore";

import { db } from "../firebase";
import { badRequest, conflict, notFound } from "../api/httpError";
import { bumpGlobalDataVersion, tableVersionKey, tournamentVersionUpdate } from "./dataVersionsService";
import { loadAccountsByEmaId } from "./playerAccountsService";
import { duringLeaveEmail, duringStayEmail, sendPlayerCountEmails, type PlayerCountEmailsResult, type PlayerCountRecipient } from "./playerCountEmails";
import { readFormerTeams, readWithdrawal, type FormerTeam } from "./playerWithdrawal";
import { organizationLanguage } from "./registrationEmails";
import { listStored, loadTournament } from "./registrationsService";
import { refreshTournamentStats } from "./statisticsStore";
import { isValidPlayerCount } from "./tournamentContentRules";
import { roundsLeftProblem, type DrawPlayer, type DrawTable } from "./tournamentDraw";
import { playerAppUrl } from "./playerCountChange";
import { getTournament, tournamentContentWrites, type Tournament } from "./tournamentsService";

/**
 * People who leave a tournament that already started (docs/player-count-change.md, "During the tournament"). Ernesto
 * (22-nov): the people who leave stay in the rankings, struck through, with 0 in the rounds they do not play; the
 * rounds left are drawn again without repeating the rivals of the rounds played; the head referee chooses whether the
 * rounds played by the people who leave still count, and, with teams, whether the points of a person who changes team
 * go to the team of each round or all to the new team.
 *
 * - The rounds before the first round with no table data stay as they were played. The rounds from it on are drawn
 *   again by the admin app (DrawTournamentScheduleUseCase.roundsLeft) and the server checks them with the meetings of
 *   the rounds played.
 * - The slots of the people who leave stay, with their person, and get `withdrawal`. Their registrations and accounts
 *   stay too: they played.
 * - With teams, the people who stay keep 4 per team: the organizer moves people between the teams that lost someone.
 *   A person who changes team keeps the team of before in `formerTeams`.
 * - Emails only when the organizer asks for them (Ernesto, 1-dic: the option exists and is offered): the players who
 *   stay get the rounds drawn again and their new team, the people who leave from which round and what happens to
 *   their results. Without them the organizer tells the room, and the apps show the new tables at once.
 */

export type ActiveSlot = { id: number; team: number };

export type WithdrawalPlan = {
  /** The slots that leave. */
  removedSlotIds: number[];
  /** The people who stay and change team: slot to its new team. */
  teamMoves: Map<number, number>;
};

export type PlanProblem = { problem: string; code: string };

/**
 * Checks the people who leave and the people of the new draw against the slots that still play. Pure, so a unit test
 * covers every rule: the people who leave are a multiple of 4 among the people who still play; the new draw has exactly
 * the people who stay, with their numbers; with teams every team of the new draw is a team of the tournament with 4
 * people.
 */
export function planWithdrawal(params: {
  active: ActiveSlot[];
  isTeams: boolean;
  newPlayers: DrawPlayer[];
  removedSlotIds: number[];
  teamIds: Set<number>;
}): WithdrawalPlan | PlanProblem {
  const activeIds = new Set(params.active.map((slot) => slot.id));
  const removed = [...new Set(params.removedSlotIds)];
  if (removed.length === 0 || removed.length !== params.removedSlotIds.length || removed.some((id) => !activeIds.has(id))) {
    return { problem: "A removed slot is unknown, twice, or already left", code: "BAD_REMOVED_SLOTS" };
  }
  const target = params.active.length - removed.length;
  if (!isValidPlayerCount(target)) return { problem: `Invalid number of players ${target}`, code: "BAD_PLAYER_COUNT" };
  if (params.newPlayers.length !== target) return { problem: `The draw needs the ${target} people who stay`, code: "BAD_DRAW" };
  const removedSet = new Set(removed);
  const newIds = new Set(params.newPlayers.map((player) => player.id));
  if (newIds.size !== target || params.active.some((slot) => !removedSet.has(slot.id) && !newIds.has(slot.id))) {
    return { problem: "The draw needs the people who stay, with their numbers", code: "BAD_DRAW" };
  }
  const teamMoves = new Map<number, number>();
  if (params.isTeams) {
    const teamOf = new Map(params.active.map((slot) => [slot.id, slot.team]));
    const members = new Map<number, number>();
    for (const player of params.newPlayers) {
      if (!params.teamIds.has(player.team)) return { problem: `Team ${player.team} is not a team of the tournament`, code: "BAD_DRAW" };
      members.set(player.team, (members.get(player.team) ?? 0) + 1);
      if (teamOf.get(player.id) !== player.team) teamMoves.set(player.id, player.team);
    }
    for (const [team, count] of members) {
      if (count !== 4) return { problem: `Team ${team} must have 4 players`, code: "PARTIAL_TEAM" };
    }
  }
  return { removedSlotIds: removed.sort((left, right) => left - right), teamMoves };
}

/** The first round with no table data: the round after the last one where a table has a hand, a total or is completed. */
export function firstRoundToDraw(tables: Array<{ roundId: number; hasProgress: boolean; isCompleted: boolean }>): number {
  return tables.filter((table) => table.hasProgress || table.isCompleted).reduce((max, table) => Math.max(max, table.roundId), 0) + 1;
}

/** The former teams of a person who changes team before [fromRound]: the team of now covers the rounds since the last change. */
export function formerTeamsAfterMove(formerTeams: FormerTeam[], team: number, fromRound: number): FormerTeam[] {
  const kept = formerTeams.filter((former) => former.untilRound < fromRound - 1);
  return [...kept, { team, untilRound: fromRound - 1 }];
}

export type WithdrawalResult = {
  tournament: Tournament;
  previousPlayers: number;
  fromRound: number;
  removed: Array<{ slotId: number; emaId: string | null; name: string }>;
  emails: PlayerCountEmailsResult;
};

const WRITES_PER_BATCH = 400;

type Op = { kind: "set"; ref: FirebaseFirestore.DocumentReference; data: Record<string, unknown> } | { kind: "delete"; ref: FirebaseFirestore.DocumentReference };

async function commitOps(ops: Op[]): Promise<void> {
  for (let start = 0; start < ops.length; start += WRITES_PER_BATCH) {
    const batch = db.batch();
    ops.slice(start, start + WRITES_PER_BATCH).forEach((op) => {
      if (op.kind === "set") batch.set(op.ref, op.data);
      else batch.delete(op.ref);
    });
    await batch.commit();
  }
}

/**
 * Writes the change. Refused for a tournament without its draw, a finished one, one that has not started (the change
 * before the first hand draws every round), when no round is left to draw, and when a round got data since the app read
 * the tables (`fromRound` is not the first round with no data). When a write fails, the old documents are written back.
 */
export async function withdrawPlayers(params: {
  tournamentId: string;
  numTries: number;
  fromRound: number;
  players: DrawPlayer[];
  tables: DrawTable[];
  removedSlotIds: number[];
  keepResults: boolean;
  teamPointsByRound: boolean;
  /** Emails to the people who stay and the people who leave. None when left out. */
  sendEmails?: boolean;
  uid: string | null;
}): Promise<WithdrawalResult> {
  const ref = db.collection("tournaments").doc(params.tournamentId);
  const snapshot = await ref.get();
  if (!snapshot.exists) throw notFound("Tournament not found");
  if (snapshot.get("drawPending") === true) throw conflict("The tournament has no draw yet", { code: "DRAW_PENDING" });
  if (snapshot.get("isCompleted") === true) throw conflict("The tournament is finished", { code: "TOURNAMENT_COMPLETED" });
  const isTeams = snapshot.get("isTeams") === true;
  const numRounds = Number(snapshot.get("numRounds") ?? 0);

  const [slotDocs, teamDocs, tableDocs] = await Promise.all([
    ref.collection("players").get(),
    ref.collection("teams").get(),
    ref.collection("tables").get(),
  ]);
  const tables = tableDocs.docs.map((doc) => ({
    doc,
    roundId: Number(doc.get("roundId")),
    tableId: Number(doc.get("tableId")),
    playerIds: ((doc.get("playerIds") as unknown[] | undefined) ?? []).map(Number),
    hasProgress: doc.get("hasProgress") === true,
    isCompleted: doc.get("isCompleted") === true,
  }));
  const fromRound = firstRoundToDraw(tables);
  if (fromRound === 1) throw conflict("The tournament has not started", { code: "TOURNAMENT_NOT_STARTED" });
  if (fromRound > numRounds) throw conflict("Every round has table data", { code: "NO_ROUNDS_LEFT" });
  if (fromRound !== params.fromRound) {
    throw conflict(`The first round to draw is ${fromRound}`, { code: "ROUND_STARTED", args: [String(fromRound)] });
  }

  const slotById = new Map(slotDocs.docs.map((doc) => [Number(doc.get("id") ?? doc.id), doc]));
  const active: ActiveSlot[] = [...slotById.entries()]
    .filter(([, doc]) => readWithdrawal(doc.get("withdrawal")) == null)
    .map(([id, doc]) => ({ id, team: isTeams ? Number(doc.get("team") ?? 0) : 0 }));
  const players = isTeams ? params.players : params.players.map((player) => ({ ...player, team: 0 }));
  const teamIds = new Set([
    ...teamDocs.docs.map((doc) => Number(doc.get("id") ?? doc.id)),
    ...[...slotById.values()].map((doc) => Number(doc.get("team") ?? 0)).filter((team) => team > 0),
  ]);
  const plan = planWithdrawal({ active, isTeams, newPlayers: players, removedSlotIds: params.removedSlotIds, teamIds });
  if ("problem" in plan) throw conflict(plan.problem, { code: plan.code });
  const played = tables.filter((table) => table.roundId < fromRound).map(({ roundId, tableId, playerIds }) => ({ roundId, tableId, playerIds }));
  const problem = roundsLeftProblem({ players, played, tables: params.tables, firstRound: fromRound, numRounds, isTeams });
  if (problem) throw badRequest("Invalid draw", { code: "BAD_DRAW", problem });

  const now = FieldValue.serverTimestamp();
  const ops: Op[] = [];
  const removedSet = new Set(plan.removedSlotIds);
  for (const slotId of plan.removedSlotIds) {
    const doc = slotById.get(slotId)!;
    ops.push({ kind: "set", ref: doc.ref, data: {
      ...doc.data(), withdrawal: { fromRound, keepsResults: params.keepResults }, updatedAt: now,
    } });
  }
  plan.teamMoves.forEach((team, slotId) => {
    if (removedSet.has(slotId)) return;
    const doc = slotById.get(slotId)!;
    const before = Number(doc.get("team") ?? 0);
    const formerTeams = formerTeamsAfterMove(readFormerTeams(doc.get("formerTeams")), before, fromRound);
    ops.push({ kind: "set", ref: doc.ref, data: {
      ...doc.data(), team, formerTeams, teamPointsToCurrent: !params.teamPointsByRound, updatedAt: now,
    } });
  });

  // The tables of the rounds left are new. A table that keeps its key raises its version, so an editor who has it
  // open gets a conflict instead of writing on the new one.
  const oldLeft = tables.filter((table) => table.roundId >= fromRound);
  const oldVersion = new Map(oldLeft.map((table) => [table.doc.id, Number(table.doc.get("version") ?? 0)]));
  const tableWrites = tournamentContentWrites(ref, { players: [], tables: params.tables, numRounds: 0, isTeams: false });
  const tableVersions: Record<string, number> = {};
  tableWrites.forEach((write) => {
    if (write.ref.parent.id !== "tables") return;
    const version = (oldVersion.get(write.ref.id) ?? -1) + 1;
    write.data.version = version;
    const [roundId, tableId] = write.ref.id.split("_").map(Number);
    if (version > 0) tableVersions[`dataVersions.tableVersions.${tableVersionKey(roundId, tableId)}`] = version;
  });
  tableWrites.forEach((write) => ops.push({ kind: "set", ref: write.ref, data: write.data }));
  const newTableKeys = new Set(params.tables.map((table) => `${table.roundId}_${table.tableId}`));
  const removedTables = oldLeft.filter((table) => !newTableKeys.has(table.doc.id)).map((table) => table.doc);

  const previousPlayers = active.length;
  const target = params.players.length;
  const removedPeople = plan.removedSlotIds.map((slotId) => {
    const doc = slotById.get(slotId);
    const emaId = typeof doc?.get("assignedEmaId") === "string" && doc.get("assignedEmaId") !== "" ? String(doc.get("assignedEmaId")) : null;
    return { slotId, emaId, name: String(doc?.get("name") ?? `Player ${slotId}`) };
  });

  try {
    await commitOps(ops);
    await Promise.all(removedTables.map((doc) => db.recursiveDelete(doc.ref)));
    await ref.collection("playerLog").add({
      kind: "playerCount", slotId: 0, previous: { numPlayers: previousPlayers }, next: { numPlayers: target, fromRound }, uid: params.uid, at: now,
    });
    await ref.update({
      numPlayers: target,
      numTries: params.numTries,
      ...tableVersions,
      ...tournamentVersionUpdate("players"),
      ...tournamentVersionUpdate("teams"),
      ...tournamentVersionUpdate("tables"),
      ...tournamentVersionUpdate("rounds"),
      // Tables of the rounds left were removed or got other players without a save, so the apps read every table again.
      ...tournamentVersionUpdate("draw"),
      updatedAt: now,
    });
  } catch (error) {
    await restore(ref, slotDocs.docs, oldLeft.map((table) => table.doc), ops).catch(() => undefined);
    throw error;
  }
  // The statistics of the rounds played follow the choice of the head referee.
  await refreshTournamentStats(params.tournamentId);
  await bumpGlobalDataVersion("tournaments");
  const tournament = await getTournament(params.tournamentId);
  if (tournament == null) throw conflict("The tournament disappeared", { code: "TOURNAMENT_GONE" });
  const emails = params.sendEmails === true
    ? await sendWithdrawalEmails({
      snapshot, tournament, fromRound, numRounds, keepResults: params.keepResults, slotById, teamDocs: teamDocs.docs,
      staying: active.filter((slot) => !removedSet.has(slot.id)).map((slot) => ({ slotId: slot.id, newTeam: plan.teamMoves.get(slot.id) ?? null })),
      removed: removedPeople,
    })
    : { sent: 0, noEmail: [], failed: [] };
  return { tournament, previousPlayers, fromRound, removed: removedPeople, emails };
}

/**
 * The emails of a change during the tournament, in the language of the registration or of the organization, with the
 * contact email as reply-to. A person without an address is listed so the organizer tells them.
 */
async function sendWithdrawalEmails(p: {
  snapshot: FirebaseFirestore.DocumentSnapshot;
  tournament: Tournament;
  fromRound: number;
  numRounds: number;
  keepResults: boolean;
  slotById: Map<number, FirebaseFirestore.QueryDocumentSnapshot>;
  teamDocs: FirebaseFirestore.QueryDocumentSnapshot[];
  staying: Array<{ slotId: number; newTeam: number | null }>;
  removed: Array<{ slotId: number; emaId: string | null }>;
}): Promise<PlayerCountEmailsResult> {
  const emaIdOf = (slotId: number) => {
    const value = p.slotById.get(slotId)?.get("assignedEmaId");
    return typeof value === "string" && value !== "" ? value : null;
  };
  const staying = p.staying.flatMap((person) => {
    const emaId = emaIdOf(person.slotId);
    return emaId == null ? [] : [{ ...person, emaId }];
  });
  const leaving = p.removed.flatMap((person) => (person.emaId == null ? [] : [{ slotId: person.slotId, emaId: person.emaId }]));
  const stored = p.snapshot.get("registration") != null ? await listStored(await loadTournament(p.tournament.id)) : [];
  const registrationByEma = new Map(stored.map((registration) => [registration.emaId, registration]));
  const accounts = await loadAccountsByEmaId([...staying, ...leaving].map((person) => person.emaId));
  const pendingEmail = (slotId: number) => {
    const value = p.slotById.get(slotId)?.get("email");
    return typeof value === "string" && value !== "" ? value : null;
  };
  const addressOf = (emaId: string, slotId: number) =>
    accounts.get(emaId)?.email ?? pendingEmail(slotId) ?? (registrationByEma.get(emaId)?.email || null);
  const organization = organizationLanguage(String(p.snapshot.get("hostCountry") ?? ""));
  const languageOf = (emaId: string) => registrationByEma.get(emaId)?.language ?? organization;
  const teamName = new Map(p.teamDocs.map((doc) => [Number(doc.get("id") ?? doc.id), String(doc.get("name") ?? "").trim()]));
  const nameOfTeam = (team: number) => teamName.get(team) || `${team}`;
  const contact = String(p.snapshot.get("contactEmail") ?? "").trim();
  const link = `${playerAppUrl()}/?tournament=${encodeURIComponent(p.tournament.id)}`;
  const recipients: PlayerCountRecipient[] = [
    ...staying.map((person) => ({
      emaId: person.emaId,
      to: addressOf(person.emaId, person.slotId),
      email: duringStayEmail(languageOf(person.emaId), {
        tournament: p.tournament.name, firstRound: p.fromRound, lastRound: p.numRounds, link,
        newTeam: person.newTeam == null ? null : nameOfTeam(person.newTeam),
      }),
    })),
    ...leaving.map((person) => ({
      emaId: person.emaId,
      to: addressOf(person.emaId, person.slotId),
      email: duringLeaveEmail(languageOf(person.emaId), { tournament: p.tournament.name, fromRound: p.fromRound, keepsResults: p.keepResults, contact }),
    })),
  ];
  return sendPlayerCountEmails(recipients, contact);
}

/** Writes the slots and the tables of the rounds left back, and deletes the new tables they did not have. Best effort. */
async function restore(
  ref: FirebaseFirestore.DocumentReference,
  slots: FirebaseFirestore.QueryDocumentSnapshot[],
  oldTables: FirebaseFirestore.QueryDocumentSnapshot[],
  newOps: Op[],
): Promise<void> {
  const oldPaths = new Set([...slots, ...oldTables].map((doc) => doc.ref.path));
  const ops: Op[] = [...slots, ...oldTables].map((doc) => ({ kind: "set", ref: doc.ref, data: doc.data() }));
  // The old tables of the rounds left had no data, so their hands are the empty ones of a new draw.
  const empty = oldTables.map((doc) => ({
    roundId: Number(doc.get("roundId")), tableId: Number(doc.get("tableId")), playerIds: (doc.get("playerIds") as number[]) ?? [],
  }));
  ops.push(...tournamentContentWrites(ref, { players: [], tables: empty, numRounds: 0, isTeams: false })
    .filter((write) => write.ref.parent.id === "hands")
    .map((write): Op => ({ kind: "set", ref: write.ref, data: write.data })));
  await commitOps(ops);
  const added = newOps.filter((op) => op.kind === "set" && op.ref.parent.id === "tables" && !oldPaths.has(op.ref.path));
  await Promise.all(added.map((op) => db.recursiveDelete(op.ref)));
}
