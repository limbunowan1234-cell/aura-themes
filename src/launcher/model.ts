// Aura Home: pure helpers (no native calls) so they can be unit-tested.
import brands from '../../tools/gen/brands.json';
import systemApps from '../../tools/gen/system-apps.json';
import { HOME_TONES } from '../data/home-tones.generated';
import { ICON_IMAGES } from '../data/icons.generated';
import type { ThemeCollection } from '../data/types';
import type { LaunchableApp } from '../../modules/aura-launcher';

export type { LaunchableApp };

export const appKey = (a: LaunchableApp) => `${a.packageName}/${a.activity}`;

/** package name → Aura icon slot, from the icon-pack tables (brands first, then system apps). */
const PACKAGE_SLOT: Record<string, string> = {};
for (const b of brands as { id: string; components: string[] }[]) {
  for (const c of b.components) PACKAGE_SLOT[c.split('/')[0]] ??= `app-${b.id}`;
}
for (const [slot, comps] of Object.entries(systemApps as Record<string, string[]>)) {
  for (const c of comps) PACKAGE_SLOT[c.split('/')[0]] ??= slot;
}

/** Fallback by words in the package name, for OEM variants the tables don't list. */
const PACKAGE_HINTS: [RegExp, string][] = [
  [/dialer|\.phone|incallui/, 'phone'],
  [/messag|\.mms|\.sms/, 'messages'],
  [/camera/, 'camera'],
  [/gallery|photos/, 'photos'],
  [/settings/, 'settings'],
  [/calendar/, 'calendar'],
  [/deskclock|\.clock|alarm/, 'clock'],
  [/calculator/, 'calculator'],
  [/contacts/, 'contacts'],
  [/files|filemanager|myfiles|documentsui/, 'files'],
  [/notes|memo/, 'notes'],
  [/weather/, 'weather'],
  [/browser|\.chrome|firefox|opera|brave/, 'browser'],
  [/music|player/, 'music'],
  [/mail|outlook/, 'mail'],
  [/maps|navigation/, 'maps'],
  [/vending|appstore|galaxyapps|market/, 'store'],
  [/wallet|\.pay|paytm|phonepe/, 'wallet'],
  [/bank/, 'bank'],
  [/health|fit/, 'health'],
  [/translate/, 'translate'],
  [/recorder|voicenote/, 'voice-memos'],
  [/game/, 'games'],
  [/shop|amazon|flipkart|myntra/, 'shopping'],
  [/food|zomato|swiggy/, 'food'],
  [/torch|flashlight/, 'flashlight'],
  [/security|vpn/, 'security'],
  [/scanner|\.qr/, 'qr'],
  [/drive|cloud/, 'cloud'],
];

export function slotFor(packageName: string): string | undefined {
  const direct = PACKAGE_SLOT[packageName];
  if (direct) return direct;
  const p = packageName.toLowerCase();
  return PACKAGE_HINTS.find(([re]) => re.test(p))?.[1];
}

/** Themed icon image for an app, or undefined (the UI then draws a matte monogram tile). */
export function iconFor(theme: ThemeCollection, packageName: string): number | undefined {
  const slot = slotFor(packageName);
  return slot ? ICON_IMAGES[theme.id]?.signature?.[slot] : undefined;
}

/** Colours for the launcher: ink on light wallpapers, paper on dark ones. Matte panels take the icon tile tone. */
export function launcherLook(theme: ThemeCollection, photo?: { ink: 'dark' | 'light' }) {
  const lum = (h: string) => {
    const n = parseInt(h.slice(1), 16);
    return (0.2126 * ((n >> 16) & 255) + 0.7152 * ((n >> 8) & 255) + 0.0722 * (n & 255)) / 255;
  };
  const sorted = [...theme.palette].sort((a, b) => lum(a) - lum(b));
  const dark = sorted[0];
  const light = sorted[sorted.length - 1];
  // Text colour follows the measured brightness behind it: top band (clock) and bottom band (favourites).
  const tones = HOME_TONES[theme.homeWallpaper];
  const fallback = theme.mood.includes('light') ? 'light' : 'dark';
  const lightWallpaper = photo ? photo.ink === 'dark' : (tones?.top ?? fallback) === 'light';
  const lightBottom = photo ? photo.ink === 'dark' : (tones?.bottom ?? fallback) === 'light';
  return {
    fg: lightWallpaper ? dark : light,
    fgSoft: lightWallpaper ? `${dark}99` : `${light}99`,
    fgBottom: lightBottom ? dark : light,
    fgBottomSoft: lightBottom ? `${dark}99` : `${light}99`,
    accent: theme.accent,
    lightWallpaper,
    panel: theme.icon.bg[1],
    panelText: theme.icon.glyph,
    tile: theme.icon.bg[0],
  };
}

/** Visible apps for a query. Hidden apps appear only when the query is exactly the secret word. */
export function filterApps(apps: LaunchableApp[], query: string, hidden: string[], secret: string) {
  const q = query.trim().toLowerCase();
  const vault = !!secret && q === secret.trim().toLowerCase();
  if (vault) return { vault: true, list: apps.filter((a) => hidden.includes(appKey(a))) };
  const visible = apps.filter((a) => !hidden.includes(appKey(a)));
  if (!q) return { vault: false, list: visible };
  const starts = visible.filter((a) => a.label.toLowerCase().startsWith(q));
  const words = visible.filter((a) => !starts.includes(a) && a.label.toLowerCase().split(/\s+/).some((w) => w.startsWith(q)));
  const contains = visible.filter((a) => !starts.includes(a) && !words.includes(a) && a.label.toLowerCase().includes(q));
  return { vault: false, list: [...starts, ...words, ...contains] };
}

/** Groups an alphabetical app list into letter sections. */
export function sections(apps: LaunchableApp[]) {
  const out: { letter: string; data: LaunchableApp[] }[] = [];
  for (const a of apps) {
    const c = a.label.trim().charAt(0).toUpperCase();
    const letter = /[A-Z]/.test(c) ? c : '#';
    const last = out[out.length - 1];
    if (last && last.letter === letter) last.data.push(a);
    else out.push({ letter, data: [a] });
  }
  return out;
}

const DAYS = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];
const MONTHS = ['JANUARY', 'FEBRUARY', 'MARCH', 'APRIL', 'MAY', 'JUNE', 'JULY', 'AUGUST', 'SEPTEMBER', 'OCTOBER', 'NOVEMBER', 'DECEMBER'];

export function homeClock(now: Date) {
  const hh = String(now.getHours()).padStart(2, '0');
  const mm = String(now.getMinutes()).padStart(2, '0');
  return {
    weekday: DAYS[now.getDay()],
    time: `${hh}:${mm}`,
    date: `${String(now.getDate()).padStart(2, '0')} ${MONTHS[now.getMonth()]}`,
    year: String(now.getFullYear()),
  };
}

/** Sample apps so the launcher can be previewed on the web and in tests. */
export const DEMO_APPS: LaunchableApp[] = [
  ['Calculator', 'com.google.android.calculator'],
  ['Calendar', 'com.google.android.calendar'],
  ['Camera', 'com.google.android.GoogleCamera'],
  ['Chrome', 'com.android.chrome'],
  ['Clock', 'com.google.android.deskclock'],
  ['Contacts', 'com.google.android.contacts'],
  ['Gmail', 'com.google.android.gm'],
  ['Instagram', 'com.instagram.android'],
  ['Maps', 'com.google.android.apps.maps'],
  ['Messages', 'com.google.android.apps.messaging'],
  ['Netflix', 'com.netflix.mediaclient'],
  ['Phone', 'com.google.android.dialer'],
  ['Photos', 'com.google.android.apps.photos'],
  ['Pinterest', 'com.pinterest'],
  ['Settings', 'com.android.settings'],
  ['Spotify', 'com.spotify.music'],
  ['Telegram', 'org.telegram.messenger'],
  ['WhatsApp', 'com.whatsapp'],
  ['YouTube', 'com.google.android.youtube'],
  ['Zomato', 'com.application.zomato'],
].map(([label, packageName]) => ({ label, packageName, activity: `${packageName}.Main` }));
