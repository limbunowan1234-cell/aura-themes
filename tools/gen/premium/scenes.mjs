// Premium theme wallpapers (home + lock for every theme), designed as layered SVG and rendered
// with headless Chromium. Original artwork for Aura Themes.
// Usage: node tools/gen/premium/scenes.mjs [themeId ...] [--preview DIR]
import { createRequire } from 'node:module';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const require = createRequire(import.meta.url);
const { chromium } = require('playwright');
const here = path.dirname(fileURLToPath(import.meta.url));
const W = 1179, H = 2556;

// ---------------------------------------------------------------- helpers
function rng(seed) {
  let s = seed >>> 0;
  return () => ((s = (s * 1664525 + 1013904223) >>> 0) / 4294967296);
}
const f1 = (v) => v.toFixed(1);
function noise1d(r, n = 64) {
  const g = Array.from({ length: n + 1 }, r);
  return (x) => {
    const xi = Math.floor(x) % n, xf = x - Math.floor(x), u = xf * xf * (3 - 2 * xf);
    return g[xi] + (g[xi + 1] - g[xi]) * u;
  };
}
function fbm(nz, x, oct = 5) {
  let t = 0, a = 1, norm = 0, f = 1;
  for (let i = 0; i < oct; i++) { t += a * nz(x * f + i * 7.3); norm += a; a *= 0.5; f *= 2; }
  return t / norm;
}
function mix(a, b, t) {
  const p = (h) => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16));
  const A = p(a), B = p(b);
  return '#' + A.map((v, i) => Math.round(v + (B[i] - v) * t).toString(16).padStart(2, '0')).join('');
}
function ridge(r, base, amp, freq, ridged = true) {
  const nz = noise1d(r), off = r() * 40;
  let d = `M-40 ${H + 40} L-40 ${f1(base)}`;
  for (let x = -40; x <= W + 40; x += 12) {
    let v = fbm(nz, off + (x / W) * freq);
    if (ridged) v = 1 - Math.abs(2 * v - 1);
    d += ` L${x} ${f1(base - v * amp)}`;
  }
  return d + ` L${W + 40} ${H + 40} Z`;
}
const sky = (id, stops) => `<linearGradient id="${id}" x1="0" y1="0" x2="0" y2="1">${stops
  .map(([o, c, a = 1]) => `<stop offset="${o}" stop-color="${c}" stop-opacity="${a}"/>`).join('')}</linearGradient>`;
const glowDisc = (cx, cy, rr, color, core, a = 0.55) => `
  <circle cx="${cx}" cy="${cy}" r="${rr * 4}" fill="${color}" opacity="${a * 0.35}" filter="url(#bigblur)"/>
  <circle cx="${cx}" cy="${cy}" r="${rr * 1.8}" fill="${color}" opacity="${a * 0.5}" filter="url(#blur)"/>
  <circle cx="${cx}" cy="${cy}" r="${rr}" fill="${core}"/>`;
function stars(r, n, y1, color = '#ffffff', big = 0) {
  let s = '';
  for (let i = 0; i < n; i++) {
    const x = r() * W, y = r() * y1, rad = Math.pow(r(), 3) * 2.6 + 0.4;
    s += `<circle cx="${f1(x)}" cy="${f1(y)}" r="${f1(rad)}" fill="${color}" opacity="${f1(0.35 + r() * 0.65)}"/>`;
  }
  for (let i = 0; i < big; i++) {
    const x = r() * W, y = r() * y1, L = 14 + r() * 22;
    s += `<g opacity="0.9" filter="url(#soft)"><path d="M${f1(x - L)} ${f1(y)} L${f1(x + L)} ${f1(y)} M${f1(x)} ${f1(y - L)} L${f1(x)} ${f1(y + L)}" stroke="${color}" stroke-width="1.6"/><circle cx="${f1(x)}" cy="${f1(y)}" r="3" fill="${color}"/></g>`;
  }
  return s;
}
function leaf(r, n, x0, x1, y0, y1, fill = 'url(#gold)') {
  let s = '';
  for (let i = 0; i < n; i++) {
    const x = x0 + r() * (x1 - x0), y = y0 + r() * (y1 - y0), sz = 3 + r() * 10;
    const pts = Array.from({ length: 5 }, (_, k) => {
      const a = (k / 5) * Math.PI * 2 + r();
      return `${f1(x + Math.cos(a) * sz * (0.5 + r()))},${f1(y + Math.sin(a) * sz * (0.5 + r()))}`;
    }).join(' ');
    s += `<polygon points="${pts}" fill="${fill}" opacity="${f1(0.55 + r() * 0.45)}"/>`;
  }
  return s;
}
function birds(r, n, x0, y0, color) {
  let s = '';
  for (let i = 0; i < n; i++) {
    const x = x0 + r() * 260, y = y0 + r() * 160, w = 9 + r() * 10;
    s += `<path d="M${f1(x - w)} ${f1(y)} Q${f1(x - w / 2)} ${f1(y - w * 0.55)} ${f1(x)} ${f1(y)} Q${f1(x + w / 2)} ${f1(y - w * 0.55)} ${f1(x + w)} ${f1(y)}" fill="none" stroke="${color}" stroke-width="2.2" stroke-linecap="round"/>`;
  }
  return s;
}

const DEFS = (gold = ['#f3e3b5', '#cbb68a', '#8f7647']) => `
  <filter id="grain" x="0" y="0" width="100%" height="100%">
    <feTurbulence type="fractalNoise" baseFrequency="0.9" numOctaves="3" seed="3"/>
    <feColorMatrix type="saturate" values="0"/>
    <feComponentTransfer><feFuncA type="table" tableValues="0 0.09"/></feComponentTransfer>
  </filter>
  <filter id="wash" x="-10%" y="-10%" width="120%" height="120%">
    <feTurbulence type="fractalNoise" baseFrequency="0.008" numOctaves="3" seed="4" result="t"/>
    <feDisplacementMap in="SourceGraphic" in2="t" scale="46"/>
    <feGaussianBlur stdDeviation="2.5"/>
  </filter>
  <filter id="brush" x="-5%" y="-5%" width="110%" height="110%">
    <feTurbulence type="fractalNoise" baseFrequency="0.012 0.06" numOctaves="4" seed="5" result="t"/>
    <feDisplacementMap in="SourceGraphic" in2="t" scale="30" xChannelSelector="R" yChannelSelector="G"/>
  </filter>
  <filter id="soft"><feGaussianBlur stdDeviation="1.4"/></filter>
  <filter id="blur" x="-100%" y="-100%" width="300%" height="300%"><feGaussianBlur stdDeviation="22"/></filter>
  <filter id="bigblur" x="-100%" y="-100%" width="300%" height="300%"><feGaussianBlur stdDeviation="70"/></filter>
  <filter id="mist" x="-50%" y="-300%" width="200%" height="700%"><feGaussianBlur stdDeviation="40"/></filter>
  <filter id="neon" x="-50%" y="-50%" width="200%" height="200%">
    <feGaussianBlur in="SourceGraphic" stdDeviation="3" result="a"/>
    <feGaussianBlur in="SourceGraphic" stdDeviation="14" result="b"/>
    <feGaussianBlur in="SourceGraphic" stdDeviation="40" result="c"/>
    <feMerge><feMergeNode in="c"/><feMergeNode in="b"/><feMergeNode in="a"/><feMergeNode in="SourceGraphic"/></feMerge>
  </filter>
  <filter id="shadow" x="-50%" y="-50%" width="200%" height="200%">
    <feGaussianBlur in="SourceAlpha" stdDeviation="26"/><feOffset dx="18" dy="30" result="o"/>
    <feComponentTransfer in="o" result="s"><feFuncA type="linear" slope="0.22"/></feComponentTransfer>
    <feMerge><feMergeNode in="s"/><feMergeNode in="SourceGraphic"/></feMerge>
  </filter>
  <linearGradient id="gold" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="${gold[0]}"/><stop offset="0.5" stop-color="${gold[1]}"/><stop offset="1" stop-color="${gold[2]}"/>
  </linearGradient>`;

const frame = (defs, body, grain = true) => `<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}">
<defs>${DEFS()}${defs}</defs>${body}${grain ? `<rect width="${W}" height="${H}" filter="url(#grain)"/>` : ''}</svg>`;

// ---------------------------------------------------------------- scene: layered landscape
function landscape(o, lock) {
  const r = rng(o.seed + (lock ? 99 : 0));
  const L = lock ? o.lock : o.home;
  let body = `<rect width="${W}" height="${H}" fill="url(#sky)"/>`;
  if (L.stars) body += stars(r, L.stars, H * 0.5, '#fff8e8', 6);
  if (L.sun) body += glowDisc(L.sun[0] * W, L.sun[1] * H, L.sun[2], L.sun[3], L.sun[4] ?? L.sun[3], L.sun[5] ?? 0.6);
  const n = L.layers;
  for (let i = 0; i < n; i++) {
    const t = i / Math.max(1, n - 1);
    const base = H * (L.horizon + L.spacing * i);
    const col = mix(o.far, o.near, t);
    body += `<g filter="url(#wash)"><path d="${ridge(r, base, H * L.amp * (1 - 0.4 * t), L.freq * (1 + 0.5 * t), L.ridged)}" fill="${col}"/></g>`;
    if (o.terraces && i >= n - 3) {
      let lines = '';
      for (let k = 0; k < 26; k++) {
        const y = base - H * L.amp * 0.5 + k * 34;
        lines += `<path d="M-40 ${f1(y)} C ${W * 0.3} ${f1(y - 50 + r() * 30)}, ${W * 0.6} ${f1(y + 40 - r() * 30)}, ${W + 40} ${f1(y - 10)}" fill="none" stroke="${mix(col, '#ffffff', 0.18)}" stroke-width="${f1(3 + r() * 3)}" opacity="0.55"/>`;
      }
      body += `<clipPath id="tc${i}"><path d="${ridge(rng(o.seed + i), base, H * L.amp * (1 - 0.4 * t), L.freq * (1 + 0.5 * t), L.ridged)}"/></clipPath><g clip-path="url(#tc${i})" filter="url(#brush)">${lines}</g>`;
    }
    if (i < n - 1) body += `<ellipse cx="${W / 2}" cy="${f1(base + H * 0.02)}" rx="${W}" ry="${H * 0.035}" fill="${o.mist}" opacity="${f1(L.mistA * (1 - t * 0.6))}" filter="url(#mist)"/>`;
  }
  if (L.birds) body += birds(r, L.birds, W * 0.18, H * 0.3, L.birdColor ?? o.near);
  if (L.rain) for (let i = 0; i < L.rain; i++) {
    const x = r() * W, y = r() * H, len = 40 + r() * 70;
    body += `<line x1="${f1(x)}" y1="${f1(y)}" x2="${f1(x - len * 0.12)}" y2="${f1(y + len)}" stroke="#ffffff" stroke-width="1.4" opacity="${f1(0.12 + r() * 0.2)}"/>`;
  }
  if (L.leaves) for (let i = 0; i < L.leaves; i++) {
    const x = r() * W, y = H * 0.15 + r() * H * 0.6, s = 8 + r() * 14, a = r() * 180;
    body += `<ellipse cx="${f1(x)}" cy="${f1(y)}" rx="${f1(s)}" ry="${f1(s * 0.42)}" transform="rotate(${f1(a)} ${f1(x)} ${f1(y)})" fill="${mix(o.leaf ?? '#e85d04', '#ffe8cc', r() * 0.4)}" opacity="${f1(0.55 + r() * 0.4)}"/>`;
  }
  if (L.line) body += `<line x1="${W * 0.14}" y1="${H * L.line}" x2="${W * 0.86}" y2="${H * L.line}" stroke="${L.lineColor}" stroke-width="2" opacity="0.8"/>`;
  if (L.gold) body += leaf(r, L.gold, 40, W - 40, H * 0.1, H * 0.45);
  return frame(sky('sky', L.sky), body);
}

// ---------------------------------------------------------------- scene: marble + gold
function marble(o, lock) {
  const r = rng(o.seed + (lock ? 7 : 0));
  const defs = `
  <filter id="veins" x="0" y="0" width="100%" height="100%">
    <feTurbulence type="turbulence" baseFrequency="0.0014 0.0026" numOctaves="5" seed="${lock ? 12 : 31}" result="t"/>
    <feColorMatrix in="t" type="matrix" values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  1 0 0 0 0" result="a"/>
    <feComponentTransfer in="a" result="v"><feFuncA type="table" tableValues="1 0.6 0.2 0.04 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0"/></feComponentTransfer>
    <feFlood flood-color="${o.vein}" result="c"/><feComposite in="c" in2="v" operator="in"/>
  </filter>
  <filter id="veins2" x="0" y="0" width="100%" height="100%">
    <feTurbulence type="turbulence" baseFrequency="0.003 0.0015" numOctaves="5" seed="${lock ? 4 : 8}" result="t"/>
    <feColorMatrix in="t" type="matrix" values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  0 1 0 0 0" result="a"/>
    <feComponentTransfer in="a" result="v"><feFuncA type="table" tableValues="0.3 0.08 0 0 0 0 0 0 0 0 0 0 0 0 0 0"/></feComponentTransfer>
    <feFlood flood-color="${o.vein2}" result="c"/><feComposite in="c" in2="v" operator="in"/>
  </filter>
  <radialGradient id="lit" cx="0.3" cy="0.2" r="0.9"><stop offset="0" stop-color="${o.lit}"/><stop offset="1" stop-color="${o.base}"/></radialGradient>`;
  let body = `<rect width="${W}" height="${H}" fill="url(#lit)"/><rect width="${W}" height="${H}" filter="url(#veins2)"/><rect width="${W}" height="${H}" filter="url(#veins)"/>`;
  if (!lock) {
    const cx = W / 2, top = H * 0.36, w = W * 0.56;
    body += `<g fill="none" stroke="url(#gold)" stroke-width="3">
      <path d="M${cx - w / 2} ${H * 0.82} L${cx - w / 2} ${top + w / 2} A ${w / 2} ${w / 2} 0 0 1 ${cx + w / 2} ${top + w / 2} L${cx + w / 2} ${H * 0.82}"/>
      <path d="M${cx - w / 2 + 26} ${H * 0.82} L${cx - w / 2 + 26} ${top + w / 2} A ${w / 2 - 26} ${w / 2 - 26} 0 0 1 ${cx + w / 2 - 26} ${top + w / 2} L${cx + w / 2 - 26} ${H * 0.82}" stroke-width="1.2" opacity="0.8"/>
      ${Array.from({ length: 9 }, (_, i) => { const a = Math.PI * (0.1 + 0.8 * i / 8); return `<line x1="${f1(cx)}" y1="${f1(top + w / 2)}" x2="${f1(cx - Math.cos(a) * (w / 2 - 40))}" y2="${f1(top + w / 2 - Math.sin(a) * (w / 2 - 40))}" stroke-width="1" opacity="0.55"/>`; }).join('')}
    </g><circle cx="${cx}" cy="${top + w / 2}" r="10" fill="url(#gold)"/>`;
    body += leaf(r, 34, 60, W - 60, H * 0.25, H * 0.9);
  } else {
    body += `<circle cx="${W * 0.5}" cy="${H * 0.62}" r="${W * 0.3}" fill="none" stroke="url(#gold)" stroke-width="2.4"/>`;
    body += leaf(r, 18, 60, W - 60, H * 0.45, H * 0.85);
  }
  return frame(defs, body);
}

// ---------------------------------------------------------------- scene: cosmic / glass orb
function cosmic(o, lock) {
  const r = rng(o.seed + (lock ? 5 : 0));
  const neb = (id, seed, color, cx, cy, rad, a) => `
    <radialGradient id="m${id}" cx="${cx}" cy="${cy}" r="${rad}"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></radialGradient>
    <mask id="k${id}"><rect width="${W}" height="${H}" fill="url(#m${id})"/></mask>
    <filter id="n${id}" x="0" y="0" width="100%" height="100%">
      <feTurbulence type="fractalNoise" baseFrequency="0.0022" numOctaves="6" seed="${seed}"/>
      <feColorMatrix type="matrix" values="0 0 0 0 ${parseInt(color.slice(1, 3), 16) / 255}  0 0 0 0 ${parseInt(color.slice(3, 5), 16) / 255}  0 0 0 0 ${parseInt(color.slice(5, 7), 16) / 255}  ${a} 0 0 0 ${-a * 0.42}"/>
    </filter>`;
  const L = lock ? o.lock : o.home;
  let defs = `<radialGradient id="bg" cx="0.5" cy="0.45" r="0.8"><stop offset="0" stop-color="${o.bg[1]}"/><stop offset="1" stop-color="${o.bg[0]}"/></radialGradient>`;
  let body = `<rect width="${W}" height="${H}" fill="url(#bg)"/>`;
  (L.nebulae ?? []).forEach((n, i) => {
    defs += neb(i, n.seed, n.color, n.cx, n.cy, n.r, n.a);
    body += `<rect width="${W}" height="${H}" filter="url(#n${i})" mask="url(#k${i})"/>`;
  });
  body += stars(r, L.stars ?? 900, H, '#ffffff', L.bigStars ?? 10);
  if (L.planet) {
    const [px, py, pr, c1, c2, rim] = L.planet;
    defs += `<radialGradient id="pl" cx="0.35" cy="0.3" r="0.9"><stop offset="0" stop-color="${c2}"/><stop offset="0.6" stop-color="${c1}"/><stop offset="1" stop-color="#000"/></radialGradient>
      <filter id="bands"><feTurbulence type="fractalNoise" baseFrequency="0.002 0.04" numOctaves="3" seed="3"/><feColorMatrix type="matrix" values="0 0 0 0 1 0 0 0 0 1 0 0 0 0 1 0.6 0 0 0 -0.25"/></filter>
      <clipPath id="pc"><circle cx="${px * W}" cy="${py * H}" r="${pr * W}"/></clipPath>`;
    body += `<circle cx="${px * W}" cy="${py * H}" r="${pr * W * 1.25}" fill="${rim}" opacity="0.25" filter="url(#bigblur)"/>
      <circle cx="${px * W}" cy="${py * H}" r="${pr * W}" fill="url(#pl)"/>
      <rect width="${W}" height="${H}" filter="url(#bands)" clip-path="url(#pc)" opacity="0.25"/>
      <circle cx="${px * W}" cy="${py * H}" r="${pr * W}" fill="none" stroke="${rim}" stroke-width="3" opacity="0.8" filter="url(#soft)"/>`;
  }
  if (L.orb) {
    const [ox, oy, or_, c1, c2] = L.orb;
    const cx = ox * W, cy = oy * H, rr = or_ * W;
    defs += `<radialGradient id="orb" cx="0.38" cy="0.32" r="0.75"><stop offset="0" stop-color="#ffffff" stop-opacity="0.55"/><stop offset="0.35" stop-color="${c2}" stop-opacity="0.35"/><stop offset="0.8" stop-color="${c1}" stop-opacity="0.25"/><stop offset="1" stop-color="${c1}" stop-opacity="0.6"/></radialGradient>
      <linearGradient id="rim" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="${c2}"/><stop offset="1" stop-color="${c1}"/></linearGradient>`;
    body += `<circle cx="${cx}" cy="${cy}" r="${rr * 1.5}" fill="${c1}" opacity="0.35" filter="url(#bigblur)"/>
      <circle cx="${cx}" cy="${cy}" r="${rr}" fill="url(#orb)"/>
      <circle cx="${cx}" cy="${cy}" r="${rr}" fill="none" stroke="url(#rim)" stroke-width="5" filter="url(#neon)"/>
      <ellipse cx="${cx - rr * 0.32}" cy="${cy - rr * 0.45}" rx="${rr * 0.32}" ry="${rr * 0.14}" transform="rotate(-28 ${cx - rr * 0.32} ${cy - rr * 0.45})" fill="#fff" opacity="0.55" filter="url(#soft)"/>
      <path d="M${cx - rr * 0.8} ${cy + rr * 0.35} A ${rr} ${rr} 0 0 0 ${cx + rr * 0.6} ${cy + rr * 0.78}" fill="none" stroke="#fff" stroke-width="3" opacity="0.4" filter="url(#soft)"/>`;
  }
  if (L.ring) {
    const [cx, cy, rr, c] = L.ring;
    body += `<circle cx="${cx * W}" cy="${cy * H}" r="${rr * W}" fill="none" stroke="${c}" stroke-width="4" filter="url(#neon)"/>`;
  }
  if (L.band) {
    defs += `<linearGradient id="band" x1="0" y1="0" x2="1" y2="1"><stop offset="0.3" stop-color="${L.band}" stop-opacity="0"/><stop offset="0.5" stop-color="${L.band}" stop-opacity="0.5"/><stop offset="0.7" stop-color="${L.band}" stop-opacity="0"/></linearGradient>`;
    body += `<rect width="${W}" height="${H}" fill="url(#band)" filter="url(#blur)"/>` + stars(r, 1400, H, '#ffffff', 0);
  }
  return frame(defs, body);
}

// ---------------------------------------------------------------- scene: ocean
function ocean(o, lock) {
  const r = rng(o.seed + (lock ? 3 : 0));
  if (lock) {
    // Underwater: caustic light ripples and god rays.
    const defs = `${sky('deep', [[0, '#48cae4'], [0.35, '#0077b6'], [1, '#021f4a']])}
      <filter id="caustic" x="0" y="0" width="100%" height="100%">
        <feTurbulence type="turbulence" baseFrequency="0.006 0.012" numOctaves="2" seed="7" result="t"/>
        <feColorMatrix in="t" type="matrix" values="0 0 0 0 1  0 0 0 0 1  0 0 0 0 1  -3 0 0 0 1.1"/>
      </filter>
      <linearGradient id="fade" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff"/><stop offset="0.6" stop-color="#fff" stop-opacity="0"/></linearGradient>
      <mask id="fm"><rect width="${W}" height="${H}" fill="url(#fade)"/></mask>`;
    let body = `<rect width="${W}" height="${H}" fill="url(#deep)"/>
      <rect width="${W}" height="${H}" filter="url(#caustic)" mask="url(#fm)" opacity="0.45"/>`;
    for (let i = 0; i < 9; i++) {
      const x = W * (0.1 + r() * 0.8), w = 30 + r() * 90;
      body += `<path d="M${f1(x - w)} 0 L${f1(x + w)} 0 L${f1(x + w * 3 + 200)} ${H * 0.75} L${f1(x - w + 200)} ${H * 0.75} Z" fill="#e8fbff" opacity="${f1(0.05 + r() * 0.07)}" filter="url(#blur)"/>`;
    }
    for (let i = 0; i < 60; i++) {
      const x = r() * W, y = H * 0.4 + r() * H * 0.6, rad = 2 + r() * 9;
      body += `<circle cx="${f1(x)}" cy="${f1(y)}" r="${f1(rad)}" fill="none" stroke="#e8fbff" stroke-width="1.5" opacity="${f1(0.25 + r() * 0.4)}"/>`;
    }
    return frame(defs, body);
  }
  const hz = H * 0.5;
  const defs = `${sky('sky', [[0, '#5fa8d3'], [0.5, '#bde0fe'], [1, '#e8fbff']])}${sky('sea', [[0, '#0077b6'], [0.45, '#00b4d8'], [1, '#90e0ef']])}`;
  let body = `<rect width="${W}" height="${hz}" fill="url(#sky)"/>` + glowDisc(W * 0.68, hz - 260, 70, '#fff4d6', '#fffaf0', 0.8);
  for (let i = 0; i < 7; i++) {
    const x = r() * W, y = H * 0.12 + r() * H * 0.25, w = 160 + r() * 260;
    body += `<ellipse cx="${f1(x)}" cy="${f1(y)}" rx="${f1(w)}" ry="${f1(w * 0.22)}" fill="#ffffff" opacity="${f1(0.4 + r() * 0.4)}" filter="url(#blur)"/>`;
  }
  body += `<rect y="${hz}" width="${W}" height="${H - hz}" fill="url(#sea)"/>`;
  let waves = '';
  for (let i = 0; i < 90; i++) {
    const t = i / 90, y = hz + Math.pow(t, 1.7) * (H - hz), amp = 3 + t * 22, len = 60 + t * 320;
    const x0 = r() * W - len / 2;
    waves += `<path d="M${f1(x0)} ${f1(y)} q ${f1(len / 4)} ${f1(-amp)} ${f1(len / 2)} 0 t ${f1(len / 2)} 0" fill="none" stroke="#ffffff" stroke-width="${f1(1 + t * 4)}" opacity="${f1(0.2 + r() * 0.45)}" stroke-linecap="round"/>`;
  }
  body += `<g filter="url(#brush)">${waves}</g>`;
  for (let i = 0; i < 160; i++) {
    const x = W * 0.68 + (r() - 0.5) * (80 + r() * 300), y = hz + r() * H * 0.25;
    body += `<circle cx="${f1(x)}" cy="${f1(y)}" r="${f1(1 + r() * 3)}" fill="#fffaf0" opacity="${f1(0.5 + r() * 0.5)}"/>`;
  }
  return frame(defs, body);
}

// ---------------------------------------------------------------- scene: neon
function neon(o, lock) {
  const r = rng(o.seed + (lock ? 11 : 0));
  let defs = `<radialGradient id="bg" cx="0.5" cy="0.6" r="0.9"><stop offset="0" stop-color="${o.bg[1]}"/><stop offset="1" stop-color="${o.bg[0]}"/></radialGradient>`;
  let body = `<rect width="${W}" height="${H}" fill="url(#bg)"/>`;
  if (o.kind === 'synth') {
    const hz = H * (lock ? 0.66 : 0.6);
    defs += `${sky('sk', [[0, '#0d0221'], [0.6, '#2b0b5e'], [1, '#ff2a6d', 0.6]])}${sky('sun', [[0, '#fcee09'], [0.55, '#ff7a00'], [1, '#ff2a6d']])}
      <clipPath id="sc"><rect width="${W}" height="${hz}"/></clipPath>`;
    body = `<rect width="${W}" height="${hz}" fill="url(#sk)"/>` + stars(r, 300, hz * 0.7, '#ffffff', 4);
    const sr = W * (lock ? 0.26 : 0.34), sy = hz - sr * 0.35;
    let cut = '';
    for (let i = 0; i < 9; i++) cut += `<rect x="0" y="${f1(sy + sr * (0.05 + i * 0.12))}" width="${W}" height="${f1(4 + i * 3.4)}" fill="#000"/>`;
    defs += `<mask id="sunm"><rect width="${W}" height="${H}" fill="#fff"/>${cut}</mask>`;
    body += `<circle cx="${W / 2}" cy="${f1(sy)}" r="${f1(sr * 1.4)}" fill="#ff2a6d" opacity="0.35" filter="url(#bigblur)"/>
      <g clip-path="url(#sc)"><circle cx="${W / 2}" cy="${f1(sy)}" r="${f1(sr)}" fill="url(#sun)" mask="url(#sunm)"/></g>`;
    if (!lock) {
      const m1 = ridge(r, hz, H * 0.07, 3, true), m2 = ridge(r, hz, H * 0.045, 5, true);
      body += `<path d="${m1}" fill="#1b0b3a" stroke="#05d9e8" stroke-width="2.5" filter="url(#neon)" opacity="0.95"/><path d="${m2}" fill="#12062b" stroke="#ff2a6d" stroke-width="2" opacity="0.9"/>`;
    }
    body += `<rect y="${hz}" width="${W}" height="${H - hz}" fill="#0d0221"/>`;
    let grid = '';
    for (let i = 0; i < 22; i++) { const t = Math.pow(i / 22, 2.1); const y = hz + t * (H - hz); grid += `<line x1="0" y1="${f1(y)}" x2="${W}" y2="${f1(y)}"/>`; }
    for (let i = -16; i <= 16; i++) grid += `<line x1="${W / 2 + i * 14}" y1="${hz}" x2="${W / 2 + i * 260}" y2="${H}"/>`;
    body += `<g stroke="#ff2a6d" stroke-width="2.4" filter="url(#neon)" opacity="0.85">${grid}</g>`;
    return frame(defs, body);
  }
  if (o.kind === 'ribbons') {
    const n = lock ? 1 : 4;
    for (let i = 0; i < n; i++) {
      const c = o.colors[i % o.colors.length];
      const y0 = H * (0.32 + i * 0.1), y1 = H * (0.78 - i * 0.09), a = 380 + r() * 420;
      const d = lock
        ? `M${W * 0.12} ${H * 0.72} A ${W * 0.38} ${W * 0.38} 0 1 1 ${W * 0.88} ${H * 0.72}`
        : `M-80 ${f1(y0)} C ${f1(W * (0.2 + r() * 0.3))} ${f1(y0 + (i % 2 ? a : -a))}, ${f1(W * (0.5 + r() * 0.3))} ${f1(y1 + (i % 2 ? -a : a))}, ${W + 80} ${f1(y1)}`;
      body += `<path d="${d}" fill="none" stroke="${c}" stroke-width="${lock ? 5 : 4 + r() * 4}" stroke-linecap="round" filter="url(#neon)"/>`;
      if (!lock) body += `<path d="${d}" transform="translate(0 ${f1(24 + r() * 20)})" fill="none" stroke="${c}" stroke-width="1.5" opacity="0.5" filter="url(#soft)"/>`;
    }
    body += stars(r, 160, H, '#ffffff', 0);
    return frame(defs, body);
  }
  // circuit
  defs += `<linearGradient id="iri" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#24135f" stop-opacity="0.9"/><stop offset="0.5" stop-color="#0e7c86" stop-opacity="0.5"/><stop offset="1" stop-color="#24135f" stop-opacity="0.9"/></linearGradient>`;
  body += `<rect width="${W}" height="${H}" fill="url(#iri)" opacity="0.6" filter="url(#bigblur)"/>`;
  let traces = '', nodes = '';
  const cyc = H * (lock ? 0.62 : 0.5), N = lock ? 16 : 40;
  for (let i = 0; i < N; i++) {
    const side = i % 4, k = Math.floor(i / 4), off = (k - (N / 8 - 0.5)) * 22;
    let x = W / 2, y = cyc, dx = 0, dy = 0;
    if (side === 0) { x += 110; y += off * 0.8; dx = 1; } else if (side === 1) { x -= 110; y += off * 0.8; dx = -1; }
    else if (side === 2) { y += 110; x += off * 0.8; dy = 1; } else { y -= 110; x += off * 0.8; dy = -1; }
    let d = `M${f1(x)} ${f1(y)}`;
    const seg1 = 60 + r() * 220, diag = 40 + r() * 140, seg2 = 120 + r() * (lock ? 260 : 700), turn = r() < 0.5 ? 1 : -1;
    x += dx * seg1; y += dy * seg1; d += ` L${f1(x)} ${f1(y)}`;
    if (dx) { x += dx * diag; y += turn * diag; } else { y += dy * diag; x += turn * diag; }
    d += ` L${f1(x)} ${f1(y)}`;
    x += dx * seg2; y += dy * seg2; d += ` L${f1(x)} ${f1(y)}`;
    const c = r() < 0.65 ? '#fcee09' : '#05d9e8';
    traces += `<path d="${d}" fill="none" stroke="${c}" stroke-width="2.4" stroke-linejoin="round" opacity="0.9"/>`;
    nodes += `<circle cx="${f1(x)}" cy="${f1(y)}" r="7" fill="#05040a" stroke="${c}" stroke-width="2.4"/>`;
  }
  body += `<g filter="url(#neon)">${traces}${nodes}</g>`;
  if (lock || true) {
    const cy = cyc;
    body += `<rect x="${W / 2 - 110}" y="${cy - 110}" width="220" height="220" rx="26" fill="#05040a" stroke="#fcee09" stroke-width="3" filter="url(#neon)"/>
      <rect x="${W / 2 - 70}" y="${cy - 70}" width="140" height="140" rx="14" fill="none" stroke="#05d9e8" stroke-width="2" opacity="0.8"/>`;
  }
  return frame(defs, body);
}

// ---------------------------------------------------------------- scene: soft (stones / pastel)
function soft(o, lock) {
  const r = rng(o.seed + (lock ? 13 : 0));
  if (o.kind === 'stones') {
    const defs = `${sky('bg', [[0, '#f5f3ef'], [1, '#e7e4df']])}
      <radialGradient id="st" cx="0.35" cy="0.3" r="0.8"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#cfcac1"/></radialGradient>
      <radialGradient id="st2" cx="0.35" cy="0.3" r="0.8"><stop offset="0" stop-color="#a49d92"/><stop offset="1" stop-color="#6f695f"/></radialGradient>
      <linearGradient id="arch" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#e2ddd5"/><stop offset="1" stop-color="#d4cec4"/></linearGradient>`;
    let body = `<rect width="${W}" height="${H}" fill="url(#bg)"/>`;
    if (!lock) {
      const cx = W * 0.5, base = H * 0.78;
      body += `<path d="M${cx - 330} ${base} L${cx - 330} ${H * 0.42} A 330 330 0 0 1 ${cx + 330} ${H * 0.42} L${cx + 330} ${base} Z" fill="url(#arch)" filter="url(#shadow)"/>`;
      body += `<circle cx="${cx + 170}" cy="${H * 0.36}" r="90" fill="#c9a27e" opacity="0.85" filter="url(#shadow)"/>`;
      const sizes = [[250, 70, 'url(#st)'], [190, 60, 'url(#st2)'], [140, 50, 'url(#st)'], [90, 38, 'url(#st2)']];
      let y = base;
      for (const [w, h, f] of sizes) { y -= h * 1.45; body += `<ellipse cx="${cx + (r() - 0.5) * 30}" cy="${f1(y)}" rx="${w / 2 + 40}" ry="${h}" fill="${f}" filter="url(#shadow)"/>`; }
      body += `<rect y="${base}" width="${W}" height="${H - base}" fill="#ddd7ce"/>`;
    } else {
      body += `<circle cx="${W * 0.5}" cy="${H * 0.64}" r="150" fill="#c9a27e" opacity="0.9" filter="url(#shadow)"/>
        <path d="M0 ${H * 0.74} L${W} ${H * 0.74} L${W} ${H} L0 ${H} Z" fill="#ddd7ce"/>
        <line x1="${W * 0.2}" y1="${H * 0.74}" x2="${W * 0.8}" y2="${H * 0.74}" stroke="#8d877d" stroke-width="2"/>`;
    }
    return frame(defs, body);
  }
  // pastel clouds + sparkles
  const defs = `${sky('bg', lock ? [[0, '#c8b6ff'], [0.6, '#e7c6ff'], [1, '#ffd6ff']] : [[0, '#bde0fe'], [0.5, '#e7c6ff'], [1, '#ffd6ff']])}`;
  let body = `<rect width="${W}" height="${H}" fill="url(#bg)"/>`;
  const cloud = (cx, cy, s, a) => {
    let c = '';
    for (let i = 0; i < 9; i++) c += `<circle cx="${f1(cx + (r() - 0.5) * s * 2.2)}" cy="${f1(cy + (r() - 0.5) * s * 0.6)}" r="${f1(s * (0.35 + r() * 0.4))}" fill="#ffffff"/>`;
    return `<g opacity="${a}" filter="url(#blur)">${c}</g>`;
  };
  const n = lock ? 3 : 7;
  for (let i = 0; i < n; i++) body += cloud(r() * W, H * (0.2 + r() * 0.7), 150 + r() * 120, f1(0.55 + r() * 0.4));
  if (lock) body += `<path d="M${W * 0.58} ${H * 0.16} a 120 120 0 1 0 90 200 a 95 95 0 1 1 -90 -200 Z" fill="#fff8e7" filter="url(#soft)"/>`;
  else body += glowDisc(W * 0.3, H * 0.22, 80, '#fff8e7', '#fffdf6', 0.7);
  let sp = '';
  for (let i = 0; i < (lock ? 26 : 40); i++) {
    const x = r() * W, y = r() * H, s = 6 + r() * 16;
    sp += `<path d="M${f1(x)} ${f1(y - s)} Q${f1(x)} ${f1(y)} ${f1(x + s)} ${f1(y)} Q${f1(x)} ${f1(y)} ${f1(x)} ${f1(y + s)} Q${f1(x)} ${f1(y)} ${f1(x - s)} ${f1(y)} Q${f1(x)} ${f1(y)} ${f1(x)} ${f1(y - s)} Z" fill="#ffffff" opacity="${f1(0.6 + r() * 0.4)}"/>`;
  }
  body += `<g filter="url(#soft)">${sp}</g>`;
  return frame(defs, body);
}

// ---------------------------------------------------------------- theme specs
export const THEMES = {
  'midnight-luxury': { title: ['Gilded Arch', 'Gold Orbit'], fn: marble, o: { seed: 1, base: '#08080a', lit: '#1d1c22', vein: '#d4af37', vein2: '#9a9aa6' } },
  'purple-dream': { title: ['Violet Glass', 'Violet Halo'], fn: cosmic, o: { seed: 2, bg: ['#06021a', '#2a0f5c'],
    home: { nebulae: [{ seed: 3, color: '#7209b7', cx: 0.3, cy: 0.3, r: 0.6, a: 2.2 }, { seed: 9, color: '#f72585', cx: 0.75, cy: 0.75, r: 0.5, a: 1.8 }], stars: 500, orb: [0.5, 0.5, 0.3, '#7209b7', '#f72585'] },
    lock: { nebulae: [{ seed: 5, color: '#3a0ca3', cx: 0.5, cy: 0.7, r: 0.7, a: 2 }], stars: 400, ring: [0.5, 0.64, 0.3, '#b388ff'] } } },
  'minimal-white': { title: ['Stacked Stones', 'Clay Sun'], fn: soft, o: { seed: 3, kind: 'stones' } },
  'dark-galaxy': { title: ['Ringed World', 'Milky Band'], fn: cosmic, o: { seed: 4, bg: ['#020108', '#140c33'],
    home: { nebulae: [{ seed: 11, color: '#7b2ff7', cx: 0.4, cy: 0.35, r: 0.65, a: 2.4 }, { seed: 17, color: '#f107a3', cx: 0.7, cy: 0.25, r: 0.4, a: 2 }], stars: 1100, bigStars: 14, planet: [0.62, 0.7, 0.36, '#1b1240', '#7b2ff7', '#b9a8ff'] },
    lock: { nebulae: [{ seed: 21, color: '#7b2ff7', cx: 0.5, cy: 0.5, r: 0.7, a: 1.6 }], stars: 700, band: '#b9a8ff' } } },
  'ocean-blue': { title: ['Lagoon Light', 'Below the Surface'], fn: ocean, o: { seed: 5 } },
  'retro-future': { title: ['Neon Horizon', 'Sunset Grid'], fn: neon, o: { seed: 6, kind: 'synth', bg: ['#0d0221', '#2b0b5e'] } },
  'soft-pastel': { title: ['Cotton Sky', 'Lilac Moon'], fn: soft, o: { seed: 7, kind: 'pastel' } },
  'mountain-escape': { title: ['Himalayan Gold', 'Moonlit Ridges'], fn: landscape, o: { seed: 8, far: '#c06c84', near: '#2a1e3f', mist: '#f8b195',
    home: { sky: [[0, '#2b2d6e'], [0.5, '#c06c84'], [0.75, '#f8b195']], sun: [0.62, 0.42, 70, '#ffe5b4', '#fff4e0', 0.8], layers: 6, horizon: 0.48, spacing: 0.06, amp: 0.2, freq: 3, ridged: true, mistA: 0.55, birds: 5, birdColor: '#2a1e3f', gold: 12 },
    lock: { sky: [[0, '#0d0b22'], [0.6, '#2b2d6e'], [1, '#c06c84']], sun: [0.3, 0.2, 60, '#ffe5b4', '#fff4e0', 0.6], stars: 500, layers: 4, horizon: 0.66, spacing: 0.06, amp: 0.14, freq: 2.5, ridged: true, mistA: 0.4 } } },
  'neon-night': { title: ['Electric Ribbons', 'Neon Halo'], fn: neon, o: { seed: 9, kind: 'ribbons', bg: ['#000000', '#07070c'], colors: ['#ff4081', '#40c4ff', '#18ffff', '#ff4081'] } },
  monochrome: { title: ['Ink Ranges', 'One Fine Line'], fn: landscape, o: { seed: 10, far: '#5a5a5e', near: '#0e0e10', mist: '#c4c4c4',
    home: { sky: [[0, '#1c1c1f'], [0.55, '#3a3a3e'], [1, '#c4c4c4']], sun: [0.3, 0.3, 50, '#f3f1ea', '#f3f1ea', 0.5], layers: 6, horizon: 0.5, spacing: 0.07, amp: 0.2, freq: 3.2, ridged: true, mistA: 0.6, birds: 4, birdColor: '#f3f1ea' },
    lock: { sky: [[0, '#0e0e10'], [1, '#1c1c1f']], layers: 1, horizon: 1.2, spacing: 0, amp: 0.02, freq: 2, ridged: false, mistA: 0, line: 0.62, lineColor: '#c4c4c4', sun: [0.5, 0.52, 16, '#f3f1ea', '#f3f1ea', 0.4] } } },
  'autumn-aesthetic': { title: ['Amber Moonrise', 'Amber Fall'], fn: landscape, o: { seed: 11, far: '#7a2e0e', near: '#120b1f', mist: '#e85d04', leaf: '#e85d04',
    home: { sky: [[0, '#120b1f'], [0.55, '#7a2e0e'], [0.85, '#d35400']], sun: [0.5, 0.36, 150, '#ffb36b', '#ffe8cc', 0.8], layers: 4, horizon: 0.62, spacing: 0.06, amp: 0.1, freq: 2.2, ridged: false, mistA: 0.35, birds: 6, birdColor: '#120b1f', leaves: 24 },
    lock: { sky: [[0, '#120b1f'], [1, '#7a2e0e']], sun: [0.5, 0.58, 120, '#ffb36b', '#ffe8cc', 0.7], layers: 2, horizon: 0.82, spacing: 0.05, amp: 0.05, freq: 2, ridged: false, mistA: 0.3, leaves: 40 } } },
  'neon-circuit': { title: ['Circuit Bloom', 'Core Chip'], fn: neon, o: { seed: 12, kind: 'circuit', bg: ['#05040a', '#24135f'] } },
  'tea-garden': { title: ['Darjeeling Terraces', 'Monsoon Mist'], fn: landscape, o: { seed: 13, far: '#a3c9a8', near: '#1f4d2b', mist: '#f6f7e8', terraces: true,
    home: { sky: [[0, '#dfe8d6'], [0.5, '#f6f7e8'], [1, '#f6f7e8']], sun: [0.7, 0.2, 60, '#fff6d8', '#fffbeb', 0.6], layers: 6, horizon: 0.42, spacing: 0.08, amp: 0.14, freq: 2.2, ridged: false, mistA: 0.75, birds: 5, birdColor: '#1f4d2b' },
    lock: { sky: [[0, '#a3c9a8'], [1, '#f6f7e8']], layers: 4, horizon: 0.6, spacing: 0.08, amp: 0.12, freq: 2, ridged: false, mistA: 0.85, rain: 260 } } },
};

// ---------------------------------------------------------------- render
const args = process.argv.slice(2);
const pi = args.indexOf('--preview');
const previewDir = pi >= 0 ? args[pi + 1] : null;
const ids = args.filter((a, i) => !a.startsWith('--') && (pi < 0 || i !== pi + 1));
const list = ids.length ? ids : Object.keys(THEMES);
const out = previewDir ?? path.join(here, 'out');
fs.mkdirSync(out, { recursive: true });
const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: W, height: H }, deviceScaleFactor: 1 });
for (const id of list) {
  const t = THEMES[id];
  for (const lock of [false, true]) {
    await page.setContent(`<body style="margin:0">${t.fn(t.o, lock)}</body>`);
    const file = path.join(out, `${id}-${lock ? 'lock' : 'home'}.png`);
    await page.screenshot({ path: file, clip: { x: 0, y: 0, width: W, height: H } });
    console.log('wrote', file);
  }
}
await browser.close();
