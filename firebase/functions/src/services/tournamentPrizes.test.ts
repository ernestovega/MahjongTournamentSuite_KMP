import assert from "node:assert/strict";
import { describe, it } from "node:test";

import { HttpError } from "../api/httpError";
import { MAX_LIST_PRIZE_PLACES, MAX_RANKING_PRIZE_PLACES, parsePrizes, readStoredPrizes } from "./tournamentPrizes";

describe("parsePrizes", () => {
  it("keeps each category once, in the order of the rankings", () => {
    assert.deepEqual(
      parsePrizes([{ category: "BEST_TABLE_SCORES", places: 1 }, { category: "RANKING", places: 3 }, { category: "TEAMS", places: 1 }]),
      [{ category: "RANKING", places: 3 }, { category: "TEAMS", places: 1 }, { category: "BEST_TABLE_SCORES", places: 1 }],
    );
  });

  it("takes an empty list: no prizes", () => {
    assert.deepEqual(parsePrizes([]), []);
  });

  it("refuses what is not a list, an unknown or repeated category and wrong places", () => {
    for (const raw of [
      null,
      "RANKING",
      [{ category: "BEST_LADY", places: 1 }],
      [{ category: "RANKING", places: 1 }, { category: "RANKING", places: 2 }],
      [{ category: "RANKING", places: 0 }],
      [{ category: "RANKING", places: 1.5 }],
      [{ category: "RANKING", places: "3" }],
      [{ category: "RANKING", places: MAX_RANKING_PRIZE_PLACES + 1 }],
      [{ category: "CHICKEN_HANDS", places: MAX_LIST_PRIZE_PLACES + 1 }],
      [null],
    ]) {
      assert.throws(() => parsePrizes(raw), (e: unknown) => e instanceof HttpError && e.status === 400, JSON.stringify(raw));
    }
  });

  it("lets the individual ranking have more places than the lists", () => {
    assert.deepEqual(parsePrizes([{ category: "RANKING", places: MAX_RANKING_PRIZE_PLACES }]), [{ category: "RANKING", places: MAX_RANKING_PRIZE_PLACES }]);
  });
});

describe("readStoredPrizes", () => {
  it("is null when the organizer did not say", () => {
    assert.equal(readStoredPrizes(undefined), null);
    assert.equal(readStoredPrizes(null), null);
  });

  it("keeps an empty list and leaves out wrong entries", () => {
    assert.deepEqual(readStoredPrizes([]), []);
    assert.deepEqual(
      readStoredPrizes([{ category: "RANKING", places: 3 }, { category: "OLD", places: 1 }, { category: "TEAMS", places: 0 }, null, { category: "BEST_HANDS", places: 50 }]),
      [{ category: "RANKING", places: 3 }, { category: "BEST_HANDS", places: MAX_LIST_PRIZE_PLACES }],
    );
  });
});
