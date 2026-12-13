// Helpers of the web E2E tests. The app draws on a canvas; with `mts.a11y` = `on` in localStorage it also writes its
// accessibility tree in the DOM (playerApp main.kt). The tests find texts and buttons there by role and name, and press
// them with a real mouse click at their place on the canvas (`force`: the canvas lies over the tree).
import assert from "node:assert/strict";
import { chromium, firefox, webkit } from "playwright";

export const PASSWORD = "Passw0rd!-e2e";
export const API = process.env.MTS_E2E_API ?? "http://127.0.0.1:5055";
export const ROOT = process.env.MTS_E2E_WEB_ROOT ?? new URL("../../playerApp/build/dist/wasmJs/productionExecutable", import.meta.url).pathname;
export const ADMIN_ROOT = process.env.MTS_E2E_ADMIN_ROOT ?? new URL("../../adminApp/build/dist/wasmJs/productionExecutable", import.meta.url).pathname;
const TIMEOUT = 30_000;

const openPages = new Set();

/**
 * Saves a screenshot and the accessibility tree of every page still open, in `failures/`. A test closes its pages when
 * it passes, so after a test only the pages of a failure are left. GitHub keeps the folder of a red run.
 */
export async function saveOpenPages(label) {
  const { mkdir, writeFile } = await import("node:fs/promises");
  const folder = new URL("./failures/", import.meta.url).pathname;
  let index = 0;
  for (const page of openPages) {
    await mkdir(folder, { recursive: true });
    const name = `${label.replace(/[^a-z0-9]+/gi, "-").slice(0, 60)}-${index++}`;
    await page.screenshot({ path: `${folder}${name}.png` }).catch(() => {});
    await writeFile(`${folder}${name}.txt`, `${page.url()}\n${await screenText(page)}`).catch(() => {});
    await page.context().close().catch(() => {});
  }
}

/** Puts back the test tournaments that a test changes. */
export async function resetTournaments(...ids) {
  const response = await fetch(`${API}/__e2e/reset?only=${ids.join(",")}`, { method: "POST" });
  assert.equal(response.status, 200, `reset ${ids}: HTTP ${response.status}`);
}

/** The browser of the run: `MTS_E2E_BROWSER` = chromium (the default), webkit (the engine of Safari) or firefox. */
export const BROWSER = process.env.MTS_E2E_BROWSER ?? "chromium";

export async function launch() {
  const engine = { chromium, webkit, firefox }[BROWSER];
  assert.ok(engine, `Unknown MTS_E2E_BROWSER ${BROWSER}`);
  return engine.launch(process.env.MTS_E2E_HEADED ? { headless: false } : {});
}

/**
 * A new page of the app at [path], with the analytics consent already answered (no), the accessibility tree on and
 * the notice of the apps hidden.
 * [phone] gives a phone screen; otherwise a desktop one.
 */
export async function openApp(browser, siteUrl, path = "/", { phone = true } = {}) {
  const context = await browser.newContext(phone ? { viewport: { width: 412, height: 900 }, deviceScaleFactor: 1 } : { viewport: { width: 1280, height: 800 } });
  await context.addInitScript(() => {
    localStorage.setItem("mts.a11y", "on");
    // The notice of the apps on the tournament list of the web covers the sign-in; the tests see the site without it.
    localStorage.setItem("mts.appsNoticeHidden", "1");
  });
  // Only the local site: no Analytics, no App Check and no other Google script. In GitHub those load (here a proxy
  // stops them), and the App Check of the Firebase scripts then holds back every call of the API.
  await context.route((url) => !["127.0.0.1", "localhost"].includes(url.hostname), (route) => route.abort());
  const page = await context.newPage();
  page.setDefaultTimeout(TIMEOUT);
  // A failed call of the API or an error of the page is printed, so a red run in GitHub says why.
  openPages.add(page);
  page.on("close", () => openPages.delete(page));
  page.on("response", (response) => {
    if (response.url().includes("/api/") && (response.status() >= 400 || process.env.MTS_E2E_VERBOSE)) console.log(`# API ${response.status()} ${response.request().method()} ${new URL(response.url()).pathname}`);
  });
  page.on("requestfailed", (request) => {
    // ERR_ABORTED is a request cut by a new page or a closed one; other sites are blocked on purpose (openApp).
    const local = ["127.0.0.1", "localhost"].includes(new URL(request.url()).hostname);
    if (local && request.failure()?.errorText !== "net::ERR_ABORTED") console.log(`# request failed ${request.url()}: ${request.failure()?.errorText}`);
  });
  page.on("pageerror", (error) => console.log(`# page error ${error.message}`));
  page.on("console", (message) => {
    // Blocked sites (openApp) and a warning of the Kotlin runtime are expected.
    const expected = /Failed to load resource: net::ERR_FAILED|Accessing `memory` via `wasmExports`/;
    if (message.type() === "error" && !expected.test(message.text())) console.log(`# console ${message.text().slice(0, 300)}`);
  });
  await page.goto(siteUrl + path);
  await acceptAnalyticsIfAsked(page);
  return page;
}

async function acceptAnalyticsIfAsked(page) {
  const accept = page.getByRole("button", { name: "Accept", exact: true });
  const ready = page.getByRole("button", { name: /^(Sign in|Menu|Profile|Back|Go to my table)$/ }).first();
  await Promise.race([accept.waitFor(), ready.waitFor()]);
  if (await accept.isVisible()) await tap(accept);
}

/**
 * Since Compose 1.13 the web tree also holds the nodes of a screen that are out of view, so a node can be visible to
 * Playwright and still lie below the window: the canvas scrolls under the middle of the page until it is inside.
 */
async function scrollIntoViewport(locator) {
  const page = locator.page();
  const size = page.viewportSize() ?? { width: 800, height: 800 };
  for (let attempt = 0; attempt < 30; attempt++) {
    const box = await locator.boundingBox();
    if (!box || (box.y >= 0 && box.y + box.height <= size.height)) return;
    await page.mouse.move(size.width / 2, size.height / 2);
    await page.mouse.wheel(0, box.y < 0 ? -240 : 240);
    await page.waitForTimeout(300);
  }
}

/** A real click at the place of [locator] on the canvas. */
export async function tap(locator) {
  await locator.waitFor();
  await scrollIntoViewport(locator);
  await locator.click({ force: true });
  // The pointer leaves the place it tapped: a tooltip under it (a flag, an icon) takes the whole accessibility tree of the
  // page while it shows, and hides the dialog that the tap opened.
  const page = locator.page();
  await page.mouse.move(0, (page.viewportSize()?.height ?? 800) / 2);
  // Every button ignores a second press within 500 ms; the next tap may be the same button.
  await page.waitForTimeout(600);
}

/**
 * The control [name] that a tap acts on. Since Compose 1.13 the web tree gives tabs, segmented choices and rows that
 * tick their role (tab, radio, checkbox, switch), where before every clickable node was a button. A dialog is in the
 * tree after the screen under it, which stays in the tree too: the last match is the one on top.
 */
export function anyButton(page, name) {
  const options = { name, exact: typeof name === "string" };
  return ["tab", "radio", "checkbox", "switch"].reduce((found, role) => found.or(page.getByRole(role, options)), page.getByRole("button", options));
}

export const button = (page, name) => anyButton(page, name).last();

export async function tapButton(page, name) {
  await tap(button(page, name));
}

/**
 * Scrolls the list that holds the buttons [near] until the button [name] is in the tree: a lazy list only has the rows
 * in view.
 */
export async function scrollToButton(page, name, near) {
  for (let attempt = 0; attempt < 30; attempt++) {
    if (await button(page, name).count()) return;
    const box = await button(page, near).boundingBox();
    if (box) {
      await page.mouse.move(box.x + box.width / 2, box.y + box.height / 2);
      await page.mouse.wheel(0, 120);
    }
    await page.waitForTimeout(300);
  }
  await button(page, name).waitFor();
}

/**
 * Scrolls the screen under the middle of the page until [locator] shows: a button below the fold of a long screen is in
 * the tree but hidden until the list brings it into view. It scrolls only when the button does not show within 10 s.
 */
export async function scrollUntilVisible(locator, delta = 240) {
  // First give the screen time to load: a scroll hides the header of some lists (HideOnScrollTabs), with its buttons.
  try {
    await locator.waitFor({ timeout: 10_000 });
    return;
  } catch {}
  const page = locator.page();
  const size = page.viewportSize() ?? { width: 800, height: 800 };
  for (let attempt = 0; attempt < 30; attempt++) {
    if (await locator.isVisible()) return;
    await page.mouse.move(size.width / 2, size.height / 2);
    await page.mouse.wheel(0, delta);
    await page.waitForTimeout(300);
  }
  await locator.waitFor();
}

/** Waits until [text] is somewhere in the accessibility tree. */
export async function seeText(page, text, timeout = TIMEOUT) {
  // The text nodes of the tree have no size, so Playwright never takes them as visible: read the tree instead.
  const end = Date.now() + timeout;
  let tree = "";
  while (Date.now() < end) {
    tree = await screenText(page);
    if (tree.includes(text)) return;
    await page.waitForTimeout(250);
  }
  assert.fail(`"${text}" is not on screen\n${tree}`);
}

export async function notSeeText(page, text) {
  assert.equal(await page.getByText(text).count(), 0, `"${text}" should not be on screen`);
}

/** Types [value] in the field at [index] of the screen (0 = first text field). */
export async function typeIn(page, index, value) {
  // Since Compose 1.13 the screen under a dialog stays in the tree: count the fields of the dialog on top.
  const dialogs = page.getByRole("dialog");
  const scope = (await dialogs.count()) ? dialogs.last() : page;
  const field = scope.getByRole("textbox").nth(index);
  await tap(field);
  // Compose 1.13 on the web loses keys sent all at once right after the focus: a moment for the field, then a key at a
  // time at the pace of a fast typist.
  await page.waitForTimeout(300);
  await page.keyboard.type(value, { delay: 40 });
  // The app takes the text on the next frames; a button that depends on it is enabled a moment later.
  await page.waitForTimeout(500);
}

export async function signIn(page, email) {
  await tapButton(page, "Sign in");
  await typeIn(page, 0, email);
  await typeIn(page, 1, PASSWORD);
  await page.keyboard.press("Enter");
}

/**
 * Signs in [email] on the site (one sign-in for both apps) and opens the admin app on [routes], the screens it would
 * restore after a reload (adminApp RoutePersistence), from the first to the last. Opening a screen this way gives it a
 * fresh accessibility tree: after several screens and dialogs Compose keeps showing an old one.
 */
export async function openAdmin(browser, siteUrl, email, routes) {
  const page = await openApp(browser, siteUrl, "/", { phone: false });
  await signIn(page, email);
  await page.waitForTimeout(3000);
  await page.evaluate((value) => sessionStorage.setItem("adminApp.routes", value), routes.join("\n"));
  await page.goto(`${siteUrl}/admin/`);
  return page;
}

/**
 * Compose for the web leaves the accessibility tree of a closed dialog or menu in the DOM (Compose Multiplatform
 * 1.12): the screen behind it does not come back to the tree. A reload draws the screen again with a fresh tree; the
 * app keeps the screen of the address and the session.
 */
export async function freshTree(page, ready) {
  await page.reload();
  await acceptAnalyticsIfAsked(page);
  if (ready) await ready.waitFor();
}

/** The text of the accessibility tree, for a message when a test fails. */
export async function screenText(page) {
  return page.locator("body").ariaSnapshot().catch((error) => String(error));
}
