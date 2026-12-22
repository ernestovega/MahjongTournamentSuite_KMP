import "./useScriptTarget";
import { randomBytes } from "node:crypto";
import { existsSync, readFileSync } from "node:fs";

import { FieldValue } from "firebase-admin/firestore";

import { db, firebaseProjectId } from "../firebase";
import { ownershipAction } from "../services/emaIdOwnership";
import { globalVersionUpdate } from "../services/dataVersionsService";
import { isSelectableTimeZone, plannedRoundClocks } from "../services/matchTime";
import { roundCloseTasks, scheduleRoundCloses } from "../services/matchTimeTaskService";
import { handScoreTotals, tablePointsOf } from "../services/handScoring";
import { planOngoingRound } from "../services/ongoingRound";
import { EMA_PLAYER_REGISTRY_COLLECTION } from "../services/playersService";
import { drawProblem } from "../services/tournamentDraw";
import { deleteTournament } from "../services/tournamentsService";
import { EMPTY_PLACE, forgetOrganizations, saveOrganizationLogo, type OrganizationPlace } from "../services/organizationsService";
import { isValidPlayerCount, MIN_TOURNAMENT_PLAYERS } from "../services/tournamentContentRules";
import {
  randomTable,
  seededRng,
  shuffled,
  sumChanges,
  type Rng,
  type SeatNumbers,
  type SynthHand,
} from "../services/handSynthesis";
import { calculateTableSummary, defaultHand, HANDS_PER_TABLE, handsCopyUpdate } from "../services/tableManagerService";
import { runScript } from "./scriptRun";
import { REAL_ORGANIZATIONS, realLogoAsset } from "./realOrganizations";

/** The color of a real association that the seed writes, before seedRealOrganizations takes it from its logo. */
const REAL_ORGANIZATION_COLOR = "#B71C1C";

/**
 * Creates 10 test tournaments for edge cases and 1 ongoing tournament for the live features.
 *
 * Every tournament has a fixed id that starts with "test-". A new run deletes the old copy of the same id and
 * writes it again. The script never touches other tournaments.
 *
 * npm run seed:tournaments -- --target=<prod|staging|emulator> --set=<edge|production|testers> [--apply]
 * --target names the project (scriptTarget.ts) and is required, so a run never goes to production by default.
 * --set names the tournaments, and is required unless --only=<id>,<id> names them:
 * - edge: the test-* tournaments of the edge cases and the ongoing one (the instrumented UI and web tests use them),
 * - production: the tournaments that look like real events,
 * - testers: the tournaments where the testers play.
 * It previews by default. Add --apply to write.
 *
 * The tester tournaments (flag "testers" in the spec) are not part of the edge set, so the emulator seed stays the
 * same. They are ongoing for 6 days, with 3 rounds a day between 19:00 and 01:00 (Madrid). The upcoming ones start later and have no hands.
 */
const applyChanges = process.argv.includes("--apply");
const only = process.argv.find((arg) => arg.startsWith("--only="))?.split("=")[1]?.split(",");
const tournamentSet = process.argv.find((arg) => arg.startsWith("--set="))?.slice("--set=".length).trim();
if (only == null && tournamentSet !== "edge" && tournamentSet !== "production" && tournamentSet !== "testers") {
  throw new Error("Pass --set=edge, --set=production or --set=testers (or --only=<id>,<id>).");
}
const onlyTesters = tournamentSet === "testers";
const onlyProduction = tournamentSet === "production";

const PRODUCTION_PROJECT = "mahjong-tournament-suite";

const CREATED_BY_UID = "h0Hgasv0Y1VBOXDVnAoSq1X8RMQ2";
const TEST_EDITOR_UID = "RH9PioX5AvNDulLDVa2JX45SP7H3";

type Data = Record<string, unknown>;

// -- Specification ---------------------------------------------------------------------------

/**
 * A player slot. "ema" takes the next member of the shuffled EMA registry, "tail" takes the last one, "special" takes
 * a member whose name has letters outside ASCII, and "open" stays unassigned. Every assigned slot holds a registered
 * EMA player.
 */
type PlayerSpec = "ema" | "tail" | "special" | "open" | { emaId: string } | { fromCountry: string; orAny?: boolean };

type HandStyle =
  | "normal" | "draws" | "allDraws" | "penalties" | "tiePairs" | "tieTop3" | "tieBottom3"
  | "selfDraws" | "oneWinner" | "extreme";

type TableMode =
  | { kind: "empty" }
  | { kind: "seats"; seatCount?: 3 | 4 }
  | { kind: "full"; style?: HandStyle }
  | { kind: "fullOpen"; style?: HandStyle }
  | { kind: "partial"; done: number; extra?: "pendingHand" | "invalidHands" }
  | { kind: "totals"; manual?: boolean; badSum?: boolean }
  | { kind: "totalsInvalid" };

type Venue = { venueName: string; venueAddress: string; venueMapUrl: string };
type Agenda = { title: string; date: string; startTime: string };

type TournamentSpec = {
  id: string;
  name: string;
  shortName: string;
  /** The organizations that own the tournament, see SEED_ORGANIZATIONS. Without it, the test club. */
  organizerIds?: string[];
  startDate: string;
  endDate: string;
  hostCountry: string;
  hostCity: string;
  venue: Venue | null;
  contactEmail: string;
  isTeams: boolean;
  teamNames?: string[];
  numRounds: number;
  players: PlayerSpec[];
  countBestHands: boolean;
  countChickenHands: boolean;
  /** One entry for every round. Every round needs a date and a start time, as in the apps. */
  schedule: Array<{ date: string; startTime: string }>;
  agenda: Agenda[];
  mode: (round: number, table: number, tablesPerRound: number) => TableMode;
  members?: string[];
  /** Marks a tournament for the people who test the apps. It runs only with --testers or --only. */
  testers?: boolean;
  /** Marks a tournament with realistic data for production. It runs only with --production or --only. */
  production?: boolean;
  /** EMA ids that the random fill of "ema" slots must not use. */
  avoidEmaIds?: string[];
  /**
   * Tournaments whose stored players this one must not use, read at the run. Two tournaments at the same time take
   * place in different countries, with different players.
   */
  avoidPlayersOf?: string[];
  /** A tournament that this one replaces. The run with --apply deletes it. */
  replaces?: string;
  /**
   * The round that waits for the Play of the Timer. The seed moves the whole schedule so that this round starts at the
   * time of the run (services/ongoingRound.ts): the rounds before it are over and it has no clock.
   */
  readyRound?: number;
  /**
   * A tournament with open registrations, before its draw (docs/registrations.md): it has no player slots, tables or
   * teams. The players of the spec are the registered people, in the order of their registration: the first
   * [maxPlayers] get a place and the rest wait. The registrations have no email, so the seed never mails anyone.
   */
  registrations?: { maxPlayers: number | null; closesOn: string; slug: string };
  /** Match time settings. Without it, the tournament uses the defaults (120 minutes, the table stops). */
  match?: { durationMinutes: number; endMode: "STOP" | "FINISH_HAND"; extraMinutes: number; timeZone: string };
};

const ESKALERRIA: Venue = {
  venueName: "Eskalerria",
  venueAddress: "Calle Cipriano Sancho 36, Madrid",
  venueMapUrl: "https://www.google.com/maps/search/?api=1&query=Eskalerria%2C%20Calle%20Cipriano%20Sancho%2036%2C%20Madrid",
};

const DAY_TIMES = ["09:00", "11:20", "15:00", "17:20"];

function addDays(date: string, days: number): string {
  const value = new Date(`${date}T00:00:00Z`);
  value.setUTCDate(value.getUTCDate() + days);
  return value.toISOString().slice(0, 10);
}

const pad2 = (value: number): string => String(value).padStart(2, "0");

/** The date and the start time of a moment in the time zone of this computer, as the schedule stores them. */
function localSlot(at: Date): { date: string; startTime: string } {
  return {
    date: `${at.getFullYear()}-${pad2(at.getMonth() + 1)}-${pad2(at.getDate())}`,
    startTime: `${pad2(at.getHours())}:${pad2(at.getMinutes())}`,
  };
}

/**
 * The live tournament has round 4 running at the time of the seed run: it started 15 minutes ago. The apps allow
 * hands only while a round plays (120 minutes by default) and treat a table as finished after that. Rounds 1 to 3
 * start 160 minutes apart before it. Rounds 5 and 6 start two days later. Run the seed again to get a fresh window.
 * The emulators must use the time zone of this computer.
 */
const ROUND4_START = new Date(Date.now() - 15 * 60 * 1000);
const LIVE_PAST_ROUNDS = [3, 2, 1, 0].map((back) => localSlot(new Date(ROUND4_START.getTime() - back * 160 * 60 * 1000)));
const TODAY = LIVE_PAST_ROUNDS[0].date;

/** The time zone that every seeded tournament gets when its spec has none. The admin app offers it. */
const DEFAULT_ZONE = "Europe/Madrid";

/** The time zone of this computer. The seed writes round times in it. A zone that the admin app does not offer becomes the default. */
const LOCAL_ZONE = ((zone: string) => (isSelectableTimeZone(zone) ? zone : DEFAULT_ZONE))(Intl.DateTimeFormat().resolvedOptions().timeZone);

/**
 * The match time tournaments. Round 1 started 40 minutes before the seed run and a match lasts 30 minutes, so the
 * time is over. In the first tournament the players can still finish the hand for 120 minutes (extra time).
 * In the second tournament the tables stop, so the players cannot change them.
 */
const MATCH_OVER_START = localSlot(new Date(Date.now() - 40 * 60 * 1000));

/** Rounds are spread over the days. [perDay] rounds happen on one day. */
function spread(numRounds: number, startDate: string, perDay = DAY_TIMES.length, times = DAY_TIMES): Array<{ date: string; startTime: string }> {
  return Array.from({ length: numRounds }, (_, index) => ({
    date: addDays(startDate, Math.floor(index / perDay)),
    startTime: times[index % perDay % times.length],
  }));
}

function standardAgenda(start: string, end: string): Agenda[] {
  return [
    { title: "Registration and breakfast", date: start, startTime: "08:00" },
    { title: "Lunch", date: start, startTime: "13:20" },
    { title: "Awards ceremony", date: end, startTime: "18:00" },
  ];
}

/**
 * A list of slots that hold EMA members. The slots at [tailEvery] steps take a member from the end of the shuffled list.
 * The other slots keep the players that they had when these slots held guests.
 */
function emaPlayers(count: number, tailEvery: number): PlayerSpec[] {
  return Array.from({ length: count }, (_, index) => ((index + 1) % tailEvery === 0 ? "tail" as const : "ema" as const));
}

function cycle<T>(items: T[], index: number): T {
  return items[index % items.length];
}

/** The test club owns every test tournament that names no organizer. */
const TEST_CLUB_ID = "seed-org-test-club";

/**
 * The organizations (clubs and federations) that own the seeded tournaments. Their ids are fixed, so a new run updates
 * them. The color and the logo of a tournament are the ones of its main organizer.
 */
const SEED_ORGANIZATIONS: Array<{
  id: string; name: string; type: "CLUB" | "FEDERATION"; country: string; primaryColor: string;
  /** A PNG in firebase/functions/assets that the seed uploads as the logo. */
  logoAsset?: string;
  /** An address that does not load, to check how the screens look without the logo. */
  logoUrl?: string;
  /** The premises of the club, optional. */
  place?: OrganizationPlace;
}> = [
  { id: TEST_CLUB_ID, name: "Test Mahjong Club", type: "CLUB", country: "ES", primaryColor: "#02B16B" },
  { id: "seed-org-broken-logo", name: "Test Club With A Broken Logo", type: "CLUB", country: "ES", primaryColor: "#33691E", logoUrl: "https://invalid.example.test/logo.png" },
];

/**
 * The organizers of production tournaments that the seed does not write (the imported legacy ones, and the ones that
 * the seed must not write again). The production run gives them these organizers, so no tournament is left without
 * one. A missing tournament is skipped.
 */
const PRODUCTION_ORGANIZERS: Record<string, string[]> = {
  "legacy-madrid-2016": ["mahjong-madrid"],
  "legacy-madrid-2017": ["mahjong-madrid"],
  "legacy-madrid-2018": ["mahjong-madrid"],
  "legacy-madrid-2025": ["mahjong-madrid", "femj"],
  "madrid-spring-open-2027": ["mahjong-asturias"],
  "uppsala-mcr-open-2026": ["femj"],
};

/** Gives the stored tournaments of [PRODUCTION_ORGANIZERS] their organizers. */
async function seedProductionOrganizers(): Promise<void> {
  let changed = 0;
  for (const [id, organizerIds] of Object.entries(PRODUCTION_ORGANIZERS)) {
    const snapshot = await db.collection("tournaments").doc(id).get();
    if (!snapshot.exists) {
      console.log(`  ${id}: not stored, skipped`);
      continue;
    }
    const current = Array.isArray(snapshot.get("organizerIds")) ? (snapshot.get("organizerIds") as unknown[]).map(String) : [];
    const same = current.length === organizerIds.length && current.every((value, index) => value === organizerIds[index]);
    console.log(`  ${id} (${String(snapshot.get("name") ?? "")}): [${current.join(", ")}] -> [${organizerIds.join(", ")}]${same ? " (no change)" : ""}`);
    if (same || !applyChanges) continue;
    await snapshot.ref.update({ organizerIds, updatedAt: FieldValue.serverTimestamp() });
    changed += 1;
  }
  if (applyChanges && changed > 0) await db.collection("_meta").doc("dataVersions").set(globalVersionUpdate("tournaments"), { merge: true });
}

/**
 * Writes the organizations that the chosen tournaments use. The real associations (realOrganizations.ts) are written
 * only when they are missing, so the seed never undoes what an admin changed in them; seedRealOrganizations keeps them.
 */
async function seedOrganizations(ids: Set<string>): Promise<void> {
  for (const organization of REAL_ORGANIZATIONS.filter((item) => ids.has(item.id))) {
    const ref = db.doc(`organizations/${organization.id}`);
    if ((await ref.get()).exists) continue;
    console.log(`  organization ${organization.id} (${organization.name}), missing`);
    if (!applyChanges) continue;
    const asset = realLogoAsset(organization.id);
    const logo = existsSync(asset) ? await saveOrganizationLogo(organization.id, "image/png", readFileSync(asset).toString("base64")) : null;
    await ref.set({
      name: organization.name,
      type: organization.type,
      country: organization.country,
      primaryColor: organization.primaryColor ?? REAL_ORGANIZATION_COLOR,
      place: EMPTY_PLACE,
      website: organization.website,
      logoUrl: logo?.url ?? null,
      logoPath: logo?.path ?? null,
      logoHash: logo?.hash ?? null,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
  }
  for (const organization of SEED_ORGANIZATIONS.filter((item) => ids.has(item.id))) {
    console.log(`  organization ${organization.id} (${organization.name})`);
    if (!applyChanges) continue;
    const logo = organization.logoAsset != null
      ? await saveOrganizationLogo(organization.id, "image/png", readFileSync(`assets/${organization.logoAsset}`).toString("base64"))
      : null;
    await db.doc(`organizations/${organization.id}`).set({
      name: organization.name,
      type: organization.type,
      country: organization.country,
      primaryColor: organization.primaryColor,
      place: organization.place ?? EMPTY_PLACE,
      logoUrl: logo?.url ?? organization.logoUrl ?? null,
      logoPath: logo?.path ?? null,
      logoHash: logo?.hash ?? null,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
  }
  forgetOrganizations();
}

const TOURNAMENTS: TournamentSpec[] = [
  {
    id: "test-min-16",
    name: "Test - Minimum 16 players",
    shortName: "TEST MIN16",
    startDate: "2026-06-13", endDate: "2026-06-13",
    hostCountry: "ES", hostCity: "Madrid",
    venue: ESKALERRIA, contactEmail: "test-min@example.com",
    isTeams: false, numRounds: 1,
    players: Array.from({ length: 16 }, () => "ema" as const),
    countBestHands: true, countChickenHands: true,
    schedule: [{ date: "2026-06-13", startTime: "10:00" }],
    agenda: [{ title: "Only game", date: "2026-06-13", startTime: "10:00" }],
    mode: () => ({ kind: "full" }),
  },
  {
    id: "test-draws-penalties",
    name: "Test - Draws and penalties",
    shortName: "DRAWS-PEN",
    startDate: "2026-07-04", endDate: "2026-07-04",
    hostCountry: "ES", hostCity: "Barcelona",
    venue: { venueName: "Casal de Gràcia", venueAddress: "Plaça del Raspall 1, Barcelona", venueMapUrl: "" },
    contactEmail: "test-draws@example.com",
    isTeams: false, numRounds: 3,
    players: emaPlayers(16, 4),
    countBestHands: true, countChickenHands: true,
    schedule: spread(3, "2026-07-04"),
    agenda: standardAgenda("2026-07-04", "2026-07-04"),
    mode: (round, table) => ({ kind: "full", style: cycle<HandStyle>(["draws", "allDraws", "penalties", "normal"], round + table) }),
  },
  {
    id: "test-ties",
    name: "Test - Ties in tables and ranking",
    shortName: "TEST TIES",
    startDate: "2026-07-18", endDate: "2026-07-19",
    hostCountry: "ES", hostCity: "Sevilla",
    venue: ESKALERRIA, contactEmail: "test-ties@example.com",
    isTeams: false, numRounds: 4,
    players: emaPlayers(16, 2),
    countBestHands: true, countChickenHands: true,
    schedule: spread(4, "2026-07-18", 2),
    agenda: standardAgenda("2026-07-18", "2026-07-19"),
    // Round 1 has only tied tables, so the ranking starts fully tied.
    mode: (round, table) => (round === 1
      ? { kind: "full", style: "allDraws" }
      : { kind: "full", style: cycle<HandStyle>(["tiePairs", "tieTop3", "tieBottom3", "normal"], round + table) }),
  },
  {
    id: "test-special-names",
    name: "Test - Players with special names",
    shortName: "SPECIAL",
    startDate: "2026-08-01", endDate: "2026-08-02",
    hostCountry: "ES", hostCity: "Valencia",
    venue: ESKALERRIA, contactEmail: "test-special@example.com",
    isTeams: false, numRounds: 4,
    // Members with accents and other alphabets fill the first slots. Other members fill the rest.
    players: [...Array.from({ length: 12 }, () => "special" as const), ...emaPlayers(4, 1000)],
    countBestHands: true, countChickenHands: true,
    schedule: spread(4, "2026-08-01", 2),
    agenda: standardAgenda("2026-08-01", "2026-08-02"),
    mode: (round, table) => ({ kind: "full", style: cycle<HandStyle>(["normal", "selfDraws"], round + table) }),
  },
  {
    id: "test-teams-partial",
    name: "Test - Teams with missing players",
    shortName: "TEAMS-GAP",
    startDate: "2026-08-22", endDate: "2026-08-23",
    hostCountry: "ES", hostCity: "Madrid",
    venue: ESKALERRIA, contactEmail: "test-teams@example.com",
    isTeams: true,
    teamNames: [
      "Los Dragones de Madrid y Alrededores",
      "Equipo B",
      "日本チーム",
      "Ünïcödé Tèam",
      "Team 5",
      "The Last Standing Wind",
    ],
    numRounds: 4,
    // Team 1 is full, team 2 has one open slot, team 3 has two, team 4 has three, team 5 is empty, team 6 is full.
    players: [
      "ema", "ema", "ema", "ema",
      "ema", "ema", "ema", "open",
      "ema", "ema", "open", "open",
      "open", "open", "open", "ema",
      "open", "open", "open", "open",
      "tail", "ema",
      "tail", "ema",
    ],
    countBestHands: true, countChickenHands: true,
    schedule: spread(4, "2026-08-22", 3),
    agenda: standardAgenda("2026-08-22", "2026-08-23"),
    mode: (round, table) => (round === 2 && table === 1 ? { kind: "full", style: "oneWinner" } : { kind: "full" }),
  },
  {
    id: "test-totals-only",
    name: "Test - Tables with only totals",
    shortName: "TOTALS",
    startDate: "2026-09-05", endDate: "2026-09-06",
    hostCountry: "ES", hostCity: "Bilbao",
    venue: ESKALERRIA, contactEmail: "test-totals@example.com",
    isTeams: true, numRounds: 4,
    players: emaPlayers(16, 5),
    countBestHands: true, countChickenHands: true,
    schedule: spread(4, "2026-09-05", 2),
    agenda: standardAgenda("2026-09-05", "2026-09-06"),
    mode: (round, table) => {
      if (round === 1) return { kind: "totals" };
      if (round === 2) {
        return cycle<TableMode>([
          { kind: "totals", manual: true }, { kind: "totals", badSum: true }, { kind: "full" }, { kind: "totals" },
        ], table - 1);
      }
      return { kind: "full" };
    },
  },
  {
    id: "test-no-extras",
    name: "Test - Without best hands or chicken hands",
    shortName: "BARE",
    startDate: "2026-09-12", endDate: "2026-09-13",
    hostCountry: "ES", hostCity: "Valencia",
    venue: ESKALERRIA, contactEmail: "test-bare@example.com",
    isTeams: false, numRounds: 3,
    players: emaPlayers(20, 7),
    countBestHands: false, countChickenHands: false,
    schedule: spread(3, "2026-09-12", 2),
    agenda: [],
    mode: () => ({ kind: "full" }),
  },
  {
    id: "test-incomplete-states",
    name: "Test - Every incomplete table state",
    shortName: "INCOMPL",
    startDate: "2026-09-26", endDate: "2026-09-27",
    hostCountry: "ES", hostCity: "Zaragoza",
    venue: ESKALERRIA, contactEmail: "test-incomplete@example.com",
    isTeams: true, numRounds: 4,
    players: emaPlayers(16, 4),
    countBestHands: true, countChickenHands: true,
    schedule: spread(4, "2026-09-26", 2),
    agenda: standardAgenda("2026-09-26", "2026-09-27"),
    mode: (round, table) => {
      if (round === 1) return { kind: "full" };
      if (round === 2) {
        return cycle<TableMode>([
          { kind: "fullOpen" }, { kind: "partial", done: 9 }, { kind: "seats" }, { kind: "empty" },
        ], table - 1);
      }
      if (round === 3) {
        return cycle<TableMode>([
          { kind: "totalsInvalid" }, { kind: "partial", done: 6, extra: "invalidHands" },
          { kind: "seats", seatCount: 3 }, { kind: "partial", done: 0, extra: "pendingHand" },
        ], table - 1);
      }
      return { kind: "empty" };
    },
  },
  {
    id: "test-registration-open",
    name: "Test - Registered, not started",
    shortName: "UPCOMING",
    startDate: "2027-03-06", endDate: "2027-03-07",
    hostCountry: "ES", hostCity: "Madrid",
    venue: ESKALERRIA, contactEmail: "test-upcoming@example.com",
    isTeams: true, numRounds: 5,
    players: emaPlayers(28, 6),
    countBestHands: true, countChickenHands: true,
    schedule: spread(5, "2027-03-06", 4),
    agenda: standardAgenda("2027-03-06", "2027-03-07"),
    mode: () => ({ kind: "empty" }),
  },
  {
    id: "test-extremes",
    name: "Test - Extreme scores, penalties and a very long tournament name to check wrapping everywhere",
    shortName: "EXTREMES10",
    startDate: "2026-05-29", endDate: "2026-05-31",
    hostCountry: "ES", hostCity: "Santiago de Compostela",
    venue: {
      venueName: "Centro Sociocultural Ágora de la Ciudad Vieja",
      venueAddress: "Rúa do Franco 123, 2º piso, 15705 Santiago de Compostela, A Coruña, España",
      venueMapUrl: "https://www.google.com/maps/search/?api=1&query=Santiago%20de%20Compostela",
    },
    contactEmail: "test-extremes@example.com",
    isTeams: false, numRounds: 7,
    players: emaPlayers(32, 8),
    countBestHands: true, countChickenHands: true,
    schedule: [
      { date: "2026-05-29", startTime: "16:00" }, { date: "2026-05-29", startTime: "18:30" },
      { date: "2026-05-30", startTime: "09:00" }, { date: "2026-05-30", startTime: "11:20" },
      { date: "2026-05-30", startTime: "15:00" }, { date: "2026-05-30", startTime: "17:20" },
      { date: "2026-05-31", startTime: "09:00" },
    ],
    agenda: [
      { title: "Welcome dinner the day before the first round with a deliberately long agenda title", date: "2026-05-28", startTime: "21:00" },
      { title: "Registration", date: "2026-05-29", startTime: "15:00" },
      { title: "Lunch", date: "2026-05-30", startTime: "13:20" },
      { title: "Lunch", date: "2026-05-31", startTime: "13:20" },
      { title: "Awards ceremony and farewell party", date: "2026-05-31", startTime: "18:00" },
      { title: "Sightseeing the day after the event", date: "2026-06-01", startTime: "10:30" },
    ],
    mode: (round, table) => ({
      kind: "full",
      style: cycle<HandStyle>(["extreme", "oneWinner", "selfDraws", "penalties", "tiePairs", "draws", "extreme", "normal"], round + table),
    }),
  },
  {
    id: "test-large",
    name: "Test - Large team tournament",
    shortName: "LARGE",
    startDate: "2026-10-03", endDate: "2026-10-04",
    hostCountry: "ES", hostCity: "Madrid",
    venue: ESKALERRIA, contactEmail: "test-large@example.com",
    isTeams: true, numRounds: 3,
    players: emaPlayers(64, 8),
    countBestHands: true, countChickenHands: true,
    schedule: spread(3, "2026-10-03", 2),
    agenda: standardAgenda("2026-10-03", "2026-10-04"),
    // Sixteen tables per round. The last round is a mix of finished, running and empty tables.
    mode: (round, table) => {
      if (round < 3) return { kind: "full" };
      return cycle<TableMode>([{ kind: "full" }, { kind: "partial", done: 7 }, { kind: "seats" }, { kind: "empty" }], table - 1);
    },
  },
  {
    id: "test-match-extra-time",
    name: "Test - Match time over, extra time running",
    shortName: "EXTRA-TIME",
    startDate: MATCH_OVER_START.date, endDate: MATCH_OVER_START.date,
    hostCountry: "ES", hostCity: "Madrid",
    venue: ESKALERRIA, contactEmail: "test-extra@example.com",
    isTeams: false, numRounds: 1,
    players: Array.from({ length: 16 }, () => "ema" as const),
    countBestHands: true, countChickenHands: true,
    schedule: [MATCH_OVER_START],
    agenda: [{ title: "Only game", date: MATCH_OVER_START.date, startTime: MATCH_OVER_START.startTime }],
    // Table 1 has 7 hands, table 2 has seats and no hands, table 3 is empty, table 4 is finished.
    mode: (_round, table) => cycle<TableMode>([{ kind: "partial", done: 7 }, { kind: "seats" }, { kind: "empty" }, { kind: "full" }], table - 1),
    match: { durationMinutes: 30, endMode: "FINISH_HAND", extraMinutes: 120, timeZone: LOCAL_ZONE },
  },
  {
    id: "test-match-over",
    name: "Test - Match time over, tables stopped",
    shortName: "TIME-OVER",
    startDate: MATCH_OVER_START.date, endDate: MATCH_OVER_START.date,
    hostCountry: "ES", hostCity: "Madrid",
    venue: ESKALERRIA, contactEmail: "test-over@example.com",
    isTeams: false, numRounds: 1,
    players: Array.from({ length: 16 }, () => "ema" as const),
    countBestHands: true, countChickenHands: true,
    schedule: [MATCH_OVER_START],
    agenda: [{ title: "Only game", date: MATCH_OVER_START.date, startTime: MATCH_OVER_START.startTime }],
    mode: (_round, table) => cycle<TableMode>([{ kind: "partial", done: 7 }, { kind: "seats" }, { kind: "empty" }, { kind: "full" }], table - 1),
    match: { durationMinutes: 30, endMode: "STOP", extraMinutes: 15, timeZone: LOCAL_ZONE },
  },
  {
    id: "test-last-table",
    name: "Test - One table left, broken logo, chicken hands off",
    shortName: "LASTTABLE",
    startDate: "2026-10-10", endDate: "2026-10-10",
    hostCountry: "ES", hostCity: "Granada",
    venue: ESKALERRIA, contactEmail: "test-last@example.com",
    organizerIds: ["seed-org-broken-logo"],
    isTeams: false, numRounds: 3,
    players: emaPlayers(24, 6),
    countBestHands: true, countChickenHands: false,
    schedule: spread(3, "2026-10-10"),
    agenda: standardAgenda("2026-10-10", "2026-10-10"),
    // Only table 6 of round 3 has one hand left. Writing it completes the tournament.
    mode: (round, table) => (round === 3 && table === 6 ? { kind: "partial", done: 15 } : { kind: "full" }),
  },
  {
    id: "test-live-ongoing",
    name: "Test - Live ongoing tournament",
    shortName: "LIVE",
    startDate: TODAY, endDate: addDays(LIVE_PAST_ROUNDS[3].date, 2),
    hostCountry: "ES", hostCity: "Madrid",
    venue: ESKALERRIA, contactEmail: "test-live@example.com",
    isTeams: true,
    teamNames: ["Aces", "Bamboo", "Circles", "Dragons", "East Wind", "Flowers", "Green Dragon", "Honors", "Imperial", "Jade"],
    numRounds: 6,
    players: emaPlayers(40, 4),
    countBestHands: true, countChickenHands: true,
    schedule: [...LIVE_PAST_ROUNDS, ...spread(2, addDays(LIVE_PAST_ROUNDS[3].date, 2), 4)],
    agenda: standardAgenda(TODAY, addDays(LIVE_PAST_ROUNDS[3].date, 2)),
    members: [TEST_EDITOR_UID],
    mode: (round, table) => {
      if (round === 1) return { kind: "full" };
      if (round === 2) return table === 5 ? { kind: "totals" } : { kind: "full" };
      if (round === 3) return { kind: "full" };
      if (round === 4) {
        return cycle<TableMode>([
          { kind: "full" }, { kind: "full" }, { kind: "full" }, { kind: "full" },
          { kind: "partial", done: 11 }, { kind: "partial", done: 4 },
          { kind: "fullOpen" }, { kind: "seats" }, { kind: "empty" }, { kind: "empty" },
        ], table - 1);
      }
      return { kind: "empty" };
    },
  },
];

// -- Tester tournaments ----------------------------------------------------------------------

/**
 * The people who test the apps. Every tester has an account that owns the EMA id, so every slot with that EMA id
 * shows the account. The seed makes the accounts own their EMA id (`linkTesterAccounts`) and writes no link.
 */
const TESTER_ACCOUNTS: Record<string, string> = {
  "10990026": "takw7aMVudQWwoM4M20iG5argmr1", // Edgar
  "10990020": "UMpmHUF1kXNHwoQS7hFU2tMrWw63", // Edu
  "10990018": "4hHTIL9w9bV8slRrA8N1R50YM3N2", // Héctor
  "10990039": "h0Hgasv0Y1VBOXDVnAoSq1X8RMQ2", // Ernesto
  "10990043": "1w95GRW3sLhKtWsqayKmEyFUEMu1", // Raúl Ríos Navarro
  "10990051": "BUfTR8yc5PUtsb4cBseN91oOfg83", // Marcos San Antonio Serrano
  "10990133": "X4g8yg5moHVD21w1BtwlIFeE7E93", // Cintia Horcajo Jerez
  "10990053": "UsopfF4XXdMhhbr8hupygWKalRz2", // Víctor González Fuente (14-dic-2026)
  "10990056": "3WQimX0keGSdvnpYl8dcKJw6GsA2", // Virginia Polonio Baeyens, Player only (14-dic-2026)
};
const TESTER_EMA_IDS = Object.keys(TESTER_ACCOUNTS);

const TESTER_START = localSlot(new Date()).date;
const TESTER_END = addDays(TESTER_START, 5);

/** [emaPlayers] with the given slots (counted from 1) replaced by the testers. */
function withTesters(count: number, placement: Record<number, string>): PlayerSpec[] {
  return emaPlayers(count, 6).map((entry, index) => {
    const emaId = placement[index + 1];
    return emaId ? { emaId } : entry;
  });
}

/** Every round has two running tables and one table with seats. The other tables have no hands, so the testers can start them. */
function testerMode(_round: number, table: number): TableMode {
  if (table > 3) return { kind: "empty" };
  return cycle<TableMode>([{ kind: "partial", done: 4 }, { kind: "partial", done: 9 }, { kind: "seats" }], table - 1);
}

/**
 * Two players cannot meet twice in a tournament, so 24 players allow 5 rounds at most.
 * With teams, 24 players (6 teams) cannot play 5 rounds with teammates apart, so a teams tournament uses 28 players (7 teams).
 */
const TESTER_ROUNDS_PER_PART = 5;

/** The rounds follow the time of the venue (Madrid), so the match time rules apply. */
const TESTER_BASE = {
  testers: true,
  startDate: TESTER_START, endDate: TESTER_END,
  hostCountry: "ES", hostCity: "Madrid",
  venue: ESKALERRIA,
  countBestHands: true, countChickenHands: true,
  numRounds: TESTER_ROUNDS_PER_PART,
  schedule: [] as Array<{ date: string; startTime: string }>,
  match: { durationMinutes: 120, endMode: "FINISH_HAND" as const, extraMinutes: 15, timeZone: "Europe/Madrid" },
  agenda: standardAgenda(TESTER_START, TESTER_END),
  mode: (round: number, table: number): TableMode => testerMode(round, table),
};

/** An ongoing tournament in three parts. */
const ONGOING_TESTER_TOURNAMENTS: TournamentSpec[] = [
  {
    ...TESTER_BASE,
    id: "test-ongoing-individual-in",
    name: "Test - Ongoing individual, testers play",
    shortName: "IND-IN",
    contactEmail: "test-ind-in@example.com",
    isTeams: false,
    // Slots 1 to 4 have accounts. Slots 5, 6 and 12 have no account yet.
    players: withTesters(24, { 1: "10990026", 2: "10990020", 3: "10990018", 4: "10990039", 5: "10990043", 6: "10990133", 12: "10990051" }),
    avoidEmaIds: TESTER_EMA_IDS,
  },
  {
    ...TESTER_BASE,
    id: "test-ongoing-teams-in",
    name: "Test - Ongoing teams, testers play",
    shortName: "TEAMS-IN",
    contactEmail: "test-teams-in@example.com",
    isTeams: true,
    // Edgar and Edu share team 1. Héctor, Raúl, Ernesto, Marcos and Cintia sit in teams 2 to 4.
    players: withTesters(28, { 1: "10990026", 2: "10990020", 5: "10990018", 6: "10990043", 9: "10990039", 12: "10990051", 13: "10990133" }),
    avoidEmaIds: TESTER_EMA_IDS,
  },
  {
    ...TESTER_BASE,
    id: "test-ongoing-individual-out",
    name: "Test - Ongoing individual, testers not in it",
    shortName: "IND-OUT",
    contactEmail: "test-ind-out@example.com",
    isTeams: false,
    players: emaPlayers(24, 6),
    avoidEmaIds: TESTER_EMA_IDS,
  },
  {
    ...TESTER_BASE,
    id: "test-ongoing-teams-out",
    name: "Test - Ongoing teams, testers not in it",
    shortName: "TEAMS-OUT",
    contactEmail: "test-teams-out@example.com",
    isTeams: true,
    players: emaPlayers(28, 6),
    avoidEmaIds: TESTER_EMA_IDS,
  },
];

/**
 * Each ongoing tournament has 3 parts, one round a day. Part 1 plays at 19:00, part 2 at 21:00 and part 3 at 23:00.
 * A match lasts 120 minutes, so every part has a round playing in its time window.
 */
const TESTER_PARTS = 3;
const TESTER_TOURNAMENTS: TournamentSpec[] = [
  ...ONGOING_TESTER_TOURNAMENTS.flatMap((spec) => Array.from({ length: TESTER_PARTS }, (_, part): TournamentSpec => ({
    ...spec,
    id: `${spec.id}-${part + 1}`,
    name: `${spec.name} (${part + 1}/${TESTER_PARTS})`,
    shortName: `${spec.shortName} ${part + 1}`,
    contactEmail: spec.contactEmail?.replace("@", `-${part + 1}@`),
    numRounds: TESTER_ROUNDS_PER_PART,
    schedule: Array.from({ length: TESTER_ROUNDS_PER_PART }, (_, day) => ({
      date: addDays(TESTER_START, day),
      startTime: ["19:00", "21:00", "23:00"][part],
    })),
  }))),

  // Upcoming tournaments: no round started, no hands. Some have the testers and some do not.
  ...[
    { slug: "individual-in", name: "Test - Upcoming individual, testers play", short: "UP-IND-IN", start: "2026-11-14", teams: false, rounds: 5, testers: true },
    { slug: "teams-in", name: "Test - Upcoming teams, testers play", short: "UP-TEAMS-IN", start: "2026-11-28", teams: true, rounds: 5, testers: true },
    { slug: "individual-out", name: "Test - Upcoming individual, testers not in it", short: "UP-IND-OUT", start: "2026-12-12", teams: false, rounds: 4, testers: false },
    { slug: "teams-out", name: "Test - Upcoming teams, testers not in it", short: "UP-TEAMS-OUT", start: "2027-01-16", teams: true, rounds: 5, testers: false },
  ].map((item): TournamentSpec => ({
    id: `test-upcoming-${item.slug}`,
    name: item.name,
    shortName: item.short,
    startDate: item.start, endDate: addDays(item.start, 1),
    hostCountry: "ES", hostCity: "Madrid",
    venue: ESKALERRIA, contactEmail: `test-upcoming-${item.slug}@example.com`,
    isTeams: item.teams, numRounds: item.rounds,
    players: item.testers
      ? withTesters(item.teams ? 28 : 24, item.teams
        ? { 1: "10990026", 2: "10990020", 5: "10990018", 6: "10990043", 9: "10990039", 12: "10990051", 13: "10990133" }
        : { 1: "10990026", 2: "10990020", 3: "10990018", 4: "10990039", 5: "10990043", 6: "10990133", 12: "10990051" })
      : emaPlayers(item.teams ? 28 : 24, 6),
    countBestHands: true, countChickenHands: true,
    schedule: spread(item.rounds, item.start, 3),
    agenda: standardAgenda(item.start, addDays(item.start, 1)),
    mode: () => ({ kind: "empty" }),
    testers: true,
    avoidEmaIds: TESTER_EMA_IDS,
    match: { durationMinutes: 120, endMode: "FINISH_HAND", extraMinutes: 15, timeZone: "Europe/Madrid" },
  })),
];

// -- Production data -------------------------------------------------------------------------

/**
 * The tournaments that stay in production. They look like real events, with real EMA players, team names by country
 * and no "Test" in any text. The testers play in all of them but the Uppsala Open and the Barcelona Open.
 *
 * The ongoing series: three tournaments in a row, of 2 days each, that start on the day of the seed run, so they cover
 * 6 days. Each day has 7 rounds from 07:00 to 22:00 (Madrid), so the testers can play a round at any time of the day.
 * The testers play in all three, which never overlap. The rounds whose match time is over at the run are complete,
 * and the round in play at the run has its clock from its planned start and no hands, so the testers can play it.
 * The later rounds wait for Play in the Timer.
 */
const PROD_TIMES = ["09:00", "11:30", "14:00", "16:30"];
const SERIES_TIMES = ["07:00", "09:30", "12:00", "14:30", "17:00", "19:30", "22:00"];
const SERIES_DAYS = 2;
const SERIES_ROUNDS = SERIES_TIMES.length * SERIES_DAYS;
const SERIES_START = TESTER_START;
/** The match time of the series: 120 minutes and 15 to finish the hand. */
const SERIES_MATCH = { durationMinutes: 120, endMode: "FINISH_HAND" as const, extraMinutes: 15, timeZone: "Europe/Madrid" };

/** The first day of part [part] (0, 1, 2) of the series. */
const seriesStart = (part: number) => addDays(SERIES_START, part * SERIES_DAYS);
const seriesSchedule = (part: number) => spread(SERIES_ROUNDS, seriesStart(part), SERIES_TIMES.length, SERIES_TIMES);

/** True when the match time and the extra time of a round of the series are over at the run. The seed runs in Madrid. */
function seriesRoundIsOver(slot: { date: string; startTime: string }): boolean {
  const startMs = new Date(`${slot.date}T${slot.startTime}:00`).getTime();
  return startMs + (SERIES_MATCH.durationMinutes + SERIES_MATCH.extraMinutes) * 60_000 <= Date.now();
}

/** The rounds that are over are complete, with a few draws and penalties. The others have no hands. */
function seriesMode(part: number): TournamentSpec["mode"] {
  const schedule = seriesSchedule(part);
  return (round, table) => (seriesRoundIsOver(schedule[round - 1])
    ? { kind: "full", style: table % 17 === 0 ? "penalties" : table % 11 === 0 ? "draws" : "normal" }
    : { kind: "empty" });
}

function seriesAgenda(part: number): Agenda[] {
  return [
    { title: "Registration and welcome coffee", date: seriesStart(part), startTime: "06:30" },
    ...Array.from({ length: SERIES_DAYS }, (_, day) => [
      { title: "Lunch break", date: addDays(seriesStart(part), day), startTime: "14:05" },
      { title: "Dinner break", date: addDays(seriesStart(part), day), startTime: "21:35" },
    ]).flat(),
  ];
}

/** Slots (counted from 1) of the testers. Edgar and Edu share team 1. Héctor and Raúl share team 2. */
const PROD_TESTER_SLOTS: Record<number, string> = {
  1: "10990026", 2: "10990020", 5: "10990018", 6: "10990043", 9: "10990039", 12: "10990051", 13: "10990133",
};

/** Players from the given countries, in blocks, so teams come from one country. The testers are Spanish and take their slots. */
function playersByCountry(countries: Array<[string, number]>): PlayerSpec[] {
  const queue = countries.flatMap(([country, count]) => Array.from({ length: count }, () => ({ fromCountry: country })));
  return queue.map((pick, index) => {
    const emaId = PROD_TESTER_SLOTS[index + 1];
    return emaId ? { emaId } : pick;
  });
}

const ALCALA_TEAMS = [
  "Cervantes Mahjong", "Los Complutenses", "Dragones del Henares", "Club Alcalá Centro", "Viento de Levante", "Las Cigüeñas",
  "Mahjong Guadalajara", "Bambú de Torrejón", "Fichas de Coslada", "Tigres de Getafe", "Mahjong Toledo", "Los Ocho Vientos",
  "Grullas de Segovia", "Mahjong Cuenca",
  "Les Tuiles de Paris", "Mahjong Strasbourg", "Les Vents du Sud",
  "Mahjong Napoli", "I Venti di Firenze",
  "Mahjong Frankfurt", "Drachen Leipzig",
  "Mahjong Rotterdam",
  "Mahjong Lisboa", "Dragões do Porto",
];

const MADRID_OPEN_TEAMS = [
  // Spain: 24 teams
  "Dragones de Lavapiés", "Los Cuatro Vientos", "Mahjong Retiro", "Club Chamberí", "Tigres del Jarama", "Bambú Salamanca",
  "Fénix de Atocha", "Las Tejas Doradas", "Viento del Este", "Flor de Ciruelo", "Los Doce Dragones", "Mahjong Malasaña",
  "Grulla Blanca", "Club Mahjong Alcalá", "Perlas del Manzanares", "Los Siete Mares", "Gorriones de Vallecas", "Caballos de Jade",
  "Mahjong Barcelona Norte", "Mahjong Valencia Centro", "Club Sevilla Mahjong", "Linterna Roja", "Las Cuatro Estaciones", "Tortugas de Chueca",
  // France: 9 teams
  "Les Dragons de Paris", "Mahjong Lyon", "Les Quatre Vents", "Bambou Marseille", "Club Toulouse Mahjong", "Les Grues de Bordeaux",
  "Mahjong Lille", "Les Pivoines", "Tuiles de Nantes",
  // Italy, Germany, Netherlands, Poland, Sweden, Finland
  "Mahjong Roma", "I Draghi di Milano", "Torino Mahjong", "Bologna Bambù",
  "Mahjong Berlin", "Drachen Hamburg", "München Mahjong", "Köln Bambus",
  "Amsterdam Mahjong", "De Gouden Draken", "Utrecht Tegels",
  "Warszawa Mahjong", "Smoki Krakowa",
  "Stockholm Mahjong", "Göteborg Drakar",
  "Helsinki Mahjong", "Tampere Mahjong",
];

/**
 * The second ongoing tournament, at the same time as the Madrid Open: an individual MCR open in Uppsala (Sweden), with
 * players that the Madrid Open does not have and none of the testers, as two simultaneous tournaments would be. It
 * starts two days before the seed run and has one round a day for 8 days, so it covers the week. The rounds that
 * started before the run are complete and over. The last one that started by the planned times is empty and starts
 * at the time of the run, without a clock, as in the Madrid Open.
 */
const UPPSALA_START = addDays(localSlot(new Date()).date, -2);
const UPPSALA_TIME = "10:00";
const UPPSALA_ROUNDS = 8;
const UPPSALA_NOW_ROUND = localSlot(new Date()).startTime >= UPPSALA_TIME ? 3 : 2;
const NORRLANDS_NATION: Venue = {
  venueName: "Norrlands Nation",
  venueAddress: "Västra Ågatan 14, Uppsala",
  venueMapUrl: "https://www.google.com/maps/search/?api=1&query=Norrlands%20Nation%2C%20V%C3%A4stra%20%C3%85gatan%2014%2C%20Uppsala",
};

/** Players from the given countries, in that order. A country without free players left gives any free player. */
function playersFrom(countries: Array<[string, number]>): PlayerSpec[] {
  return countries.flatMap(([country, count]) => Array.from({ length: count }, () => ({ fromCountry: country, orAny: true })));
}

const PRODUCTION_TOURNAMENTS: TournamentSpec[] = [
  {
    id: "madrid-open-2026",
    name: "Madrid Mahjong Open 2026",
    shortName: "MMO 2026",
    organizerIds: ["mahjong-madrid", "femj"],
    startDate: seriesStart(0), endDate: addDays(seriesStart(0), SERIES_DAYS - 1),
    hostCountry: "ES", hostCity: "Madrid",
    venue: ESKALERRIA, contactEmail: "organizacion@madridmahjongopen.example",
    isTeams: true,
    teamNames: MADRID_OPEN_TEAMS,
    numRounds: SERIES_ROUNDS,
    // 96 Spanish players (24 teams) and 104 players from seven countries (26 teams).
    players: playersByCountry([["ESP", 96], ["FRA", 36], ["ITA", 16], ["GER", 16], ["NED", 12], ["POL", 8], ["SWE", 8], ["FIN", 8]]),
    countBestHands: true, countChickenHands: true,
    schedule: seriesSchedule(0),
    agenda: seriesAgenda(0),
    mode: seriesMode(0),
    match: SERIES_MATCH,
    testers: true, production: true,
    avoidEmaIds: TESTER_EMA_IDS,
    avoidPlayersOf: ["uppsala-mcr-open-2026"],
  },
  {
    id: "toledo-mcr-challenge-2026",
    name: "Toledo MCR Challenge 2026",
    shortName: "TMC 2026",
    organizerIds: ["femj"],
    startDate: seriesStart(1), endDate: addDays(seriesStart(1), SERIES_DAYS - 1),
    hostCountry: "ES", hostCity: "Toledo",
    venue: {
      venueName: "Palacio de Congresos El Greco",
      venueAddress: "Paseo de Recaredo 1, 45004 Toledo",
      venueMapUrl: "https://www.google.com/maps/search/?api=1&query=Palacio%20de%20Congresos%20El%20Greco%2C%20Toledo",
    },
    contactEmail: "info@toledomcrchallenge.example",
    isTeams: false,
    numRounds: SERIES_ROUNDS,
    // 64 players, mostly from Spain and Portugal.
    players: playersByCountry([["ESP", 40], ["POR", 8], ["FRA", 8], ["ITA", 8]]).map((entry) => (isCountryPick(entry) ? { ...entry, orAny: true } : entry)),
    countBestHands: true, countChickenHands: true,
    schedule: seriesSchedule(1),
    agenda: seriesAgenda(1),
    mode: seriesMode(1),
    match: SERIES_MATCH,
    testers: true, production: true,
    avoidEmaIds: TESTER_EMA_IDS,
    avoidPlayersOf: ["uppsala-mcr-open-2026"],
  },
  {
    id: "alcala-team-cup-2026",
    name: "Alcalá Mahjong Team Cup 2026",
    shortName: "AMTC 2026",
    organizerIds: ["mahjong-madrid"],
    startDate: seriesStart(2), endDate: addDays(seriesStart(2), SERIES_DAYS - 1),
    hostCountry: "ES", hostCity: "Alcalá de Henares",
    venue: {
      venueName: "Centro Sociocultural Gilitos",
      venueAddress: "Calle Nueva 2, 28801 Alcalá de Henares",
      venueMapUrl: "https://www.google.com/maps/search/?api=1&query=Alcal%C3%A1%20de%20Henares",
    },
    contactEmail: "equipos@alcalamahjong.example",
    isTeams: true,
    teamNames: ALCALA_TEAMS,
    numRounds: SERIES_ROUNDS,
    // 96 players (24 teams): Spanish teams first, then teams from other countries.
    players: playersByCountry([["ESP", 56], ["FRA", 12], ["ITA", 8], ["GER", 8], ["NED", 4], ["POR", 8]])
      .map((entry) => (isCountryPick(entry) ? { ...entry, orAny: true } : entry)),
    countBestHands: true, countChickenHands: true,
    schedule: seriesSchedule(2),
    agenda: seriesAgenda(2),
    mode: seriesMode(2),
    match: SERIES_MATCH,
    testers: true, production: true,
    avoidEmaIds: TESTER_EMA_IDS,
    avoidPlayersOf: ["uppsala-mcr-open-2026"],
  },
  {
    id: "barcelona-mahjong-open-2027",
    name: "Barcelona Mahjong Open 2027",
    shortName: "BMO 2027",
    organizerIds: ["femj"],
    startDate: "2027-01-23", endDate: "2027-01-24",
    hostCountry: "ES", hostCity: "Barcelona",
    venue: {
      venueName: "Centre Cívic Sagrada Família",
      venueAddress: "Carrer de Provença 480, 08025 Barcelona",
      venueMapUrl: "https://www.google.com/maps/search/?api=1&query=Centre%20C%C3%ADvic%20Sagrada%20Fam%C3%ADlia%2C%20Barcelona",
    },
    contactEmail: "inscripciones@barcelonamahjongopen.example",
    isTeams: false, numRounds: 7,
    // 41 people registered for 48 places, so the 7 testers can still take a place, and whoever comes next waits.
    players: playersFrom([["ESP", 25], ["FRA", 6], ["ITA", 4], ["GER", 2], ["NED", 2], ["POR", 2]]),
    registrations: { maxPlayers: 48, closesOn: "2027-01-10", slug: "bmo-2027" },
    countBestHands: true, countChickenHands: true,
    schedule: spread(7, "2027-01-23", 4, PROD_TIMES),
    agenda: [
      { title: "Registration and welcome coffee", date: "2027-01-23", startTime: "08:15" },
      { title: "Lunch break", date: "2027-01-23", startTime: "13:30" },
      { title: "Lunch break", date: "2027-01-24", startTime: "13:30" },
      { title: "Awards ceremony", date: "2027-01-24", startTime: "17:30" },
    ],
    mode: () => ({ kind: "empty" }),
    match: { durationMinutes: 120, endMode: "FINISH_HAND", extraMinutes: 15, timeZone: "Europe/Madrid" },
    production: true,
    avoidEmaIds: TESTER_EMA_IDS,
  },
  {
    id: "madrid-spring-open-2027",
    // Renamed in production on 17-nov-2026. The Asturias club organizes it.
    name: "Asturias Spring Open 2027",
    shortName: "MSO 2027",
    organizerIds: ["mahjong-asturias"],
    startDate: "2027-03-06", endDate: "2027-03-07",
    hostCountry: "ES", hostCity: "Madrid",
    venue: ESKALERRIA, contactEmail: "organizacion@madridspringopen.example",
    isTeams: false, numRounds: 7,
    players: playersByCountry([["ESP", 28], ["FRA", 8], ["ITA", 4], ["GER", 4], ["NED", 4]]),
    countBestHands: true, countChickenHands: true,
    schedule: spread(7, "2027-03-06", 4, PROD_TIMES),
    agenda: [
      { title: "Registration and welcome coffee", date: "2027-03-06", startTime: "08:00" },
      { title: "Lunch break", date: "2027-03-06", startTime: "13:30" },
      { title: "Lunch break", date: "2027-03-07", startTime: "13:30" },
      { title: "Awards ceremony", date: "2027-03-07", startTime: "17:30" },
    ],
    mode: () => ({ kind: "empty" }),
    match: { durationMinutes: 120, endMode: "FINISH_HAND", extraMinutes: 15, timeZone: "Europe/Madrid" },
    testers: true, production: true,
    avoidEmaIds: TESTER_EMA_IDS,
  },
  {
    id: "uppsala-mcr-open-2026",
    name: "Uppsala MCR Open 2026",
    shortName: "UMO 2026",
    startDate: UPPSALA_START, endDate: addDays(UPPSALA_START, UPPSALA_ROUNDS - 1),
    hostCountry: "SE", hostCity: "Uppsala",
    venue: NORRLANDS_NATION, contactEmail: "info@uppsalamcropen.example",
    organizerIds: ["femj"],
    isTeams: false, numRounds: UPPSALA_ROUNDS,
    // 64 players: Nordic first, then other countries.
    players: playersFrom([["SWE", 32], ["DEN", 8], ["FIN", 8], ["NOR", 4], ["GER", 4], ["NED", 4], ["POL", 4]]),
    countBestHands: true, countChickenHands: true,
    schedule: spread(UPPSALA_ROUNDS, UPPSALA_START, 1, [UPPSALA_TIME]),
    agenda: [
      { title: "Registration and welcome coffee", date: UPPSALA_START, startTime: "09:15" },
      { title: "Awards ceremony", date: addDays(UPPSALA_START, UPPSALA_ROUNDS - 1), startTime: "12:30" },
    ],
    mode: (round, table) => {
      if (round < UPPSALA_NOW_ROUND) return { kind: "full", style: table % 7 === 0 ? "draws" : "normal" };
      return { kind: "empty" };
    },
    readyRound: UPPSALA_NOW_ROUND,
    match: { durationMinutes: 120, endMode: "FINISH_HAND", extraMinutes: 15, timeZone: "Europe/Stockholm" },
    production: true,
    avoidEmaIds: TESTER_EMA_IDS,
    avoidPlayersOf: ["madrid-open-2026"],
    replaces: "spanish-team-cup-2027",
  },
];

// -- App Review demo -----------------------------------------------------------------------------

/**
 * Two tournaments for the screen recording that App Review asks for (docs/app-store/review-notes.txt), apart from the
 * real ones, so they can be deleted afterwards without touching anything else (cleanup:test-data --target=prod removes
 * them, as they are not in its keep list). They run only with --only, never with --set=production:
 * `npm run seed:tournaments -- --target=prod --only=segovia-mcr-open-2026,granada-mahjong-open-2027 --apply`.
 * - Segovia: started yesterday, 7 rounds a day like the series, so a whole day of hands, ranking and statistics, and a
 *   round in play.
 * - Granada: registrations open, 30 of 40 places taken, so the form to register can be shown.
 */
const DEMO_START = addDays(TESTER_START, -1);
const demoSchedule = spread(SERIES_ROUNDS, DEMO_START, SERIES_TIMES.length, SERIES_TIMES);

const DEMO_TOURNAMENTS: TournamentSpec[] = [
  {
    id: "segovia-mcr-open-2026",
    name: "Segovia MCR Open 2026",
    shortName: "SMO 2026",
    organizerIds: ["femj"],
    startDate: DEMO_START, endDate: addDays(DEMO_START, SERIES_DAYS - 1),
    hostCountry: "ES", hostCity: "Segovia",
    venue: {
      venueName: "Centro Cívico San José",
      venueAddress: "Calle Tejedores 2, 40004 Segovia",
      venueMapUrl: "https://www.google.com/maps/search/?api=1&query=Segovia",
    },
    contactEmail: "info@segoviamcropen.example",
    isTeams: false,
    numRounds: SERIES_ROUNDS,
    players: playersFrom([["ESP", 36], ["FRA", 8], ["ITA", 8], ["GER", 4], ["NED", 4], ["POR", 4]]),
    countBestHands: true, countChickenHands: true,
    schedule: demoSchedule,
    agenda: [
      { title: "Registration and welcome coffee", date: DEMO_START, startTime: "06:30" },
      { title: "Lunch break", date: DEMO_START, startTime: "14:05" },
      { title: "Lunch break", date: addDays(DEMO_START, 1), startTime: "14:05" },
    ],
    mode: (round, table) => (seriesRoundIsOver(demoSchedule[round - 1])
      ? { kind: "full", style: table % 11 === 0 ? "draws" : table % 7 === 0 ? "penalties" : "normal" }
      : { kind: "empty" }),
    match: SERIES_MATCH,
    production: true,
    avoidEmaIds: TESTER_EMA_IDS,
    avoidPlayersOf: ["madrid-open-2026"],
  },
  {
    id: "granada-mahjong-open-2027",
    name: "Granada Mahjong Open 2027",
    shortName: "GMO 2027",
    organizerIds: ["femj"],
    startDate: "2027-02-20", endDate: "2027-02-21",
    hostCountry: "ES", hostCity: "Granada",
    venue: {
      venueName: "Centro Cívico Zaidín",
      venueAddress: "Calle Andrés Segovia 60, 18007 Granada",
      venueMapUrl: "https://www.google.com/maps/search/?api=1&query=Granada",
    },
    contactEmail: "inscripciones@granadamahjongopen.example",
    isTeams: false, numRounds: 7,
    players: playersFrom([["ESP", 20], ["FRA", 4], ["ITA", 3], ["POR", 3]]),
    registrations: { maxPlayers: 40, closesOn: "2027-02-06", slug: "gmo-2027" },
    countBestHands: true, countChickenHands: true,
    schedule: spread(7, "2027-02-20", 4, PROD_TIMES),
    agenda: [
      { title: "Registration and welcome coffee", date: "2027-02-20", startTime: "08:15" },
      { title: "Lunch break", date: "2027-02-20", startTime: "13:30" },
      { title: "Awards ceremony", date: "2027-02-21", startTime: "17:30" },
    ],
    mode: () => ({ kind: "empty" }),
    match: { durationMinutes: 120, endMode: "FINISH_HAND", extraMinutes: 15, timeZone: "Europe/Madrid" },
    production: true,
    avoidEmaIds: TESTER_EMA_IDS,
  },
];
const DEMO_IDS = new Set(DEMO_TOURNAMENTS.map((spec) => spec.id));

// -- Text helpers ----------------------------------------------------------------------------

function hashText(value: string): number {
  let hash = 2166136261;
  for (let index = 0; index < value.length; index += 1) {
    hash ^= value.charCodeAt(index);
    hash = Math.imul(hash, 16777619);
  }
  return hash >>> 0;
}

/** A skill between 0.55 and 1.8 for a person. The same person has the same skill in every tournament. */
function strengthOf(key: string): number {
  return 0.55 + (hashText(key) % 1000) / 1000 * 1.25;
}

function titleCase(value: string): string {
  return value.toLowerCase().replace(/(^|[\s-])(\p{L})/gu, (_match, before: string, letter: string) => before + letter.toUpperCase());
}

// -- Hands -----------------------------------------------------------------------------------

const ZERO: SeatNumbers = [0, 0, 0, 0];
const pickInt = (rng: Rng, min: number, max: number) => min + Math.floor(rng() * (max - min + 1));

const draw = (penalties: SeatNumbers = ZERO): SynthHand => ({ winner: null, loser: null, score: 0, isChicken: false, penalties });

function win(rng: Rng, score: number, options: { self?: boolean; chicken?: boolean } = {}): SynthHand {
  const winner = pickInt(rng, 0, 3);
  let loser: number | null = null;
  if (!options.self) {
    loser = pickInt(rng, 0, 2);
    if (loser >= winner) loser += 1;
  }
  return { winner, loser, score, isChicken: options.chicken ?? false, penalties: ZERO };
}

function selfDrawBy(winner: number, score: number): SynthHand {
  return { winner, loser: null, score, isChicken: false, penalties: ZERO };
}

function styledHands(style: HandStyle, strength: SeatNumbers, rng: Rng): SynthHand[] {
  const base = randomTable(strength, rng);
  switch (style) {
    case "normal":
      return base;
    case "draws":
      return base.map((hand, index) => (index % 4 === 0 ? hand : draw(hand.penalties)));
    case "allDraws":
      return Array.from({ length: HANDS_PER_TABLE }, () => draw());
    case "penalties":
      return base.map((hand, index) => {
        if (index % 2 !== 0) return hand;
        const penalties: SeatNumbers = [...hand.penalties];
        penalties[pickInt(rng, 0, 3)] += -10 * pickInt(rng, 1, 4);
        return { ...hand, penalties };
      });
    case "selfDraws":
      return base.map((hand) => (hand.winner == null ? hand : { ...hand, loser: null }));
    case "oneWinner":
      return base.map((_hand, index) => {
        const loser = pickInt(rng, 1, 3);
        return index % 5 === 4
          ? { winner: 0, loser: null, score: pickInt(rng, 8, 30), isChicken: false, penalties: ZERO }
          : { winner: 0, loser, score: pickInt(rng, 8, 30), isChicken: false, penalties: ZERO };
      });
    case "tiePairs": {
      const score = pickInt(rng, 10, 30);
      return shuffled([selfDrawBy(0, score), selfDrawBy(1, score), ...Array.from({ length: 14 }, () => draw())], rng);
    }
    case "tieTop3": {
      const score = pickInt(rng, 10, 30);
      return shuffled([selfDrawBy(0, score), selfDrawBy(1, score), selfDrawBy(2, score), ...Array.from({ length: 13 }, () => draw())], rng);
    }
    case "tieBottom3": {
      const score = pickInt(rng, 10, 30);
      return shuffled([selfDrawBy(3, score), ...Array.from({ length: 15 }, () => draw())], rng);
    }
    case "extreme": {
      const fixed: SynthHand[] = [
        win(rng, 8), win(rng, 8, { self: true }),
        win(rng, 12, { chicken: true }), win(rng, 12, { chicken: true, self: true }),
        win(rng, 13),
        win(rng, 120, { self: true }), win(rng, 120),
        win(rng, 60), win(rng, 60), win(rng, 60),
        draw([-100, 0, 0, 0]),
        draw([-10, -20, -30, -40]),
        draw([0, 10, 0, 0]),
      ];
      return shuffled([...fixed, ...randomTable(strength, rng, HANDS_PER_TABLE - fixed.length)], rng);
    }
  }
}

/** A penalty of -20 or less is saved as two penalties, so the app reads the "a;b" format. */
function penaltyText(value: number, compound: boolean): string {
  if (value === 0) return "";
  if (compound && value <= -20) return `-10;${value + 10}`;
  return String(value);
}

function handDoc(handId: number, hand: SynthHand, seats: string[], compound: boolean): Data {
  return {
    handId,
    playerWinnerId: hand.winner == null ? "" : seats[hand.winner],
    playerLooserId: hand.loser == null ? "" : seats[hand.loser],
    handScore: hand.winner == null ? "0" : String(hand.score),
    isChickenHand: hand.isChicken,
    isDone: true,
    playerEastPenalty: penaltyText(hand.penalties[0], compound),
    playerSouthPenalty: penaltyText(hand.penalties[1], compound),
    playerWestPenalty: penaltyText(hand.penalties[2], compound),
    playerNorthPenalty: penaltyText(hand.penalties[3], compound),
  };
}

// -- Tables ----------------------------------------------------------------------------------

type BuiltTable = { id: string; table: Data; hands: Data[] };

function emptyTable(round: number, tableId: number, playerIds: number[]): Data {
  return {
    roundId: round, tableId, playerIds,
    playerEastId: "", playerSouthId: "", playerWestId: "", playerNorthId: "",
    playerEastScore: "", playerSouthScore: "", playerWestScore: "", playerNorthScore: "",
    playerEastPoints: "", playerSouthPoints: "", playerWestPoints: "", playerNorthPoints: "",
    manualPlayerEastScore: "", manualPlayerSouthScore: "", manualPlayerWestScore: "", manualPlayerNorthScore: "",
    isCompleted: false,
    useTotalsOnly: false,
  };
}

function withScores(table: Data, scores: string[]): Data {
  const merged = {
    ...table,
    playerEastScore: scores[0], playerSouthScore: scores[1], playerWestScore: scores[2], playerNorthScore: scores[3],
  };
  return { ...merged, ...tablePointsOf(merged) };
}

function buildTable(params: {
  round: number;
  tableId: number;
  playerIds: number[];
  mode: TableMode;
  rng: Rng;
  strengthOf: (playerId: number) => number;
}): BuiltTable {
  const { round, tableId, playerIds, mode, rng } = params;
  const id = `${round}_${tableId}`;
  let table = emptyTable(round, tableId, playerIds);
  let hands: Data[] = Array.from({ length: HANDS_PER_TABLE }, (_, index) => ({ ...defaultHand(index + 1) }));
  let version = 0;

  if (mode.kind === "empty") {
    return { id, table: { ...table, ...calculateTableSummary(table, hands), version }, hands };
  }

  const seatIds = shuffled(playerIds.map(String), rng);
  const strength = seatIds.map((seat) => params.strengthOf(Number(seat))) as SeatNumbers;
  const seatCount = mode.kind === "seats" ? mode.seatCount ?? 4 : 4;
  const shownSeats = seatIds.map((seat, index) => (index < seatCount ? seat : ""));
  table = {
    ...table,
    playerEastId: shownSeats[0], playerSouthId: shownSeats[1], playerWestId: shownSeats[2], playerNorthId: shownSeats[3],
  };

  if (mode.kind === "seats") {
    version = 1;
  } else if (mode.kind === "full" || mode.kind === "fullOpen") {
    const style = mode.style ?? "normal";
    const synth = styledHands(style, strength, rng);
    hands = synth.map((hand, index) => handDoc(index + 1, hand, seatIds, style === "penalties"));
    const isCompleted = mode.kind === "full";
    table = { ...table, isCompleted };
    const totals = handScoreTotals(table, hands);
    table = withScores(table, totals == null ? ["", "", "", ""] : totals.map(String));
    version = isCompleted ? 1 : 3;
  } else if (mode.kind === "partial") {
    const synth = randomTable(strength, rng, HANDS_PER_TABLE);
    for (let index = 0; index < mode.done; index += 1) hands[index] = handDoc(index + 1, synth[index], seatIds, false);
    if (mode.extra === "pendingHand") {
      // The winner is chosen, but the score is not typed yet.
      hands[mode.done] = { ...defaultHand(mode.done + 1), playerWinnerId: seatIds[pickInt(rng, 0, 3)] };
    } else if (mode.extra === "invalidHands") {
      // A chicken hand above the chicken limit, and a hand with a discarder and no winner. Neither one counts.
      hands[mode.done] = {
        ...defaultHand(mode.done + 1), playerWinnerId: seatIds[0], playerLooserId: seatIds[1],
        handScore: "13", isChickenHand: true, isDone: true,
      };
      hands[mode.done + 1] = { ...defaultHand(mode.done + 2), playerLooserId: seatIds[2], isDone: true };
    }
    const totals = handScoreTotals(table, hands);
    table = withScores(table, totals == null ? ["", "", "", ""] : totals.map(String));
    version = Math.max(1, mode.done);
  } else if (mode.kind === "totals") {
    // Typed totals add up to 0 unless the mode asks for a bad sum. A penalty would break the sum, so the hands of a
    // totals table carry none.
    const hands = randomTable(strength, rng, HANDS_PER_TABLE).map((hand) => ({ ...hand, penalties: [0, 0, 0, 0] as SeatNumbers }));
    const scores = sumChanges(hands).map(String);
    if (mode.badSum) scores[0] = String(Number(scores[0]) + 7);
    table = {
      ...table,
      useTotalsOnly: true,
      isCompleted: true,
      ...(mode.manual ? {
        manualPlayerEastScore: scores[0], manualPlayerSouthScore: scores[1],
        manualPlayerWestScore: scores[2], manualPlayerNorthScore: scores[3],
      } : {}),
    };
    table = withScores(table, scores);
    version = 1;
  } else {
    // Totals mode with only three valid scores: the table is incomplete.
    table = {
      ...table,
      useTotalsOnly: true,
      manualPlayerEastScore: "120", manualPlayerSouthScore: "-40", manualPlayerWestScore: "-80", manualPlayerNorthScore: "",
    };
    table = { ...table, ...tablePointsOf(table) };
    version = 1;
  }

  const summary = calculateTableSummary(table, hands);
  return { id, table: { ...table, ...summary, version }, hands };
}

// -- Seating ---------------------------------------------------------------------------------

/**
 * Builds the schedule. No two players sit together twice. In a teams tournament, teammates never share a table.
 * It throws when the round count is too high for that, so a test tournament never has repeat opponents
 * and a teams tournament never seats teammates together.
 */
function seatingFor(
  numPlayers: number,
  numRounds: number,
  teamOf: (playerId: number) => number | null,
  rng: Rng,
): number[][][] {
  const isTeams = teamOf(1) != null;
  // Without teams mode the team number has no meaning, so the first pass is the only one.
  for (let attempt = 0; attempt < (isTeams ? 20000 : 300); attempt += 1) {
    const rounds = tryNoRepeatSeating(numPlayers, numRounds, teamOf, rng);
    if (rounds != null) return rounds;
  }
  throw new Error(`No schedule found for ${numPlayers} players and ${numRounds} rounds${isTeams ? " with teammates apart" : ""}`);
}

function tryNoRepeatSeating(
  numPlayers: number,
  numRounds: number,
  teamOf: (playerId: number) => number | null,
  rng: Rng,
): number[][][] | null {
  const met = new Set<string>();
  const key = (a: number, b: number) => (a < b ? `${a}-${b}` : `${b}-${a}`);
  const canSit = (a: number, b: number) => {
    const team = teamOf(a);
    return !met.has(key(a, b)) && (team == null || team !== teamOf(b));
  };
  const rounds: number[][][] = [];
  for (let round = 0; round < numRounds; round += 1) {
    let groups: number[][] | null = null;
    // Depth-first search with a step limit, so a dead end does not run for long.
    let steps = 0;
    const search = (left: number[], done: number[][]): number[][] | null => {
      if (left.length === 0) return done;
      if ((steps += 1) > 300000) return null;
      const [first, ...others] = left;
      const options = shuffled(others.filter((other) => canSit(first, other)), rng);
      for (let i = 0; i < options.length; i += 1) {
        for (let j = i + 1; j < options.length; j += 1) {
          if (!canSit(options[i], options[j])) continue;
          for (let k = j + 1; k < options.length; k += 1) {
            if (!canSit(options[i], options[k]) || !canSit(options[j], options[k])) continue;
            const group = [first, options[i], options[j], options[k]];
            const rest = left.filter((id) => !group.includes(id));
            const found = search(rest, [...done, group]);
            if (found != null) return found;
          }
        }
      }
      return null;
    };
    groups = search(shuffled(Array.from({ length: numPlayers }, (_, index) => index + 1), rng), []);
    if (groups == null) return null;
    groups.forEach((group) => {
      for (let a = 0; a < 4; a += 1) {
        for (let b = a + 1; b < 4; b += 1) met.add(key(group[a], group[b]));
      }
    });
    rounds.push(shuffled(groups, rng).map((group) => group.sort((x, y) => x - y)));
  }
  return rounds;
}

// -- Build one tournament --------------------------------------------------------------------

function isFixedEma(entry: PlayerSpec): entry is { emaId: string } {
  return typeof entry === "object" && "emaId" in entry;
}

function isCountryPick(entry: PlayerSpec): entry is { fromCountry: string; orAny?: boolean } {
  return typeof entry === "object" && "fromCountry" in entry;
}

type Registry = Array<{ id: string; firstName: string; lastName: string; country: string }>;

type Write = { path: string; data: Data };
type BuiltTournament = {
  id: string;
  writes: Write[];
  tournament: Data;
  summary: { tables: Record<string, number>; players: number; ema: number; open: number; completed: boolean };
};

function buildTournament(spec: TournamentSpec, registry: Registry, avoidStored: Set<string> = new Set()): BuiltTournament {
  if (spec.registrations != null) return buildRegistrationTournament(spec, registry, avoidStored);
  const rng = seededRng(hashText(spec.id));
  const numPlayers = spec.players.length;
  if (numPlayers % 4 !== 0) throw new Error(`${spec.id}: players must be a multiple of 4`);
  const root = `tournaments/${spec.id}`;
  const stamp = () => ({ createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp() });
  const writes: Write[] = [];

  const avoid = new Set([...(spec.avoidEmaIds ?? []), ...avoidStored]);
  const pool = shuffled(registry.filter((member) => !avoid.has(member.id)), rng);
  const strengthKeys = new Map<number, string>();
  let ema = 0;
  let open = 0;
  spec.players.forEach((entry, index) => {
    const playerId = index + 1;
    const team = spec.isTeams ? Math.ceil(playerId / 4) : 0;
    let data: Data;
    if (entry === "ema" || entry === "tail" || entry === "special" || isFixedEma(entry) || isCountryPick(entry)) {
      let member: Registry[number] | undefined;
      if (entry === "ema") member = pool.shift();
      else if (entry === "tail") member = pool.pop();
      else if (entry === "special") {
        const found = pool.findIndex((candidate) => /[^\x00-\x7F]/.test(`${candidate.firstName}${candidate.lastName}`));
        member = found >= 0 ? pool.splice(found, 1)[0] : pool.shift();
      } else if (isFixedEma(entry)) member = registry.find((candidate) => candidate.id === entry.emaId);
      else {
        const found = pool.findIndex((candidate) => candidate.country === entry.fromCountry);
        member = found >= 0 ? pool.splice(found, 1)[0] : entry.orAny === true ? pool.shift() : undefined;
      }
      if (!member) throw new Error(`${spec.id}: no EMA player for slot ${playerId}`);
      ema += 1;
      strengthKeys.set(playerId, member.id);
      const name = `${titleCase(member.firstName)} ${member.lastName}`;
      data = { name, team, country: member.country, assignedEmaId: member.id, assignedCountry: member.country };
      // The tester tournaments hold the pending email that an import writes, so the testers can try "Invite". The
      // production seed never writes one, because an invitation would create a real account for a made-up address.
      if (spec.testers === true && spec.production !== true) data.email = `ema-${member.id}@seed.example.test`;
      writes.push({ path: `${root}/emaPlayerAssignments/${member.id}`, data: { playerId, updatedAt: FieldValue.serverTimestamp() } });
    } else if (entry === "open") {
      open += 1;
      strengthKeys.set(playerId, `open-${spec.id}-${playerId}`);
      data = { name: `Player ${playerId}`, team, country: "", assignedCountry: "" };
    } else {
      throw new Error(`${spec.id}: unknown player slot ${JSON.stringify(entry)}`);
    }
    writes.push({ path: `${root}/players/${playerId}`, data: { id: playerId, ...data, ...stamp() } });
  });

  if (spec.isTeams) {
    const teamCount = numPlayers / 4;
    for (let team = 1; team <= teamCount; team += 1) {
      writes.push({
        path: `${root}/teams/${team}`,
        data: {
          id: team,
          name: spec.teamNames?.[team - 1] ?? `Team ${team}`,
          ...stamp(),
        },
      });
    }
  }

  for (let round = 1; round <= spec.numRounds; round += 1) {
    writes.push({ path: `${root}/rounds/${round}`, data: { roundId: round, ...stamp() } });
  }

  const seating = seatingFor(numPlayers, spec.numRounds, (id) => (spec.isTeams ? Math.ceil(id / 4) : null), rng);
  const tablesPerRound = numPlayers / 4;
  const problem = drawProblem(
    Array.from({ length: numPlayers }, (_, index) => ({ id: index + 1, team: Math.ceil((index + 1) / 4) })),
    seating.flatMap((tables, roundIndex) => tables.map((playerIds, tableIndex) => ({ roundId: roundIndex + 1, tableId: tableIndex + 1, playerIds }))),
    spec.numRounds, tablesPerRound, spec.isTeams,
  );
  if (problem) throw new Error(`${spec.id}: ${problem}`);
  const kinds: Record<string, number> = {};
  const tableVersions: Record<string, number> = {};
  let progress = 0;
  const roundsWithHands = new Set<number>();
  let allCompleted = true;
  let maxVersion = 0;
  seating.forEach((tables, roundIndex) => {
    tables.forEach((playerIds, tableIndex) => {
      const mode = spec.mode(roundIndex + 1, tableIndex + 1, tablesPerRound);
      const built = buildTable({
        round: roundIndex + 1, tableId: tableIndex + 1, playerIds, mode, rng,
        strengthOf: (playerId) => strengthOf(strengthKeys.get(playerId) ?? String(playerId)),
      });
      const status = String(built.table.completionStatus);
      kinds[`${mode.kind}:${status}`] = (kinds[`${mode.kind}:${status}`] ?? 0) + 1;
      if (built.table.hasProgress) {
        progress += 1;
        roundsWithHands.add(roundIndex + 1);
      }
      if (!built.table.isCompleted) allCompleted = false;
      tableVersions[built.id] = Number(built.table.version);
      maxVersion += Number(built.table.version);
      writes.push({ path: `${root}/tables/${built.id}`, data: { ...built.table, ...handsCopyUpdate(Number(built.table.version), built.hands), ...stamp() } });
      built.hands.forEach((hand) => {
        writes.push({ path: `${root}/tables/${built.id}/hands/${hand.handId}`, data: { ...hand, ...stamp() } });
      });
    });
  });

  (spec.members ?? []).forEach((uid) => {
    writes.push({ path: `${root}/members/${uid}`, data: { uid, ...stamp() } });
  });

  const version = (revision: number) => ({ revision, changedAt: revision > 0 ? FieldValue.serverTimestamp() : null });
  const tournament: Data = {
    name: spec.name,
    shortName: spec.shortName,
    organizerIds: spec.organizerIds ?? [TEST_CLUB_ID],
    eventStartDate: spec.startDate,
    eventEndDate: spec.endDate,
    hostCountry: spec.hostCountry,
    hostCity: spec.hostCity,
    venueName: spec.venue?.venueName ?? "",
    venueAddress: spec.venue?.venueAddress ?? "",
    venueMapUrl: spec.venue?.venueMapUrl ?? "",
    contactEmail: spec.contactEmail,
    isTeams: spec.isTeams,
    countBestHands: spec.countBestHands,
    countChickenHands: spec.countChickenHands,
    // The test tournaments that count the best hands also show the best table and hand scores.
    countBestTableScores: spec.countBestHands,
    countBestHandScores: spec.countBestHands,
    ...(spec.match ? {
      matchDurationMinutes: spec.match.durationMinutes,
      matchEndMode: spec.match.endMode,
      matchExtraMinutes: spec.match.extraMinutes,
    } : {}),
    timeZone: spec.match?.timeZone ?? DEFAULT_ZONE,
    numPlayers,
    numRounds: spec.numRounds,
    roundSchedules: spec.schedule.map((entry, index) => ({
      roundId: index + 1, date: entry.date, startTime: entry.startTime,
    })),
    agendaItems: spec.agenda,
    numTries: 200 + Math.floor(rng() * 5000),
    isCompleted: allCompleted,
    tablesWithProgress: progress,
    createdByUid: CREATED_BY_UID,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
    dataVersions: {
      members: version(spec.members?.length ? 1 : 0),
      players: version(1),
      teams: version(spec.isTeams ? 1 : 0),
      rounds: version(1),
      tables: version(1 + maxVersion),
      tableVersions,
    },
  };
  const plan = spec.readyRound != null ? planOngoingRound(tournament, roundsWithHands, Date.now()) : null;
  if (plan != null) {
    if (plan.roundId !== spec.readyRound) throw new Error(`${spec.id}: round ${plan.roundId} would wait for Play instead of ${spec.readyRound}`);
    Object.assign(tournament, {
      roundSchedules: plan.roundSchedules,
      agendaItems: plan.agendaItems,
      eventStartDate: plan.eventStartDate,
      eventEndDate: plan.eventEndDate,
    });
  }
  // The rounds whose planned start is past were started by the Timer at that time, so they are in play or over. The
  // ready round has none: the plan gives the earlier rounds clocks that are over.
  const clocks = plan?.clocks ?? plannedRoundClocks(tournament, Date.now());
  if (clocks.size > 0) tournament.roundClocks = Object.fromEntries([...clocks].map(([roundId, clock]) => [String(roundId), clock]));
  return { id: spec.id, writes, tournament, summary: { tables: kinds, players: numPlayers, ema, open, completed: allCompleted } };
}

/** The member of the registry for a slot of the spec, taken out of [pool]. */
function pickMember(spec: TournamentSpec, entry: PlayerSpec, slot: number, registry: Registry, pool: Registry): Registry[number] {
  let member: Registry[number] | undefined;
  if (entry === "ema") member = pool.shift();
  else if (entry === "tail") member = pool.pop();
  else if (isFixedEma(entry)) member = registry.find((candidate) => candidate.id === entry.emaId);
  else if (isCountryPick(entry)) {
    const found = pool.findIndex((candidate) => candidate.country === entry.fromCountry);
    member = found >= 0 ? pool.splice(found, 1)[0] : entry.orAny === true ? pool.shift() : undefined;
  }
  if (!member) throw new Error(`${spec.id}: no EMA player for slot ${slot}`);
  return member;
}

/**
 * A tournament with open registrations and no draw, as the admin app creates it (tournamentsService.createTournament
 * with `registration`): the rounds and the schedule, no slots, tables or teams. Each player of the spec is a
 * registration, a few days apart, the latest a day before the run. The public link has its slug document.
 */
function buildRegistrationTournament(spec: TournamentSpec, registry: Registry, avoidStored: Set<string>): BuiltTournament {
  const settings = spec.registrations!;
  const rng = seededRng(hashText(spec.id));
  const root = `tournaments/${spec.id}`;
  const stamp = () => ({ createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp() });
  const writes: Write[] = [];
  const avoid = new Set([...(spec.avoidEmaIds ?? []), ...avoidStored]);
  const pool = shuffled(registry.filter((member) => !avoid.has(member.id)), rng);
  const count = spec.players.length;
  const lastMs = Date.now() - 24 * 60 * 60 * 1000;
  let confirmed = 0;
  let waiting = 0;
  spec.players.forEach((entry, index) => {
    const member = pickMember(spec, entry, index + 1, registry, pool);
    const place = settings.maxPlayers == null || index < settings.maxPlayers;
    if (place) confirmed += 1; else waiting += 1;
    // About 6 hours apart, with some noise, so the list has a believable order.
    const order = Math.round(lastMs - (count - 1 - index) * 6 * 60 * 60 * 1000 - rng() * 60 * 60 * 1000);
    writes.push({
      path: `${root}/registrations/${member.id}`,
      data: {
        emaId: member.id,
        name: `${titleCase(member.firstName)} ${member.lastName}`,
        country: member.country,
        email: "",
        status: place ? "CONFIRMED" : "WAITING",
        order,
        paid: rng() < 0.6,
        teamId: null,
        language: member.country === "ESP" ? "es" : "en",
        source: index % 3 === 0 ? "IMPORT" : "SELF",
        manageToken: randomBytes(24).toString("base64url"),
        ...stamp(),
      },
    });
  });
  for (let round = 1; round <= spec.numRounds; round += 1) {
    writes.push({ path: `${root}/rounds/${round}`, data: { roundId: round, ...stamp() } });
  }
  writes.push({ path: `registrationSlugs/${settings.slug}`, data: { tournamentId: spec.id, updatedAt: FieldValue.serverTimestamp() } });
  const version = (revision: number) => ({ revision, changedAt: revision > 0 ? FieldValue.serverTimestamp() : null });
  const tournament: Data = {
    name: spec.name,
    shortName: spec.shortName,
    organizerIds: spec.organizerIds ?? [TEST_CLUB_ID],
    eventStartDate: spec.startDate,
    eventEndDate: spec.endDate,
    hostCountry: spec.hostCountry,
    hostCity: spec.hostCity,
    venueName: spec.venue?.venueName ?? "",
    venueAddress: spec.venue?.venueAddress ?? "",
    venueMapUrl: spec.venue?.venueMapUrl ?? "",
    contactEmail: spec.contactEmail,
    isTeams: spec.isTeams,
    countBestHands: spec.countBestHands,
    countChickenHands: spec.countChickenHands,
    // The test tournaments that count the best hands also show the best table and hand scores.
    countBestTableScores: spec.countBestHands,
    countBestHandScores: spec.countBestHands,
    ...(spec.match ? {
      matchDurationMinutes: spec.match.durationMinutes,
      matchEndMode: spec.match.endMode,
      matchExtraMinutes: spec.match.extraMinutes,
    } : {}),
    timeZone: spec.match?.timeZone ?? DEFAULT_ZONE,
    numPlayers: 0,
    numRounds: spec.numRounds,
    drawPending: true,
    registration: {
      status: "OPEN",
      maxPlayers: settings.maxPlayers,
      closesOn: settings.closesOn,
      slug: settings.slug,
      confirmed,
      waiting,
    },
    roundSchedules: spec.schedule.map((entry, index) => ({ roundId: index + 1, date: entry.date, startTime: entry.startTime })),
    agendaItems: spec.agenda,
    numTries: 0,
    isCompleted: false,
    tablesWithProgress: 0,
    createdByUid: CREATED_BY_UID,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
    dataVersions: {
      members: version(0),
      players: version(1),
      teams: version(spec.isTeams ? 1 : 0),
      rounds: version(1),
      tables: version(1),
    },
  };
  return {
    id: spec.id, writes, tournament,
    summary: { tables: { registrations: count, confirmed, waiting }, players: 0, ema: count, open: 0, completed: false },
  };
}

// -- Run -------------------------------------------------------------------------------------

/**
 * EMA players made by hand, which no seed may seat: their EMA id starts with 00 (no EMA country has it, for example
 * 00000000 of the Google Play reviewers), or their name says "test". The deactivated players are left out too.
 */
function isSeedablePlayer(player: { id: string; firstName: string; lastName: string; disabled?: boolean }): boolean {
  if (player.disabled === true || player.id.startsWith("00")) return false;
  return !/\btest/i.test(`${player.firstName} ${player.lastName}`);
}

async function loadRegistry(): Promise<Registry> {
  const snapshot = await db.collection(EMA_PLAYER_REGISTRY_COLLECTION).select("firstName", "lastName", "country", "disabled").get();
  return snapshot.docs
    .filter((doc) => isSeedablePlayer({
      id: doc.id,
      firstName: String(doc.get("firstName") ?? ""),
      lastName: String(doc.get("lastName") ?? ""),
      disabled: doc.get("disabled") === true,
    }))
    .map((doc) => ({
      id: doc.id,
      firstName: String(doc.get("firstName") ?? "").trim(),
      lastName: String(doc.get("lastName") ?? "").trim(),
      country: String(doc.get("country") ?? "").trim().toUpperCase(),
    }))
    .filter((player) => player.firstName && player.lastName && player.country);
}

/**
 * Makes each tester account the owner of its EMA id (the profile and `emaIdIndex`), so every slot with that EMA id
 * shows the account. It writes only documents that are free and never takes an EMA id from another account.
 */
async function linkTesterAccounts(): Promise<void> {
  for (const [emaId, uid] of Object.entries(TESTER_ACCOUNTS)) {
    const [profile, index] = await Promise.all([db.doc(`users/${uid}`).get(), db.doc(`emaIdIndex/${emaId}`).get()]);
    const action = ownershipAction({
      uid, emaId,
      profileEmaId: typeof profile.get("emaId") === "string" && profile.get("emaId") !== "" ? profile.get("emaId") : null,
      indexUid: index.exists ? String(index.get("uid")) : null,
    });
    console.log(`  tester account ${uid} (EMA ${emaId}): ${action}${action === "CLAIM" && !applyChanges ? " (preview)" : ""}`);
    if (action !== "CLAIM" || !applyChanges) continue;
    await db.doc(`users/${uid}`).set({ emaId, updatedAt: FieldValue.serverTimestamp() }, { merge: true });
    await db.doc(`emaIdIndex/${emaId}`).set({ uid, updatedAt: FieldValue.serverTimestamp() });
  }
}

/** The EMA ids of the stored players of [tournamentIds]. */
async function storedEmaIdsOf(tournamentIds: string[]): Promise<Set<string>> {
  const ids = new Set<string>();
  for (const id of tournamentIds) {
    const players = await db.collection(`tournaments/${id}/players`).select("assignedEmaId").get();
    players.docs.forEach((doc) => {
      const emaId = doc.get("assignedEmaId");
      if (typeof emaId === "string" && emaId !== "") ids.add(emaId);
    });
  }
  return ids;
}

/** Every round needs a date inside the tournament and a start time, as the apps require. */
function scheduleProblem(spec: TournamentSpec): string | null {
  if (spec.schedule.length !== spec.numRounds) {
    return `the schedule has ${spec.schedule.length} rounds instead of ${spec.numRounds}`;
  }
  const bad = spec.schedule.findIndex((entry) =>
    !/^\d{4}-\d{2}-\d{2}$/.test(entry.date) || entry.date < spec.startDate || entry.date > spec.endDate ||
    !/^(?:[01]\d|2[0-3]):[0-5]\d$/.test(entry.startTime));
  return bad >= 0 ? `round ${bad + 1} needs a date inside the tournament and a start time` : null;
}

async function main(): Promise<void> {
  console.log(`${applyChanges ? "Applying" : "Previewing"} test tournaments for ${firebaseProjectId}.`);
  const everySpec = [...TOURNAMENTS, ...TESTER_TOURNAMENTS, ...PRODUCTION_TOURNAMENTS, ...DEMO_TOURNAMENTS];
  const unscheduled = everySpec.find((spec) => scheduleProblem(spec) != null);
  if (unscheduled) throw new Error(`Test tournament ${unscheduled.id}: ${scheduleProblem(unscheduled)}`);
  const registry = await loadRegistry();
  console.log(`EMA registry: ${registry.length} players.`);
  const specs = everySpec.filter((spec) => {
    if (only != null) return only.includes(spec.id);
    if (DEMO_IDS.has(spec.id)) return false;
    if (onlyProduction) return spec.production === true;
    if (onlyTesters) return spec.testers === true && spec.production !== true;
    return spec.testers !== true && spec.production !== true;
  });
  if (specs.some((spec) => !spec.production && !spec.id.startsWith("test-"))) throw new Error("Test tournament ids must start with test-");
  const small = specs.find((spec) => spec.registrations == null && !isValidPlayerCount(spec.players.length));
  if (small) throw new Error(`Test tournament ${small.id} must have at least ${MIN_TOURNAMENT_PLAYERS} players in groups of 4`);
  let created = 0;

  console.log("\nOrganizations");
  await seedOrganizations(new Set(specs.flatMap((spec) => spec.organizerIds ?? [TEST_CLUB_ID])));
  if (onlyProduction || process.argv.includes("--organizers")) {
    console.log("\nOrganizers of the stored production tournaments");
    await seedOrganizations(new Set(Object.values(PRODUCTION_ORGANIZERS).flat()));
    await seedProductionOrganizers();
  }
  if (specs.some((spec) => spec.testers === true)) {
    console.log("\nTester accounts");
    // The tester accounts are production accounts. In another project (staging) their uids do not exist, and a claim
    // for them would block the EMA ids of the testers there.
    if (firebaseProjectId === PRODUCTION_PROJECT) await linkTesterAccounts();
    else console.log(`  skipped: the tester accounts live in ${PRODUCTION_PROJECT}`);
  }
  for (const spec of specs) {
    const avoidStored = await storedEmaIdsOf(spec.avoidPlayersOf ?? []);
    const built = buildTournament(spec, registry, avoidStored);
    console.log(`\n${spec.id} (${spec.name})`);
    console.log(`  players ${built.summary.players}: ${built.summary.ema} EMA, ${built.summary.open} open`);
    console.log(`  tables ${JSON.stringify(built.summary.tables)}`);
    console.log(`  completed: ${built.summary.completed}; documents: ${built.writes.length + 1}`);
    if (avoidStored.size > 0) console.log(`  avoids the ${avoidStored.size} EMA players of ${(spec.avoidPlayersOf ?? []).join(", ")}`);
    const startsAt = (built.tournament.roundSchedules as Array<{ date: string; startTime: string }>);
    console.log(`  dates ${String(built.tournament.eventStartDate)} to ${String(built.tournament.eventEndDate)}; rounds ${startsAt.map((entry) => `${entry.date.slice(5)} ${entry.startTime}`).join(", ")}`);
    const replaced = spec.replaces != null ? await db.collection("tournaments").doc(spec.replaces).get() : null;
    if (replaced?.exists) console.log(`  replaces ${spec.replaces} (${String(replaced.get("name") ?? "")}), which ${applyChanges ? "is deleted" : "the run with --apply deletes"}`);
    if (!applyChanges) continue;

    if (replaced?.exists) await deleteTournament(replaced.id);
    const ref = db.collection("tournaments").doc(spec.id);
    await db.recursiveDelete(ref);
    const writer = db.bulkWriter();
    built.writes.forEach((write) => { void writer.set(db.doc(write.path), write.data); });
    await writer.close();
    // The tournament document comes last. A tournament without its document is invisible.
    await ref.set(built.tournament);
    // The close of a round in play is planned at its Play. These rounds had no Play, so the seed plans it.
    const closes = roundCloseTasks(spec.id, built.tournament, Date.now()).length;
    if (await scheduleRoundCloses(spec.id, built.tournament) < closes) {
      console.warn("  the close of a round in play is not planned. Set EMA_FIREBASE_SERVICE_ACCOUNT, or save the tournament settings in the admin app.");
    }
    created += 1;
    console.log("  written");
  }
  if (applyChanges && created > 0) {
    await db.collection("_meta").doc("dataVersions").set(globalVersionUpdate("tournaments"), { merge: true });
  }
}

runScript("seedTestTournaments", main, applyChanges);
