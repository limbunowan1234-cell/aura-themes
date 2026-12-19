// Premium "Ink Coast" wallpapers, designed as layered SVG (ink filters, paper grain, gold leaf)
// and rendered with headless Chromium. Original artwork for Aura Themes.
// Usage: node tools/gen/premium/ink_coast.mjs [--preview]
import { createRequire } from 'node:module';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const require = createRequire(import.meta.url);
const { chromium } = require('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../../..');
const W = 1179, H = 2556;

// Small seeded PRNG so every render is identical.
function rng(seed) {
  let s = seed >>> 0;
  return () => ((s = (s * 1664525 + 1013904223) >>> 0) / 4294967296);
}

function cliffPath(r) {
  // Right-side cliff: sheer, ledged edge from the top down to the surf line.
  const pts = [[W + 40, -20], [820, -20]];
  let x = 820, y = -20;
  while (y < 1330) {
    y += 40 + r() * 70;
    x += (r() - 0.6) * 40 - (y > 800 ? 10 : 0);
    x = Math.max(520, x);
    if (r() < 0.18) { pts.push([x, y]); x -= 20 + r() * 50; } // ledge
    pts.push([x, y]);
  }
  pts.push([x - 60, 1390], [x - 160, 1430], [W + 40, 1450]);
  return 'M' + pts.map((p) => p.map((v) => v.toFixed(1)).join(' ')).join(' L') + ' Z';
}

function farCliff(r, base, height, x0, x1) {
  let d = `M${x0} ${base}`;
  const n = 14;
  for (let i = 0; i <= n; i++) {
    const x = x0 + ((x1 - x0) * i) / n;
    const t = i / n;
    const y = base - height * Math.sin(Math.PI * Math.min(1, t * 1.15)) * (0.7 + r() * 0.3);
    d += ` L${x.toFixed(1)} ${y.toFixed(1)}`;
  }
  return d + ` L${x1} ${base} Z`;
}

function strokes(r, n, y0, y1, xMin, xMax, wMin, wMax, hMin, hMax) {
  const out = [];
  for (let i = 0; i < n; i++) {
    const y = y0 + (y1 - y0) * r();
    const w = wMin + (wMax - wMin) * r();
    const x = xMin + (xMax - xMin - w) * r();
    const h = hMin + (hMax - hMin) * r();
    const tilt = -4 + r() * 2.5; // surf runs slightly diagonally
    out.push({ x, y, w, h, tilt, o: 0.35 + r() * 0.6 });
  }
  return out;
}

function svg({ night }) {
  const r = rng(night ? 77 : 41);
  const paper = night ? '#16171c' : '#ece6da';
  const ink = night ? '#040405' : '#0c0c0d';
  const wash = night ? '#4a4a50' : '#77736c';
  const foam = night ? '#d9d2c4' : '#fbf8f2';
  const gold = '#cbb68a';
  const flip = night ? `transform="translate(${W} 0) scale(-1 1)"` : '';

  const sea = strokes(r, 70, 1330, 1980, -80, W + 80, 160, 900, 6, 26)
    .map((s) => `<rect x="${s.x.toFixed(0)}" y="${s.y.toFixed(0)}" width="${s.w.toFixed(0)}" height="${s.h.toFixed(0)}" rx="${(s.h / 2).toFixed(1)}"
      transform="rotate(${s.tilt.toFixed(2)} ${(s.x + s.w / 2).toFixed(0)} ${s.y.toFixed(0)})" fill="${wash}" opacity="${(s.o * (0.4 + (s.y - 1330) / 900)).toFixed(2)}"/>`).join('');
  const surf = strokes(r, 46, 1360, 1900, 120, W + 60, 120, 620, 3, 12)
    .map((s) => `<rect x="${s.x.toFixed(0)}" y="${s.y.toFixed(0)}" width="${s.w.toFixed(0)}" height="${s.h.toFixed(0)}" rx="${(s.h / 2).toFixed(1)}"
      transform="rotate(${(s.tilt - 1).toFixed(2)} ${(s.x + s.w / 2).toFixed(0)} ${s.y.toFixed(0)})" fill="${foam}" opacity="${s.o.toFixed(2)}"/>`).join('');
  const spray = Array.from({ length: 420 }, () => {
    const a = r() * Math.PI, d = Math.pow(r(), 1.8) * 330;
    const x = 640 + Math.cos(a) * d * 1.3, y = 1420 - Math.sin(a) * d * 0.9;
    return `<circle cx="${x.toFixed(1)}" cy="${y.toFixed(1)}" r="${(0.8 + r() * 3.2).toFixed(1)}" fill="${foam}" opacity="${(0.25 + r() * 0.7).toFixed(2)}"/>`;
  }).join('');
  const rocks = Array.from({ length: 9 }, () => {
    const x = 560 + r() * 560, y = 1440 + r() * 230, w = 40 + r() * 120, h = 18 + r() * 40;
    return `<ellipse cx="${x.toFixed(0)}" cy="${y.toFixed(0)}" rx="${w.toFixed(0)}" ry="${h.toFixed(0)}" fill="${ink}"/>`;
  }).join('');
  const leaf = Array.from({ length: 14 }, () => {
    const x = 40 + r() * 480, y = 200 + r() * 850, s = 3 + r() * 10;
    const pts = Array.from({ length: 5 }, (_, i) => {
      const a = (i / 5) * Math.PI * 2 + r();
      return `${(x + Math.cos(a) * s * (0.5 + r())).toFixed(1)},${(y + Math.sin(a) * s * (0.5 + r())).toFixed(1)}`;
    }).join(' ');
    return `<polygon points="${pts}" fill="url(#gold)" opacity="${(0.55 + r() * 0.45).toFixed(2)}"/>`;
  }).join('');

  return `<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}">
<defs>
  <filter id="grain" x="0" y="0" width="100%" height="100%">
    <feTurbulence type="fractalNoise" baseFrequency="0.9" numOctaves="3" seed="3" result="n"/>
    <feColorMatrix type="saturate" values="0"/>
    <feComponentTransfer><feFuncA type="table" tableValues="0 ${night ? 0.07 : 0.11}"/></feComponentTransfer>
  </filter>
  <filter id="blotch" x="0" y="0" width="100%" height="100%">
    <feTurbulence type="fractalNoise" baseFrequency="0.0025" numOctaves="4" seed="9"/>
    <feColorMatrix type="matrix" values="0 0 0 0 ${night ? 0.25 : 0.55}  0 0 0 0 ${night ? 0.22 : 0.48}  0 0 0 0 ${night ? 0.2 : 0.36}  0 0 0 0.35 -0.08"/>
  </filter>
  <filter id="brush" x="-5%" y="-5%" width="110%" height="110%">
    <feTurbulence type="fractalNoise" baseFrequency="0.012 0.06" numOctaves="4" seed="5" result="t"/>
    <feDisplacementMap in="SourceGraphic" in2="t" scale="34" xChannelSelector="R" yChannelSelector="G"/>
  </filter>
  <filter id="cliffTex" x="-5%" y="-2%" width="110%" height="104%">
    <feTurbulence type="fractalNoise" baseFrequency="0.02 0.004" numOctaves="5" seed="11" result="t"/>
    <feDisplacementMap in="SourceGraphic" in2="t" scale="42" xChannelSelector="R" yChannelSelector="G" result="d"/>
    <feTurbulence type="fractalNoise" baseFrequency="0.035 0.0022" numOctaves="4" seed="21" result="s"/>
    <feColorMatrix in="s" type="matrix" values="0 0 0 0 1  0 0 0 0 1  0 0 0 0 1  1.6 0 0 0 -0.78" result="scr"/>
    <feComposite in="scr" in2="d" operator="in" result="scr2"/>
    <feComponentTransfer in="scr2" result="scr3"><feFuncA type="linear" slope="${night ? 0.1 : 0.13}"/></feComponentTransfer>
    <feMerge><feMergeNode in="d"/><feMergeNode in="scr3"/></feMerge>
  </filter>
  <filter id="wash" x="-10%" y="-10%" width="120%" height="120%">
    <feTurbulence type="fractalNoise" baseFrequency="0.01" numOctaves="3" seed="4" result="t"/>
    <feDisplacementMap in="SourceGraphic" in2="t" scale="60"/>
    <feGaussianBlur stdDeviation="6"/>
  </filter>
  <filter id="dry" x="-5%" y="-20%" width="110%" height="140%">
    <feTurbulence type="fractalNoise" baseFrequency="0.006 0.05" numOctaves="4" seed="8" result="t"/>
    <feDisplacementMap in="SourceGraphic" in2="t" scale="70" result="d"/>
    <feTurbulence type="fractalNoise" baseFrequency="0.0035 0.07" numOctaves="3" seed="15" result="b"/>
    <feColorMatrix in="b" type="matrix" values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  0 0 0 -4 2.6" result="m"/>
    <feComposite in="d" in2="m" operator="in"/>
  </filter>
  <filter id="soft"><feGaussianBlur stdDeviation="1.4"/></filter>
  <filter id="mist" x="-50%" y="-300%" width="200%" height="700%"><feGaussianBlur stdDeviation="40"/></filter>
  <radialGradient id="sun" cx="50%" cy="50%" r="50%">
    <stop offset="0" stop-color="${gold}" stop-opacity="${night ? 0.95 : 0.55}"/>
    <stop offset="0.62" stop-color="${gold}" stop-opacity="${night ? 0.85 : 0.35}"/>
    <stop offset="1" stop-color="${gold}" stop-opacity="0"/>
  </radialGradient>
  <linearGradient id="gold" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="#f3e3b5"/><stop offset="0.5" stop-color="#cbb68a"/><stop offset="1" stop-color="#8f7647"/>
  </linearGradient>
  <linearGradient id="fadeSea" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0" stop-color="${paper}" stop-opacity="0"/><stop offset="1" stop-color="${paper}" stop-opacity="${night ? 0.0 : 0.25}"/>
  </linearGradient>
</defs>
<rect width="${W}" height="${H}" fill="${paper}"/>
<rect width="${W}" height="${H}" filter="url(#blotch)"/>
<g ${flip}>
  <circle cx="300" cy="520" r="${night ? 120 : 170}" fill="url(#sun)"/>
  ${night ? `<circle cx="300" cy="520" r="96" fill="#ece6da" opacity="0.92"/><circle cx="300" cy="520" r="96" filter="url(#grain)"/>` : ''}
  <g filter="url(#wash)" opacity="${night ? 0.5 : 0.22}"><path d="${farCliff(r, 1340, 380, -60, 520)}" fill="${wash}"/></g>
  <g filter="url(#wash)" opacity="${night ? 0.65 : 0.35}"><path d="${farCliff(r, 1350, 230, 160, 760)}" fill="${wash}"/></g>
  <ellipse cx="600" cy="1300" rx="700" ry="110" fill="${paper}" opacity="0.65" filter="url(#mist)"/>
  <g filter="url(#brush)">${sea}</g>
  <g filter="url(#cliffTex)"><path d="${cliffPath(r)}" fill="${ink}"/></g>
  <g filter="url(#brush)">${rocks}</g>
  <ellipse cx="760" cy="1430" rx="420" ry="70" fill="${foam}" opacity="0.55" filter="url(#mist)"/>
  <g filter="url(#brush)">${surf}</g>
  <g filter="url(#soft)">${spray}</g>
  <rect y="1300" width="${W}" height="700" fill="url(#fadeSea)"/>
  <g filter="url(#dry)">
    <path d="M-80 2040 C 200 1980, 520 2010, 760 1955 S 1150 1900, 1290 1890 L 1290 2700 L -80 2700 Z" fill="${night ? '#000000' : ink}"/>
  </g>
  <path d="M-80 2110 C 260 2060, 600 2080, 1290 1990 L 1290 2700 L -80 2700 Z" fill="${night ? '#000000' : ink}"/>
  ${leaf}
</g>
<rect width="${W}" height="${H}" filter="url(#grain)"/>
</svg>`;
}

const preview = process.argv.includes('--preview');
const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: W, height: H }, deviceScaleFactor: 1 });
for (const [id, night] of [['ink-coast', false], ['ink-coast-night', true]]) {
  await page.setContent(`<body style="margin:0">${svg({ night })}</body>`);
  const out = preview
    ? path.join(process.env.PREVIEW_DIR ?? '/tmp', `${id}.png`)
    : path.join(root, 'tools/gen/premium/out', `${id}.png`);
  await page.screenshot({ path: out, clip: { x: 0, y: 0, width: W, height: H } });
  console.log('wrote', out);
}
await browser.close();
