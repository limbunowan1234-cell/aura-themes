/**
 * Shared, render-free logic for Aura's Android home-screen widgets.
 * Kept separate from the widget JSX so it can be unit-tested anywhere.
 */
export type WidgetTone = 'cream' | 'ink';
export type Hex = `#${string}`;

export const WIDGET_TONE_KEY = 'aura.widgetTone';

export const PALETTE = {
  cream: '#ece6da' as Hex,
  ink: '#0c0c0d' as Hex,
  champagne: '#cbb68a' as Hex,
  mutedCream: '#b8b1a4' as Hex,
  mutedInk: '#4a4745' as Hex,
};

/** Text colour for a tone: "cream" widgets sit on dark wallpapers, "ink" ones on light. */
export function toneColors(tone: WidgetTone) {
  return tone === 'cream'
    ? { fg: PALETTE.cream, muted: PALETTE.mutedCream, accent: PALETTE.champagne }
    : { fg: PALETTE.ink, muted: PALETTE.mutedInk, accent: '#8a7550' as Hex };
}

export function greeting(d: Date): [string, string] {
  const h = d.getHours();
  if (h < 5) return ['Good', 'Night'];
  if (h < 12) return ['Good', 'Morning'];
  if (h < 17) return ['Good', 'Afternoon'];
  if (h < 21) return ['Good', 'Evening'];
  return ['Good', 'Night'];
}

const MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
const DAYS = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];

export function ordinal(n: number) {
  const s = n % 100;
  if (s >= 11 && s <= 13) return `${n}th`;
  return `${n}${({ 1: 'st', 2: 'nd', 3: 'rd' } as Record<number, string>)[n % 10] ?? 'th'}`;
}

/** Compact label, e.g. "SAT · 19 DEC". */
export function shortDate(d: Date) {
  return `${DAYS[d.getDay()].slice(0, 3)} · ${d.getDate()} ${MONTHS[d.getMonth()].slice(0, 3)}`.toUpperCase();
}

export function dateLines(d: Date): [string, string] {
  return [DAYS[d.getDay()], `${ordinal(d.getDate())} ${MONTHS[d.getMonth()]}`];
}

/** Original lines written for Aura. One per day, rotating. */
export const QUOTES: { text: string; sign: string }[] = [
  { text: 'The tide keeps its own time.\nSo can you.', sign: 'Ink Coast' },
  { text: 'Less noise.\nMore horizon.', sign: 'Aura' },
  { text: 'Mist on the hills,\ntea in the cup.', sign: 'Darjeeling' },
  { text: 'Every coast was once\na rough edge.', sign: 'Ink Coast' },
  { text: 'Slow mornings\nmake sharp days.', sign: 'Aura' },
  { text: 'Hold still.\nThe light is changing.', sign: 'Aura' },
  { text: 'Black ink, white paper,\none quiet hour.', sign: 'Ink Coast' },
];

export function dayOfYear(d: Date) {
  const start = new Date(d.getFullYear(), 0, 0);
  return Math.floor((d.getTime() - start.getTime()) / 86400000);
}

export function quoteFor(d: Date) {
  return QUOTES[dayOfYear(d) % QUOTES.length];
}

/** Hand-drawn style underline flourish, as an SVG string. */
export function flourishSvg(color: string, w = 160, h = 22) {
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 160 22">
<path d="M2 14 C 22 4, 30 20, 48 12 S 76 2, 88 13 S 112 21, 124 9 C 132 2, 142 6, 136 14 C 131 20, 150 17, 158 8"
 fill="none" stroke="${color}" stroke-width="1.6" stroke-linecap="round"/></svg>`;
}

/** Vertical wordmark, e.g. "AURA · INK". */
export function wordmarkSvg(color: string, text = 'AURA · INK', h = 100) {
  return `<svg xmlns="http://www.w3.org/2000/svg" width="18" height="${h}" viewBox="0 0 18 ${h}">
<text x="0" y="0" transform="translate(13 ${h - 4}) rotate(-90)" fill="${color}" font-family="sans-serif"
 font-size="9" font-weight="700" letter-spacing="2.2">${text}</text></svg>`;
}

/**
 * Day dial: a thin ring, 24 hour-dots, an arc for how much of the day has passed and a
 * single hand. Android refreshes widgets at most every 30 minutes, so this is a day dial,
 * not a ticking clock.
 */
export function dialSvg(d: Date, fg: string, accent: string, size = 160) {
  const c = size / 2;
  const R = size * 0.46;
  const r = size * 0.3;
  const frac = (d.getHours() * 60 + d.getMinutes()) / 1440;
  const ang = frac * Math.PI * 2 - Math.PI / 2;
  const dots = Array.from({ length: 24 }, (_, i) => {
    const a = (i / 24) * Math.PI * 2 - Math.PI / 2;
    const big = i % 6 === 0;
    return `<circle cx="${(c + Math.cos(a) * r).toFixed(1)}" cy="${(c + Math.sin(a) * r).toFixed(1)}" r="${big ? 2.4 : 1.3}" fill="${fg}"/>`;
  }).join('');
  const ex = c + Math.cos(ang) * R;
  const ey = c + Math.sin(ang) * R;
  const large = frac > 0.5 ? 1 : 0;
  const arc = frac > 0.001
    ? `<path d="M ${c} ${c - R} A ${R} ${R} 0 ${large} 1 ${ex.toFixed(1)} ${ey.toFixed(1)}" fill="none" stroke="${accent}" stroke-width="3" stroke-linecap="round"/>`
    : '';
  const hx = c + Math.cos(ang) * (R + 2);
  const hy = c + Math.sin(ang) * (R + 2);
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 ${size} ${size}">
<circle cx="${c}" cy="${c}" r="${R}" fill="none" stroke="${fg}" stroke-width="1.2"/>
${arc}${dots}
<line x1="${c}" y1="${c}" x2="${hx.toFixed(1)}" y2="${hy.toFixed(1)}" stroke="${fg}" stroke-width="1.6" stroke-linecap="round"/>
<circle cx="${c}" cy="${c}" r="3.2" fill="${accent}"/></svg>`;
}

export function arrowSvg(bg: string, fg: string, size = 40) {
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 40 40">
<circle cx="20" cy="20" r="20" fill="${bg}"/>
<path d="M13 20 H26 M21 14.5 L26.5 20 L21 25.5" fill="none" stroke="${fg}" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/></svg>`;
}
