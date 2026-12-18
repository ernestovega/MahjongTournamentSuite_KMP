// Web E2E: a walk through every screen and every menu option of the Player web, as a guest and signed in. Each test
// opens a screen or a dialog and checks what it shows; the flows with data (a hand, a registration) have their own tests.
import assert from "node:assert/strict";
import { after, afterEach, before, describe, it } from "node:test";

import { startSite } from "../server.mjs";
import { API, ROOT, anyButton, button, freshTree, launch, openApp, saveOpenPages, screenText, scrollUntilVisible, seeText, signIn, tap, tapButton } from "../support.mjs";

const LIVE = "test-live-ongoing";
const NAME = "Test - Live ongoing tournament";

describe("Player web: every screen", () => {
  let site;
  let browser;

  before(async () => {
    site = await startSite({ root: ROOT, api: API });
    browser = await launch();
  });
  afterEach(async (t) => saveOpenPages(t.name));
  after(async () => {
    await browser?.close();
    await site?.close();
  });

  /** The tournament on a wide screen, where the top bar has Rules and More. */
  const openTournament = async (account) => {
    const page = await openApp(browser, site.url, `/t/${LIVE}`, { phone: false });
    if (account) {
      await signIn(page, account);
      await tapButton(page, "Close"); // The reminder of the own table closes with its cross.
      await freshTree(page, button(page, "Tables"));
    }
    await button(page, "Tables").waitFor();
    return page;
  };

  it("every tab of a tournament shows its content", { timeout: 120_000 }, async () => {
    const page = await openTournament();
    await tapButton(page, "Tables");
    await seeText(page, "Table 1");
    await tapButton(page, "Ranking");
    await button(page, "Share").waitFor();
    // The arrows of the ranking are named after the ranking they open: players, then teams, then the hands.
    await tapButton(page, "Teams");
    await seeText(page, "Aces");
    // From 600 dp the rankings are tabs with an icon and a short name (18-dic-2026): "Chicken" on a desktop.
    await button(page, /Chicken/).waitFor({ timeout: 15_000 }).catch(async (error) => {
      const tabs = await page.getByRole("tab").evaluateAll((nodes) => nodes.map((n) => n.getAttribute("aria-label") || n.textContent));
      throw new Error(`No ranking Chicken among the tabs ${JSON.stringify(tabs)}: ${error.message}`);
    });
    await tapButton(page, "Info");
    await seeText(page, "Eskalerria");
    await seeText(page, "Registration and breakfast");
    // The statistics of the tournament open from the end of Info.
    await scrollUntilVisible(button(page, "Tournament statistics"));
    await tapButton(page, "Tournament statistics");
    await page.waitForTimeout(2000);
    await freshTree(page);
    await seeText(page, "Won by self-draw");
    await seeText(page, "Records");
    await page.context().close();
  });

  it("a table shows its players and hands, and a player opens its tables", { timeout: 120_000 }, async () => {
    const page = await openTournament();
    await tapButton(page, "Tables");
    const table = page.getByRole("button", { name: /^Position 1, Position 2/ }).first();
    await scrollUntilVisible(table);
    await tap(table);
    // The tables open at the round in play, so the table is not always the same: check what every table shows.
    await button(page, "Details").waitFor();
    await seeText(page, "Hands");
    await tapButton(page, "Position 1");
    await page.waitForTimeout(2000);
    // The page of a player is one page: summary, statistics and tables (2026-12-09).
    await freshTree(page);
    await seeText(page, "RANK EVOLUTION");
    await page.context().close();
  });

  it("More opens the draw, the apps and the credits", { timeout: 120_000 }, async () => {
    const page = await openTournament();
    await tapButton(page, "More");
    for (const item of ["Support", "Privacy"]) await button(page, item).waitFor();
    await tapButton(page, "How does the draw work?");
    await seeText(page, "How the draw works");
    await tapButton(page, "Close");

    await freshTree(page, button(page, "More"));
    await tapButton(page, "More");
    await tapButton(page, "Get the app");
    await seeText(page, "MTS apps");
    // The names of the apps, whatever buttons they sit on (one Mac button opens Apple Silicon and Intel, 15-dic).
    for (const app of ["Android", "iOS", "Windows", "Linux", "Mac"]) await seeText(page, app);
    await tapButton(page, "Close");

    await freshTree(page, button(page, "More"));
    await tapButton(page, "More");
    await tapButton(page, "Credits");
    await seeText(page, "By Martin Persson.");
    await page.context().close();
  });

  it("Rules opens the combinations", { timeout: 120_000 }, async () => {
    const page = await openTournament();
    await tapButton(page, "Rules");
    await button(page, "Green Book").waitFor();
    await tapButton(page, "Combinations");
    await page.waitForTimeout(2000);
    await freshTree(page, button(page, "Fold all"));
    await seeText(page, "Pure double chow");
    await button(page, "1 point (13)").waitFor();

    await page.context().close();
  });

  it("Rules opens the penalties", { timeout: 120_000 }, async () => {
    const page = await openTournament();
    await tapButton(page, "Rules");
    await tapButton(page, "Penalties overview");
    await page.waitForTimeout(2000);
    await freshTree(page);
    await seeText(page, "Warning and progressive penalty");
    await page.context().close();
  });

  it("the support form and the page of the apps open by their address", { timeout: 120_000 }, async () => {
    const page = await openApp(browser, site.url, "/support", { phone: false });
    await seeText(page, "Write to us and we will answer you by email.");
    await button(page, "Send").waitFor();
    assert.equal(await page.getByRole("textbox").count() >= 3, true, "the form has its fields");

    await page.goto(`${site.url}/download`);
    await seeText(page, "Get the app");
    // The app of the device of the browser comes first and bigger (WebKit says Mac): only the names are the same.
    for (const app of ["Android", "iOS", "Windows", "Linux", "Mac"]) await seeText(page, app);
    await page.context().close();
  });

  it("a signed-in player sees its tournaments, its stats, its profile and its results", { timeout: 180_000 }, async () => {
    const page = await openApp(browser, site.url, "/", { phone: false });
    await signIn(page, "seated@e2e.test");
    await tapButton(page, "Close"); // The reminder of the own table closes with its cross.
    await freshTree(page, button(page, "Mine"));
    await seeText(page, NAME);
    await seeText(page, "In progress"); // The ribbon "Playing" is drawn, not in the tree.
    await button(page, "Go to my table").waitFor();

    await tapButton(page, "Stats");
    await seeText(page, "Win rate");
    await seeText(page, "Shared tables");

    await freshTree(page, button(page, "Mine"));
    await tapButton(page, "No photo");
    await seeText(page, "Profile");
    // The end of the dialog is out of view: those buttons are only in the tree.
    for (const it of ["Light", "Dark", "System", "Edit photo", "Save", "Delete my account", "Logout"]) {
      const inTree = anyButton(page, it);
      // The dialog fills in while the account loads: wait for the button in the tree, not on screen.
      for (let attempt = 0; attempt < 40 && !(await inTree.count()); attempt++) await page.waitForTimeout(250);
      assert.ok(await inTree.count(), `${it} is in the profile`);
    }
    await tapButton(page, "Close");

    // A player of the tournament opens it on Me, with all the own rounds; the own statistics are in the tab Stats.
    await page.goto(`${site.url}/t/${LIVE}`);
    await button(page, "Me").waitFor();
    await tapButton(page, "Me");
    await seeText(page, "Total points");
    await tapButton(page, "Stats");
    await page.waitForTimeout(2000);
    await freshTree(page);
    await seeText(page, "RANK EVOLUTION");
    assert.match(await screenText(page), /ELENA MARTIN/);
    await page.context().close();
  });
});
