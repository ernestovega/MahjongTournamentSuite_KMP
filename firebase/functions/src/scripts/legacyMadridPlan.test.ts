import assert from "node:assert/strict";
import { describe, it } from "node:test";

import { legacyHand, parseInsertRows, planTable, type SqlRow } from "./legacyMadridPlan";

const HAND_COLUMNS = "[HandTournamentId], [HandRoundId], [HandTableId], [HandId], [PlayerWinnerId], [PlayerLooserId], [HandScore], " +
  "[IsChickenHand], [PlayerEastPenalty], [PlayerSouthPenalty], [PlayerWestPenalty], [PlayerNorthPenalty]";

function hand(id: number, winner: string, loser: string, score: string, penalties = ["", "", "", ""]): SqlRow {
  return {
    HandTournamentId: 2, HandRoundId: 1, HandTableId: 1, HandId: id,
    PlayerWinnerId: winner, PlayerLooserId: loser, HandScore: score, IsChickenHand: 0,
    PlayerEastPenalty: penalties[0], PlayerSouthPenalty: penalties[1], PlayerWestPenalty: penalties[2], PlayerNorthPenalty: penalties[3],
  };
}

function table(scores: string[]): SqlRow {
  return {
    TableTournamentId: 2, TableRoundId: 1, TableId: 1,
    Player1Id: 11, Player2Id: 12, Player3Id: 13, Player4Id: 14,
    PlayerEastId: "11", PlayerSouthId: "12", PlayerWestId: "13", PlayerNorthId: "14",
    PlayerEastScore: scores[0], PlayerSouthScore: scores[1], PlayerWestScore: scores[2], PlayerNorthScore: scores[3],
  };
}

describe("legacy Madrid plan", () => {
  it("reads the rows of an SQL export, with or without INTO", () => {
    const sql = [
      `INSERT [dbo].[DBHands] (${HAND_COLUMNS}) VALUES (2, 1, 1, 1, N'11', N'12', N'10', 0, N'', N'', N'', N'')`,
      `INSERT INTO [dbo].[DBHands] (${HAND_COLUMNS}) VALUES (2, 1, 1, 2, N'', N'', N'0', 0, N'', N'', N'', N'')`,
      "GO",
    ].join("\r\n");
    const rows = parseInsertRows(sql, "DBHands");
    assert.equal(rows.length, 2);
    assert.equal(rows[0].PlayerWinnerId, "11");
    assert.equal(rows[1].HandScore, "0");
  });

  it("keeps a draw and drops an untouched slot", () => {
    assert.equal(legacyHand(hand(1, "", "", "")), null);
    const draw = legacyHand(hand(2, "", "", "0"));
    assert.equal(draw?.handScore, "0");
    assert.equal(draw?.isDone, true);
  });

  it("counts the hands of a table whose hands add up to its totals", () => {
    // 11 wins 10 from 12 (+34, -18, -8, -8), then 13 self-draws 8 (-16, -16, +48, -16), then a draw.
    const hands = [hand(1, "11", "12", "10"), hand(2, "13", "", "8"), hand(3, "", "", "0")];
    const plan = planTable(table(["18", "-34", "40", "-24"]), hands, false);
    assert.equal(plan.kind, "hands");
    assert.equal(plan.fields.useTotalsOnly, false);
    assert.equal(plan.hands.length, 16);
    assert.equal(plan.hands.filter((item) => item.isDone).length, 3);
    assert.deepEqual([plan.fields.playerEastPoints, plan.fields.playerSouthPoints, plan.fields.playerWestPoints, plan.fields.playerNorthPoints], ["2", "0", "4", "1"]);
  });

  it("counts the zero sum penalties of the old app", () => {
    const hands = [hand(1, "11", "12", "10", ["10", "-30", "10", "10"])];
    const plan = planTable(table(["44", "-48", "2", "2"]), hands, false);
    assert.equal(plan.kind, "hands");
  });

  it("keeps only the totals of a table whose hands do not add up to them", () => {
    const hands = [hand(1, "11", "12", "10")];
    const plan = planTable(table(["40", "-20", "-10", "-10"]), hands, false);
    assert.equal(plan.kind, "totals");
    assert.equal(plan.fields.useTotalsOnly, true);
    assert.equal(plan.fields.manualPlayerEastScore, "40");
    assert.equal(plan.hands.some((item) => item.isDone), false);
    assert.equal(plan.fields.completionStatus, "partial");
  });

  it("can keep those hands stored, ignored by the totals", () => {
    const plan = planTable(table(["40", "-20", "-10", "-10"]), [hand(1, "11", "12", "10")], true);
    assert.equal(plan.kind, "totalsWithIgnoredHands");
    assert.equal(plan.hands.filter((item) => item.isDone).length, 1);
  });

  it("keeps only the totals of a table without hands", () => {
    const plan = planTable(table(["40", "-20", "-10", "-10"]), [], true);
    assert.equal(plan.kind, "totals");
  });

  it("refuses a table without totals", () => {
    assert.throws(() => planTable(table(["", "", "", ""]), [], false), /no seats or no totals/);
  });
});
