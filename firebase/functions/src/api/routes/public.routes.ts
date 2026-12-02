import { NextFunction, Request, Response, Router } from "express";

import { db } from "../../firebase";
import { listCountries } from "../../services/countriesService";
import { getGlobalDataVersions, getTournamentManifest } from "../../services/dataVersionsService";
import { listHiddenEmaIds, listPlayers, withPublicPhotos } from "../../services/playersService";
import { readGroupFilter } from "../groupFilter";
import { groupTournament, loadGroupStatistics } from "../../services/statisticsGroups";
import { loadOverview, loadPersonStatistics, loadStandings, MAX_STANDINGS_PER_REQUEST, publicTournamentIds } from "../../services/statisticsStore";
import {
  getAllTablesWithHands,
  getRoundTablesWithHands,
  getTableWithHands,
} from "../../services/tableManagerService";
import {
  listTournamentPlayers,
  listTournamentRounds,
  listTournamentTables,
  listTournamentTeams,
} from "../../services/tournamentContentService";
import { listAllTournaments, tournamentFromSnapshot, type Tournament } from "../../services/tournamentsService";
import { getUserProfile } from "../../services/usersService";
import { getRoundClocks } from "../../services/roundClockService";
import { publicRegistrations, registrationsOfEma, tournamentOfSlug } from "../../services/registrationsService";
import { assertSafeDocumentId, badRequest, notFound } from "../httpError";
import { requireAuth } from "../middleware/requireAuth";
import { rateLimit } from "../middleware/rateLimit";
import { pathParam } from "../pathParam";
import {
  hiddenFromRound,
  hiddenRoundsByTournament,
  maskTable,
  maskTablesWithHands,
  maskTableSummaries,
  withoutHiddenRounds,
} from "../../services/resultsVisibility";

/**
 * Seconds that Firebase Hosting keeps a public answer in its CDN.
 * Every viewer of a tournament shares one call to the function in each window.
 */
export const PUBLIC_CACHE_SECONDS = {
  /** A tournament in play changes with every hand. */
  live: 15,
  /**
   * The manifest and the tables of a tournament in play. The own table of a player checks every 2 s and the players
   * every 5 s (PollSchedule), so a hand must not wait 15 s in the CDN. All viewers still share one call each 2 s.
   */
  playing: 2,
  /** A completed tournament changes only when an admin corrects it. */
  completed: 300,
  /** The tournament list and the statistics of people. */
  lists: 60,
  /** The EMA registry and the countries. */
  registry: 3600,
  /** The clocks of the rounds. The hand buttons of the players appear when the Timer starts a round. */
  clocks: 3,
} as const;

/** The browser keeps an answer for a few seconds only, so polling sees new data soon after the CDN does. */
const BROWSER_MAX_AGE_SECONDS = 5;
/**
 * The reads of one address in a minute, counted by each instance. Players share one address on the wifi of a venue:
 * the biggest tournaments (about 240 players and a few hundred people in the room) read about 4500 times a minute from
 * one address. This leaves four times that, and still stops a flood from one place. maxInstances caps the bill.
 */
const READS_PER_MINUTE = 20_000;

function cacheFor(res: Response, seconds: number): void {
  res.setHeader("Cache-Control", `public, max-age=${Math.min(seconds, BROWSER_MAX_AGE_SECONDS)}, s-maxage=${seconds}`);
}

/** The fields of a tournament that anyone can see. The creator stays private. */
export function publicTournament(tournament: Tournament): Omit<Tournament, "createdByUid" | "createdByName"> {
  const { createdByUid, createdByName, ...rest } = tournament;
  return rest;
}

const readEmaParam = (value: string): string => {
  const emaId = value.trim();
  if (emaId === "" || emaId.length > 64) throw badRequest("Invalid EMA id");
  return emaId;
};

const readPositiveInt = (value: unknown, name: string): number => {
  const number = Number(value);
  if (!Number.isInteger(number) || number <= 0) throw badRequest(`${name} must be a positive integer`);
  return number;
};

type Handler = (req: Request, res: Response) => Promise<void>;
const handle = (handler: Handler) => (req: Request, res: Response, next: NextFunction) => {
  handler(req, res).catch(next);
};

/**
 * Read routes for everyone, without an account. They never read the token, so a cached answer never holds the data
 * of an editor. Writes and the data of the own account stay on the routes that need a token.
 */
export function publicRouter(): Router {
  const router = Router();

  router.use(rateLimit({ windowMs: 60_000, max: READS_PER_MINUTE }));

  // The time of the server, never cached (Ernesto, 2026-12-02: the clock of the round must be exact). The cached answers
  // carry a time that can be seconds old, so the apps set their clock only by this one, with the half of the round trip.
  router.get("/time", (_req, res) => {
    res.setHeader("Cache-Control", "no-store");
    res.status(200).json({ serverNowMs: Date.now() });
  });

  // Only a public tournament answers. Its cache time comes from its state.
  router.param("tournamentId", (req, res, next, value: string) => {
    try {
      assertSafeDocumentId(value, "tournament id");
    } catch (error) {
      next(error);
      return;
    }
    db.collection("tournaments").doc(value).get().then((snapshot) => {
      if (!snapshot.exists || snapshot.get("isPublic") === false) {
        next(notFound("Tournament not found"));
        return;
      }
      // The routes below use this read, so the tournament is read once per request.
      res.locals.tournamentSnapshot = snapshot;
      // The first round whose results are hidden now, or null. The table routes mask those rounds.
      res.locals.hiddenFromRound = hiddenFromRound({
        hideResultsFromRound: snapshot.get("hideResultsFromRound"),
        resultsRevealed: snapshot.get("resultsRevealed"),
      });
      // While the results are hidden, the long cache of a completed tournament would delay the reveal.
      res.locals.publicCacheSeconds = snapshot.get("isCompleted") === true && res.locals.hiddenFromRound == null
        ? PUBLIC_CACHE_SECONDS.completed
        : PUBLIC_CACHE_SECONDS.live;
      next();
    }, next);
  });
  // Every route that uses it has a tournament id, so the check above has set the cache time.
  const tournamentCache = (res: Response) => cacheFor(res, Number(res.locals.publicCacheSeconds));
  // The hands: what polling reads during play. A completed tournament keeps its long cache.
  const hiddenFrom = (res: Response) => (res.locals.hiddenFromRound as number | null | undefined) ?? null;
  const handsCache = (res: Response) => cacheFor(
    res,
    res.locals.publicCacheSeconds === PUBLIC_CACHE_SECONDS.completed ? PUBLIC_CACHE_SECONDS.completed : PUBLIC_CACHE_SECONDS.playing,
  );

  router.get("/sync/manifest", handle(async (_req, res) => {
    cacheFor(res, PUBLIC_CACHE_SECONDS.live);
    res.status(200).json({ resources: await getGlobalDataVersions() });
  }));

  router.get("/tournaments", handle(async (_req, res) => {
    const tournaments = (await listAllTournaments()).filter((tournament) => tournament.isPublic).map(publicTournament);
    cacheFor(res, PUBLIC_CACHE_SECONDS.lists);
    res.status(200).json({ tournaments });
  }));

  router.get("/tournaments/:tournamentId", handle(async (_req, res) => {
    // The check of the tournament id answered 404 already for a tournament that does not exist.
    const tournament = (await tournamentFromSnapshot(res.locals.tournamentSnapshot as FirebaseFirestore.DocumentSnapshot))!;
    tournamentCache(res);
    res.status(200).json(publicTournament(tournament));
  }));

  // The registrations of a tournament before its draw: the places and the waiting list, without emails.
  router.get("/tournaments/:tournamentId/registrations", handle(async (req, res) => {
    cacheFor(res, PUBLIC_CACHE_SECONDS.live);
    res.status(200).json(await publicRegistrations(pathParam(req, "tournamentId")));
  }));

  // The public link of a tournament, /<slug> (or the old /inscripcion/<slug>), opens it: its registrations before the draw.
  router.get("/registration-links/:slug", handle(async (req, res) => {
    const slug = pathParam(req, "slug").trim().toLowerCase();
    if (!/^[a-z0-9-]{1,40}$/.test(slug)) throw notFound("Registration link not found");
    cacheFor(res, PUBLIC_CACHE_SECONDS.lists);
    res.status(200).json({ tournamentId: await tournamentOfSlug(slug) });
  }));

  router.get("/tournaments/:tournamentId/sync/manifest", handle(async (req, res) => {
    handsCache(res);
    res.status(200).json(await getTournamentManifest(pathParam(req, "tournamentId")));
  }));

  router.get("/tournaments/:tournamentId/players", handle(async (req, res) => {
    const [players, hidden] = await Promise.all([
      listTournamentPlayers(pathParam(req, "tournamentId"), { withAccounts: false }),
      listHiddenEmaIds(),
    ]);
    tournamentCache(res);
    // Who plays and where. Never the accounts or the emails. A person who asked to stay hidden is only a number.
    res.status(200).json({
      players: players.map((player) => {
        const open = { ...player, accountUid: null, hasAccount: false, email: null, hasEmail: false };
        return player.assignedEmaId != null && hidden.has(player.assignedEmaId)
          ? { ...open, name: `#${player.id}`, country: "", assignedEmaId: null }
          : open;
      }),
    });
  }));

  router.get("/tournaments/:tournamentId/teams", handle(async (req, res) => {
    const teams = await listTournamentTeams(pathParam(req, "tournamentId"));
    tournamentCache(res);
    res.status(200).json({ teams });
  }));

  router.get("/tournaments/:tournamentId/round-clocks", handle(async (req, res) => {
    const answer = await getRoundClocks(pathParam(req, "tournamentId"));
    cacheFor(res, PUBLIC_CACHE_SECONDS.clocks);
    res.status(200).json(answer);
  }));

  router.get("/tournaments/:tournamentId/rounds", handle(async (req, res) => {
    const rounds = await listTournamentRounds(pathParam(req, "tournamentId"));
    tournamentCache(res);
    res.status(200).json({ rounds });
  }));

  router.get("/tournaments/:tournamentId/tables", handle(async (req, res) => {
    const roundId = req.query.roundId == null ? null : readPositiveInt(req.query.roundId, "roundId");
    const tables = maskTableSummaries(await listTournamentTables(pathParam(req, "tournamentId"), roundId), hiddenFrom(res));
    handsCache(res);
    res.status(200).json({ tables });
  }));

  router.get("/tournaments/:tournamentId/tables-with-hands", handle(async (req, res) => {
    const tables = maskTablesWithHands(await getAllTablesWithHands({ tournamentId: pathParam(req, "tournamentId") }), hiddenFrom(res));
    handsCache(res);
    res.status(200).json({ tables });
  }));

  router.get("/tournaments/:tournamentId/rounds/:roundId/tables-with-hands", handle(async (req, res) => {
    const roundId = readPositiveInt(pathParam(req, "roundId"), "roundId");
    const tables = maskTablesWithHands(await getRoundTablesWithHands({ tournamentId: pathParam(req, "tournamentId"), roundId }), hiddenFrom(res));
    handsCache(res);
    res.status(200).json({ tables });
  }));

  router.get("/tournaments/:tournamentId/tables/:roundId/:tableId", handle(async (req, res) => {
    const roundId = readPositiveInt(pathParam(req, "roundId"), "roundId");
    const tableId = readPositiveInt(pathParam(req, "tableId"), "tableId");
    const data = await getTableWithHands({ tournamentId: pathParam(req, "tournamentId"), roundId, tableId });
    const fromRound = hiddenFrom(res);
    handsCache(res);
    res.status(200).json(fromRound != null && roundId >= fromRound ? maskTable(data.table) : data);
  }));

  // The sums and leaderboards of all tournaments.
  router.get("/statistics/overview", handle(async (_req, res) => {
    const [overview, hidden] = await Promise.all([loadOverview(), listHiddenEmaIds()]);
    cacheFor(res, PUBLIC_CACHE_SECONDS.lists);
    res.status(200).json({ ...overview, players: overview.players.filter((player) => !hidden.has(player.emaId)) });
  }));

  // The statistics of a group of public tournaments and players: see readGroupFilter for the filters.
  router.get("/statistics/groups", handle(async (req, res) => {
    const filter = readGroupFilter(req.query as Record<string, unknown>);
    const [tournaments, hidden] = await Promise.all([listAllTournaments(), listHiddenEmaIds()]);
    // A tournament that hides its results now stays out until the reveal.
    const visible = tournaments
      .filter((tournament) => tournament.isPublic && tournament.resultsHiddenFromRound == null)
      .map(groupTournament);
    cacheFor(res, PUBLIC_CACHE_SECONDS.lists);
    res.status(200).json(await loadGroupStatistics(visible, filter, hidden));
  }));

  // The results of one person in the public tournaments.
  router.get("/statistics/persons/:emaId", handle(async (req, res) => {
    const emaId = readEmaParam(pathParam(req, "emaId"));
    if ((await listHiddenEmaIds()).has(emaId)) throw notFound("Player not found");
    cacheFor(res, PUBLIC_CACHE_SECONDS.lists);
    const [allowed, hiddenRounds] = await Promise.all([publicTournamentIds(), hiddenRoundsByTournament()]);
    // The hidden rounds of a tournament stay out until the reveal.
    res.status(200).json(withoutHiddenRounds(await loadPersonStatistics(emaId, allowed), hiddenRounds));
  }));

  router.get("/statistics/persons/:emaId/standings", handle(async (req, res) => {
    const emaId = readEmaParam(pathParam(req, "emaId"));
    const ids = String(req.query.tournaments ?? "").split(",").map((id) => id.trim()).filter((id) => id !== "");
    if (ids.length > MAX_STANDINGS_PER_REQUEST) throw badRequest("Too many tournaments", { max: MAX_STANDINGS_PER_REQUEST });
    if ((await listHiddenEmaIds()).has(emaId)) throw notFound("Player not found");
    const [allowed, hiddenRounds] = await Promise.all([publicTournamentIds(), hiddenRoundsByTournament()]);
    cacheFor(res, PUBLIC_CACHE_SECONDS.lists);
    // The final place of a tournament that hides its results waits for the reveal.
    res.status(200).json({ standings: await loadStandings(emaId, ids.filter((id) => allowed.has(id) && !hiddenRounds.has(id))) });
  }));

  // The EMA registry: name, country, number and photo. The photo is the own photo of the account of the person, or else
  // the one of the EMA website, and none when the person chose not to show a photo. The EMA photo of a person who chose
  // that never leaves the server.
  router.get("/players", handle(async (_req, res) => {
    const players = (await withPublicPhotos((await listPlayers()).filter((player) => !player.hiddenFromPublic)))
      .map((player) => ({ ...player, photoUrl: player.publicPhotoUrl }));
    cacheFor(res, PUBLIC_CACHE_SECONDS.registry);
    res.status(200).json({ players });
  }));

  router.get("/countries", handle(async (_req, res) => {
    cacheFor(res, PUBLIC_CACHE_SECONDS.registry);
    res.status(200).json({ countries: await listCountries() });
  }));

  return router;
}

export type MyTournamentSlot = { tournamentId: string; playerId: number; teamId: number };

/**
 * Who the signed-in account is in the tournaments: its EMA number and its slot and team in each tournament.
 * The apps read everything else from the public routes and use this to mark the own player.
 */
export function meRouter(): Router {
  const router = Router();

  router.get("/", requireAuth, handle(async (_req, res) => {
    const decoded = res.locals.auth as { uid: string };
    const emaId = (await getUserProfile(decoded.uid).catch(() => null))?.emaId ?? "";
    let slots: MyTournamentSlot[] = [];
    if (emaId !== "") {
      const snapshot = await db.collectionGroup("players").where("assignedEmaId", "==", emaId).get();
      // A slot of the collection group "players" always lives under a tournament.
      slots = snapshot.docs.map((slot) => ({
        tournamentId: slot.ref.parent.parent!.id, playerId: Number(slot.get("id") ?? slot.id), teamId: Number(slot.get("team") ?? 0),
      }));
    }
    // The tournaments before their draw where the person is registered, so the player app marks them too.
    const registrations = await registrationsOfEma(emaId);
    res.setHeader("Cache-Control", "no-store");
    res.status(200).json({ emaId, tournaments: slots, registrations });
  }));

  return router;
}
