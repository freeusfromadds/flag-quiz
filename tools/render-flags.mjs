// Renders the flag SVGs into the WebP images the app bundles, each in its
// official aspect ratio, and computes which flags look alike and their colours.
//
// Sources:
//   svg-country-flags (public domain, taken from Wikipedia): most flags, with
//     their real proportions.
//   flag-icons (MIT): flags that changed after svg-country-flags was last
//     updated (see OVERRIDES). Those are drawn into the official proportions.
//
// You only need this when you add a country or want to update the flags.
//
// Usage (from the repository root):
//   npm install --no-save svg-country-flags@1.2.10 flag-icons@7.8.0 playwright
//   node tools/render-flags.mjs
//
// Writes:
//   app/src/main/assets/flags/<code>.webp
//   core/src/main/kotlin/.../AutoLookalikes.kt   (generated, do not edit)
//   core/src/main/kotlin/.../ColourCompositions.kt (generated, do not edit)

import { chromium } from "playwright";
import fs from "node:fs";
import path from "node:path";
import { createRequire } from "node:module";

const root = path.resolve(path.dirname(new URL(import.meta.url).pathname), "..");
const require = createRequire(path.join(root, "package.json"));
const mainDir = path.join(path.dirname(require.resolve("svg-country-flags/package.json")), "svg");
const iconsDir = path.join(path.dirname(require.resolve("flag-icons/package.json")), "flags", "4x3");

// Flags whose design changed after svg-country-flags 1.2.10. They are taken
// from flag-icons (drawn at 4:3) and fitted to the official proportions:
// "stretch" scales the drawing, "crop" cuts equal amounts off top and bottom.
const OVERRIDES = {
  sy: "stretch", // Syria, new flag adopted 2025
  kg: "crop",    // Kyrgyzstan, straight sun rays since 2023
};

const countriesKt = fs.readFileSync(
  path.join(root, "core/src/main/kotlin/io/github/freeusfromadds/flagquiz/core/Countries.kt"),
  "utf8",
);
const codes = [...countriesKt.matchAll(/Country\("([a-z]{2})"/g)].map((m) => m[1]);

const outDir = path.join(root, "app/src/main/assets/flags");
fs.mkdirSync(outDir, { recursive: true });

const H = 480;            // every flag is 480 px tall; width follows its proportions
const GW = 16, GH = 12;   // tiny grid used to compare flags

// Set CHROMIUM_PATH to use an existing Chromium instead of `npx playwright install`.
const browser = await chromium.launch(
  process.env.CHROMIUM_PATH ? { executablePath: process.env.CHROMIUM_PATH } : {},
);
const page = await browser.newPage();
await page.setContent("<canvas id=c></canvas>");

const signatures = {};
const compositions = {};
for (const code of codes) {
  const svg = fs.readFileSync(path.join(mainDir, `${code}.svg`), "utf8");
  const override = OVERRIDES[code];
  const art = override ? fs.readFileSync(path.join(iconsDir, `${code}.svg`), "utf8") : svg;
  const result = await page.evaluate(async ({ svg, art, override, H, GW, GH }) => {
    const load = async (text) => {
      const img = new Image();
      img.src = "data:image/svg+xml;base64," + btoa(unescape(encodeURIComponent(text)));
      await img.decode();
      return img;
    };
    const official = await load(svg); // gives the proportions
    const ratio = official.naturalWidth / official.naturalHeight;
    const W = Math.round(H * ratio);
    const img = override ? await load(art) : official;
    const c = document.getElementById("c");
    c.width = W; c.height = H;
    const ctx = c.getContext("2d");
    ctx.clearRect(0, 0, W, H);
    if (override === "crop") {
      // flag-icons drawings are 4:3. Draw at full size first, then crop.
      const full = document.createElement("canvas");
      full.width = 1280; full.height = 960;
      full.getContext("2d").drawImage(img, 0, 0, 1280, 960);
      const sh = 1280 / ratio;
      ctx.drawImage(full, 0, (960 - sh) / 2, 1280, sh, 0, 0, W, H);
    } else {
      ctx.drawImage(img, 0, 0, W, H);
    }
    const webp = c.toDataURL("image/webp", 0.92);
    const s = document.createElement("canvas");
    s.width = GW; s.height = GH;
    const sctx = s.getContext("2d");
    sctx.imageSmoothingQuality = "high";
    sctx.drawImage(c, 0, 0, GW, GH);
    // Colour composition: the flag's flat colours and how much area each covers.
    // Flat colours are the exact RGB values that cover many pixels; edge
    // (anti-aliasing) pixels are rare and get folded into the nearest colour.
    const d = ctx.getImageData(0, 0, W, H).data;
    const hist = new Map();
    let opaque = 0;
    for (let i = 0; i < d.length; i += 4) {
      if (d[i + 3] < 128) continue; // transparent (e.g. around Nepal's flag)
      opaque++;
      const k = (d[i] << 16) | (d[i + 1] << 8) | d[i + 2];
      hist.set(k, (hist.get(k) || 0) + 1);
    }
    const rgb = (k) => [(k >> 16) & 255, (k >> 8) & 255, k & 255];
    const dist2 = (a, b) => (a[0] - b[0]) ** 2 + (a[1] - b[1]) ** 2 + (a[2] - b[2]) ** 2;
    const palette = [];
    const isBlend = (c) => palette.some((p, i) => palette.some((q, j) => {
      if (j <= i) return false;
      const v = [q[0] - p[0], q[1] - p[1], q[2] - p[2]];
      const len2 = v[0] ** 2 + v[1] ** 2 + v[2] ** 2;
      const t = ((c[0] - p[0]) * v[0] + (c[1] - p[1]) * v[1] + (c[2] - p[2]) * v[2]) / len2;
      if (t < 0.1 || t > 0.9) return false;
      return dist2(c, [p[0] + t * v[0], p[1] + t * v[1], p[2] + t * v[2]]) < 20 * 20;
    }));
    for (const [k, n] of [...hist].sort((a, b) => b[1] - a[1])) {
      if (n < opaque * 0.004) break;
      const c = rgb(k);
      if (palette.some((p) => dist2(p, c) <= 48 * 48)) continue;
      // A small colour that is a mix of two flag colours is an edge between
      // them (e.g. thin stripes that don't line up with pixels), not a real colour.
      if (n < opaque * 0.03 && isBlend(c)) continue;
      palette.push(c);
    }
    const counts = palette.map(() => 0);
    for (const [k, n] of hist) {
      const c = rgb(k);
      let best = 0;
      for (let j = 1; j < palette.length; j++) if (dist2(palette[j], c) < dist2(palette[best], c)) best = j;
      counts[best] += n;
    }
    let colours = palette.map((c, j) => ({ c, f: counts[j] / opaque })).filter((x) => x.f >= 0.01);
    const sum = colours.reduce((a, x) => a + x.f, 0);
    colours = colours.map((x) => ({ c: x.c, f: x.f / sum })).sort((a, b) => b.f - a.f);

    return { webp, colours, px: Array.from(sctx.getImageData(0, 0, GW, GH).data) };
  }, { svg, art, override, H, GW, GH });
  fs.writeFileSync(path.join(outDir, `${code}.webp`), Buffer.from(result.webp.split(",")[1], "base64"));
  signatures[code] = result.px;
  compositions[code] = result.colours;
}
await browser.close();

// Nearest neighbours by colour layout (sRGB -> rough perceptual weighting).
function dist(a, b) {
  let d = 0;
  for (let i = 0; i < a.length; i += 4) {
    const dr = a[i] - b[i], dg = a[i + 1] - b[i + 1], db = a[i + 2] - b[i + 2];
    d += 2 * dr * dr + 4 * dg * dg + 3 * db * db;
  }
  return d;
}
const NEIGHBOURS = 6;
const lines = codes.map((c) => {
  const near = codes
    .filter((o) => o !== c)
    .map((o) => [o, dist(signatures[c], signatures[o])])
    .sort((x, y) => x[1] - y[1])
    .slice(0, NEIGHBOURS)
    .map(([o]) => `"${o}"`);
  return `        "${c}" to listOf(${near.join(", ")}),`;
});

const kt = `package io.github.freeusfromadds.flagquiz.core

// GENERATED by tools/render-flags.mjs. Do not edit by hand.
// For each flag, the flags whose colour layout is closest to it.
// Hard mode uses these only after the hand-picked groups in Lookalikes.kt.
internal val autoLookalikes: Map<String, List<String>> = mapOf(
${lines.join("\n")}
)
`;
fs.writeFileSync(
  path.join(root, "core/src/main/kotlin/io/github/freeusfromadds/flagquiz/core/AutoLookalikes.kt"),
  kt,
);
const hex = (c) => "0xFF" + c.map((v) => v.toString(16).padStart(2, "0").toUpperCase()).join("");
const colourLines = codes.map((c) => {
  const slices = compositions[c].map((x) => `ColourShare(${hex(x.c)}, ${x.f.toFixed(4)}f)`);
  return `        "${c}" to listOf(${slices.join(", ")}),`;
});
fs.writeFileSync(
  path.join(root, "core/src/main/kotlin/io/github/freeusfromadds/flagquiz/core/ColourCompositions.kt"),
  `package io.github.freeusfromadds.flagquiz.core

// GENERATED by tools/render-flags.mjs. Do not edit by hand.
// Each flag's main colours (ARGB) and the share of the flag's area they cover,
// largest first. Colours under 1% of the area are left out.
internal val colourCompositions: Map<String, List<ColourShare>> = mapOf(
${colourLines.join("\n")}
)
`,
);
console.log(`Rendered ${codes.length} flags into ${path.relative(root, outDir)}`);
