// Web E2E: a walk through every screen and every menu option of the admin web, as a super admin. Each test opens a
// screen through the screens that the app restores after a reload (openAdmin) and checks what it shows; the flows that
// change data have their own tests.
import { after, afterEach, before, describe, it } from "node:test";

import { startSite } from "../server.mjs";
import { ADMIN_ROOT, API, ROOT, button, launch, openAdmin, saveOpenPages, scrollUntilVisible, seeText, tapButton } from "../support.mjs";

const LIVE = "test-live-ongoing";
const LIST = "TournamentsRoute {}";
const TOURNAMENT = `TournamentRoute {"tournamentId":"${LIVE}"}`;

describe("Admin web: every screen", () => {
  let site;
  let browser;

  before(async () => {
    site = await startSite({ root: ROOT, admin: ADMIN_ROOT, api: API });
    browser = await launch();
  });
  afterEach(async (t) => saveOpenPages(t.name));
  after(async () => {
    await browser?.close();
    await site?.close();
  });

  /** Opens the admin app on [routes] as the super admin and waits for [ready], a text of the last screen. */
  const open = async (routes, ready) => {
    const page = await openAdmin(browser, site.url, "admin@e2e.test", routes);
    await seeText(page, ready);
    return page;
  };

  /** Each screen that the app restores by itself, with a text that only that screen shows. */
  const screens = [
    ["the list of tournaments", [LIST], "Test - Registered, not started", ["Users", "Player app", "Timer Control"]],
    ["a tournament", [LIST, TOURNAMENT], "0 of 16 hands done.", ["Edit tournament", "Timer Control", "Ranking Control", "QR", "Players", "More", "Round 5"]],
    ["the players of a tournament", [LIST, TOURNAMENT, `PlayersRoute {"tournamentId":"${LIVE}"}`], "Group by", ["Team", "Country"]],
    ["the teams of a tournament", [LIST, TOURNAMENT, `TeamsRoute {"tournamentId":"${LIVE}"}`], "Tournament teams", ["Filters"]],
    ["round control", [LIST, TOURNAMENT, `RoundControlRoute {"tournamentId":"${LIVE}","round":4}`], "The Timer is not projected", ["Open projection", "Pause timer", "Stop the round", "Set time", "Reset timer"]],
    ["timer control", [LIST, TOURNAMENT, `TimerControlRoute {"tournamentId":"${LIVE}","round":4}`], "The Timer is not projected", ["Open projection", "Light", "Dark"]],
    ["ranking control", [LIST, TOURNAMENT, `RankingControlRoute {"tournamentId":"${LIVE}"}`], "Projected ranking control", ["Open projection"]],
    ["QR control", [LIST, TOURNAMENT, `TableQrControlRoute {"tournamentId":"${LIVE}"}`], "QR Control", ["Open projection"]],
    ["the stats of a tournament", [LIST, TOURNAMENT, `StatisticsRoute {"scope":"TOURNAMENT","tournamentId":"${LIVE}"}`], "Won by self-draw", ["Filters", "Totals"]],
    ["the activity", [LIST, TOURNAMENT, `ActivityRoute {"tournamentId":"${LIVE}"}`], "Activity", ["Reload", "Automatic"]],
    ["the accounts", [LIST, "UsersRoute {}"], "admin@e2e.test", ["Roles", "New user"]],
    ["the roles", [LIST, "UsersRoute {}", "RolesRoute {}"], "Standard roles", ["New role"]],
    ["the organizations", [LIST, "OrganizationsRoute {}"], "Organizations", ["New organization"]],
    ["the EMA players", [LIST, "PlayerBaseRoute {}"], "EMA players", ["New player"]],
    ["the app errors", [LIST, "ErrorsRoute {}"], "App errors", ["Filters", "Reload"]],
    ["the design system", [LIST, "DesignSystemRoute {}"], "Design system", []],
  ];

  for (const [name, routes, ready, buttons] of screens) {
    it(`${name} shows its content and its buttons`, { timeout: 120_000 }, async () => {
      const page = await open(routes, ready);
      // A button below the fold of a long screen (the theme of Timer control) is in the tree but hidden until it scrolls.
      for (const it of buttons) await scrollUntilVisible(button(page, it));
      await page.context().close();
    });
  }

  /** Each option of More of a tournament that opens a dialog, with a text of the dialog (explanations are in tooltips). */
  const dialogs = [
    ["Tables IDs", "Cards per sheet", "Create PDF"],
    ["Score sheets", "With round and table", "Create PDF"],
    ["EMA report", "Official results cannot be exported.", "Close"],
    ["Credits", "By Martin Persson.", "Close"],
  ];

  for (const [item, text, close] of dialogs) {
    it(`More > ${item} opens its dialog`, { timeout: 120_000 }, async () => {
      const page = await open([LIST, TOURNAMENT], "0 of 16 hands done.");
      await tapButton(page, "More");
      for (const other of ["Tables IDs", "Stats", "Activity"]) await button(page, other).waitFor();
      await tapButton(page, item);
      await seeText(page, text);
      await tapButton(page, close);
      await page.context().close();
    });
  }

  it("Edit tournament shows every section of the form", { timeout: 120_000 }, async () => {
    const page = await open([LIST, TOURNAMENT], "0 of 16 hands done.");
    await tapButton(page, "Edit tournament");
    for (const section of ["Tournament", "Format", "Scoring and visibility", "Venue", "Organization", "Dates and schedule", "Data"]) {
      await button(page, section).waitFor();
    }
    await seeText(page, "Highest hands");
    await page.context().close();
  });

  it("the projected timer and ranking open on their own page", { timeout: 120_000 }, async () => {
    const page = await open([LIST], "Test - Registered, not started");
    await page.goto(`${site.url}/admin/?standalone=rankings&tournamentId=${LIVE}`);
    await seeText(page, "LUCIA DIAZ");
    await page.goto(`${site.url}/admin/?standalone=timer&tournamentId=${LIVE}&initialRound=4`);
    await seeText(page, "Round 4");
    await page.context().close();
  });
});
