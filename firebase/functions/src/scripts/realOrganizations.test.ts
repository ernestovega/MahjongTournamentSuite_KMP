import assert from "node:assert/strict";
import { existsSync } from "node:fs";
import { test } from "node:test";

import { parseWebsite } from "../services/organizationsService";
import { sharp } from "../services/lazyModules";
import { mainColorOf, REAL_ORGANIZATIONS, REPLACED_SEED_ORGANIZATIONS, realLogoAsset } from "./realOrganizations";

const solid = (r: number, g: number, b: number, alpha = 255) => sharp()({
  create: { width: 20, height: 20, channels: 4, background: { r, g, b, alpha: alpha / 255 } },
}).png().toBuffer();

const luminance = (hex: string) => [1, 3, 5]
  .map((start) => parseInt(hex.slice(start, start + 2), 16) / 255)
  .map((value) => (value <= 0.03928 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4))
  .reduce((sum, value, index) => sum + value * [0.2126, 0.7152, 0.0722][index], 0);

test("the associations have unique ids and names, a valid web site and a known type", () => {
  assert.equal(new Set(REAL_ORGANIZATIONS.map((item) => item.id)).size, REAL_ORGANIZATIONS.length);
  assert.equal(new Set(REAL_ORGANIZATIONS.map((item) => item.name.toLowerCase())).size, REAL_ORGANIZATIONS.length);
  for (const organization of REAL_ORGANIZATIONS) {
    assert.match(organization.id, /^[a-z0-9-]+$/);
    assert.ok(["CLUB", "FEDERATION"].includes(organization.type));
    assert.equal(parseWebsite(organization.website).startsWith("http"), true, organization.id);
    if (organization.primaryColor) assert.match(organization.primaryColor, /^#[0-9A-F]{6}$/);
  }
});

test("every replaced test organization goes to an association of the list", () => {
  const ids = new Set(REAL_ORGANIZATIONS.map((item) => item.id));
  for (const target of Object.values(REPLACED_SEED_ORGANIZATIONS)) assert.ok(ids.has(target), target);
});

test("the Asturias logo is in the assets, small", async () => {
  const asset = realLogoAsset("mahjong-asturias");
  assert.ok(existsSync(asset));
  const meta = await sharp()(asset).metadata();
  assert.ok((meta.width ?? 0) <= 256 && (meta.height ?? 0) <= 256);
});

test("the main color of a logo is its strong color, dark enough for white text", async () => {
  const navy = await mainColorOf(await solid(0x1b, 0x3a, 0x7a));
  assert.equal(navy, "#1B3A7A");
  const yellow = await mainColorOf(await solid(0xff, 0xd0, 0x00));
  assert.ok(yellow != null && luminance(yellow) <= 0.183, String(yellow));
  assert.ok(yellow != null && parseInt(yellow.slice(1, 3), 16) > parseInt(yellow.slice(5, 7), 16), "it stays yellowish");
});

test("white, black, gray and transparent logos have no main color", async () => {
  assert.equal(await mainColorOf(await solid(255, 255, 255)), null);
  assert.equal(await mainColorOf(await solid(0, 0, 0)), null);
  assert.equal(await mainColorOf(await solid(128, 128, 128)), null);
  assert.equal(await mainColorOf(await solid(200, 0, 0, 0)), null);
});
