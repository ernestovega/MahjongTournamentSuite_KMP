import { badRequest } from "../api/httpError";

/**
 * The prizes of a tournament (Ernesto, 22-dic-2026): for which categories the organizer gives prizes and to how many
 * places in each. A ranking that the tournament counts does not always give prizes. Stored as `prizes` in the
 * tournament: missing means that the organizer did not say; an empty list, that there are none. Pure, so the unit
 * tests check every rule.
 */
export const PRIZE_CATEGORIES = [
  "RANKING",
  "TEAMS",
  "CHICKEN_HANDS",
  "BEST_HANDS",
  "BEST_HAND_SCORES",
  "BEST_TABLE_SCORES",
] as const;

export type PrizeCategory = (typeof PRIZE_CATEGORIES)[number];

export type TournamentPrize = { category: PrizeCategory; places: number };

/** The most places with a prize: the individual ranking, and the other lists (the best hands and tables hold 10). */
export const MAX_RANKING_PRIZE_PLACES = 20;
export const MAX_LIST_PRIZE_PLACES = 10;

function maxPlaces(category: PrizeCategory): number {
  return category === "RANKING" ? MAX_RANKING_PRIZE_PLACES : MAX_LIST_PRIZE_PLACES;
}

function isCategory(value: unknown): value is PrizeCategory {
  return typeof value === "string" && (PRIZE_CATEGORIES as readonly string[]).includes(value);
}

/**
 * The prizes that a client sends, checked: each a known category once, with 1 to its maximum places. In the order of
 * [PRIZE_CATEGORIES]. Throws a bad request otherwise.
 */
export function parsePrizes(raw: unknown): TournamentPrize[] {
  if (!Array.isArray(raw)) throw badRequest("prizes must be a list");
  const byCategory = new Map<PrizeCategory, number>();
  for (const item of raw) {
    const category = (item as { category?: unknown } | null)?.category;
    const places = (item as { places?: unknown } | null)?.places;
    if (!isCategory(category)) throw badRequest(`Unknown prize category: ${String(category)}`);
    if (byCategory.has(category)) throw badRequest(`The prize category ${category} is twice`);
    if (typeof places !== "number" || !Number.isInteger(places) || places < 1 || places > maxPlaces(category)) {
      throw badRequest(`The places with a prize of ${category} must be a whole number from 1 to ${maxPlaces(category)}`);
    }
    byCategory.set(category, places);
  }
  return PRIZE_CATEGORIES.filter((c) => byCategory.has(c)).map((category) => ({ category, places: byCategory.get(category)! }));
}

/** The stored prizes, or null when the organizer did not say. A wrong entry is left out. */
export function readStoredPrizes(raw: unknown): TournamentPrize[] | null {
  if (!Array.isArray(raw)) return null;
  return raw.flatMap((item) => {
    const category = (item as { category?: unknown } | null)?.category;
    const places = Number((item as { places?: unknown } | null)?.places);
    if (!isCategory(category) || !Number.isInteger(places) || places < 1) return [];
    return [{ category, places: Math.min(places, maxPlaces(category)) }];
  });
}
