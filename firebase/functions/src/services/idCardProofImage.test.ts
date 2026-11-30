import assert from "node:assert/strict";
import { describe, it } from "node:test";

import { buildIdCardProofPdf, CARD_HEIGHT, CARD_WIDTH } from "./idCardsService";
import { PROOF_IMAGE_GAP, PROOF_IMAGE_SCALE, renderIdCardProofImage } from "./idCardProofImage";
import { sharp } from "./lazyModules";

describe("ID card proof image", () => {
  it("shows the front over the back of the proof PDF, in colour", async () => {
    const pdf = await buildIdCardProofPdf({
      shortName: "OPEN",
      year: "2026",
      primaryColor: "#112233",
      roundSchedules: [{ roundId: 1, date: "2026-10-01", startTime: "10:00" }],
    });
    const png = await renderIdCardProofImage(pdf);
    const { width, height } = await sharp()(png).metadata();
    const side = Math.ceil(CARD_HEIGHT * PROOF_IMAGE_SCALE);
    assert.equal(width, Math.ceil(CARD_WIDTH * PROOF_IMAGE_SCALE));
    assert.equal(height, side * 2 + PROOF_IMAGE_GAP);
    // The band at the top of the front has the colour of the tournament.
    const { data } = await sharp()(png).extract({ left: 5, top: 5, width: 1, height: 1 }).raw().toBuffer({ resolveWithObject: true });
    assert.deepEqual([...data.subarray(0, 3)], [0x11, 0x22, 0x33]);
    // The gap between the two sides is transparent.
    const gap = await sharp()(png).ensureAlpha().extract({ left: 5, top: side + 2, width: 1, height: 1 }).raw().toBuffer();
    assert.equal(gap[3], 0);
  });
});
