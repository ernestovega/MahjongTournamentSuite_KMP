import { pdfjs, napiCanvas } from "./lazyModules";

/** Pixels for each point of the card (a card is 242.88 × 153 pt), enough for a sharp preview on a phone or a PC. */
export const PROOF_IMAGE_SCALE = 2;
/** The space between the front and the back, in pixels. */
export const PROOF_IMAGE_GAP = 16;

/**
 * The pages of the proof PDF ([pdf]: the front, and the back when there is one) as one PNG, one under the other, with
 * a transparent gap between them. The image comes from the same PDF that gets printed, so the preview never differs.
 */
export async function renderIdCardProofImage(pdf: Buffer): Promise<Buffer> {
  const { getDocument } = await pdfjs();
  const { createCanvas } = napiCanvas();
  const document = await getDocument({
    data: new Uint8Array(pdf),
    disableFontFace: true,
    useSystemFonts: false,
    isEvalSupported: false,
  }).promise;
  try {
    const pages = [];
    for (let number = 1; number <= document.numPages; number++) {
      const page = await document.getPage(number);
      const viewport = page.getViewport({ scale: PROOF_IMAGE_SCALE });
      const canvas = createCanvas(Math.ceil(viewport.width), Math.ceil(viewport.height));
      // pdf.js types the context as the browser's; the one of @napi-rs/canvas draws the same calls.
      await page.render({ canvasContext: canvas.getContext("2d") as never, viewport, canvas: canvas as never }).promise;
      pages.push(canvas);
    }
    const width = Math.max(1, ...pages.map((page) => page.width));
    const height = Math.max(1, pages.reduce((sum, page) => sum + page.height, 0) + PROOF_IMAGE_GAP * Math.max(0, pages.length - 1));
    const image = createCanvas(width, height);
    const context = image.getContext("2d");
    let top = 0;
    for (const page of pages) {
      context.drawImage(page, (width - page.width) / 2, top);
      top += page.height + PROOF_IMAGE_GAP;
    }
    return image.toBuffer("image/png");
  } finally {
    await document.destroy();
  }
}
