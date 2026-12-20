# Aura Themes — handoff notes for Claude Code

Owner: Adhar Limbu, Darjeeling Web Studio. Keep replies concise; give complete copy-paste-ready files, not diffs. Ask before changing prices or logos.

## Android (decided 2026-12-19)
- Android is the main target now: installable APK from `.github/workflows/android-apk.yml` (runs on pushes to main and `claude/**`; artifact `AuraThemes-apk`). Signed with the Expo template's fixed debug keystore, so new builds install over old ones.
- iOS limits do NOT apply on Android: Apply sets the wallpaper directly via the local module `modules/aura-wallpaper` (WallpaperManager, Home / Lock / Both); falls back to the system "Set as" sheet.
- Widgets (`src/widgets`, react-native-android-widget): Greeting, Quote, Day dial, Search. Cream or black ink. Picker previews: `node --experimental-strip-types tools/gen/widget_previews.mjs`.
- App logos are allowed for personal use (Adhar's decision): `tools/gen/brands.json` + Simple Icons (CC0) → "Apps" icon group. Masks: `node tools/gen/brand_masks.mjs`. Remove/rethink before any Play Store release (trademarks).
- `plugins/with-aura-icon-pack.js` makes Aura an ADW/Nova icon pack ("Aura Ink" = ink-coast/signature). Component names in brands.json / system-apps.json are best-known values; unverified on devices.
- Premium look matters: cream #ece6da, ink #0c0c0d, champagne #cbb68a.
- **Aura Home = Aura is a launcher** (decided 2026-12-19: "we are making launcher"). `src/app/launcher.tsx` + `src/launcher/*` + native `modules/aura-launcher` (app list, launch, HOME-press event, battery, notifications shade) + `plugins/with-aura-home.js` (HOME intent filter). Deliberately hidden UI: no icons on home; swipe up = "All apps" drawer, right-edge swipe = nameless pinned rail, swipe down = notifications, tap time/date = clock/calendar, hold weekday = settings, secret word in search = hidden-app vault. Default look Crimson Drift (matte). Hold-empty-space (or weekday) settings pick: 6 home designs (Widgets — default: music via NotificationListener `AuraMediaListener` + media keys, greeting/Open-Meteo weather (city setting, default Darjeeling)/battery, handwriting season card, glyph dock from `assets/glyphs` (`python3 tools/gen/glyphs.py`), Search pill — plus Editorial/Centred/Minimal/Poster/Calendar, `src/launcher/HomeFace.tsx`), 6 font packs (`src/launcher/style.ts`, @expo-google-fonts, OFL), unlimited home-screen apps and rail apps, drawer opens without keyboard (search icon / Search pill), drawer List/Grid (blurred theme wallpaper), own photo, Match lock screen. Text colour comes from measured wallpaper brightness (`npm run gen:tones` after changing a theme wallpaper). Android home-screen widgets cannot be added while Aura is the Home app (it is not an AppWidgetHost); the Widgets screen says so. HOME press opens /launcher; opening Aura from its icon shows the Studio (themes app).

## Constraints (decided, iOS)
- **No paid Apple Developer account.** Install route = unsigned `.ipa` from GitHub Actions → **Sideloadly** with a free Apple ID (apps expire after 7 days; re-sign to refresh).
- No App Store submission, TestFlight, In-App Purchase or WidgetKit until a paid account exists.
- iOS cannot apply wallpapers/icons from an app. "Apply" = copy image to clipboard + run the user's **"Aura Apply"** Shortcut (Get Clipboard → Set Wallpaper Photo), returning via `aura://applied`. Never claim something was applied unless the Shortcut reports back.
- All artwork must be original or properly licensed. No brand logos in icon packs.

## Stack
Expo SDK 58, React Native 0.88, TypeScript, Expo Router (`src/app`). Install packages with `EXPO_OFFLINE=1 npx expo install <pkg>` if the Expo API is unreachable. Expo APIs changed recently: read `node_modules/*/build/*.d.ts` before using one (e.g. `expo-media-library` uses `requestPermissionsAsync(true)` + `MediaLibrary.Asset.create(uri)`; `expo-file-system` uses `new File(...)`, `Paths`; navigation types come from `expo-router` / `expo-router/tabs`, not `@react-navigation/*`).

## Status
Done and verified: 108 procedural wallpapers (incl. Ink Coast + Ink Coast Night) + catalogue, 14 themes with 124-icon packs (79 generic + 45 app logos) in 4 styles (Signature / Light / Dark / Tinted, 256px JPEG, 7 groups), Theme screen redesigned as an install kit with per-theme progress, Discover / Wallpapers / Themes / Favourites / Profile tabs, preview with Save / Share / Apply, search + filters, onboarding, guides, legal pages, Pro "coming soon" (no purchase). `npx tsc --noEmit` passes; `npx jest` = 35/35 passing (testTimeout 60s: screen tests load the 4,108-icon map); web export compiles.

NOT verified yet:
1. GitHub repo is live (limbunowan1234-cell/aura-themes, public). The iOS build succeeded on 2026-10-20 (pre-icon-kit); artifacts expire after 14 days.
2. Nothing tested on a real iPhone (Save to Photos permission flow, Shortcut Apply round-trip, `aura://applied` deep link, Set Wallpaper Photo wording in iOS 26).

## Next steps
1. Push the icon-kit commit and rebuild the IPA (`gh workflow run ios-unsigned-ipa.yml`; pushes to main didn't auto-trigger the first time).
2. Adhar installs via Sideloadly and reports device issues → fix.
3. Polish weak wallpapers (Ascent stairs, Stardust, Desert/Glacier Contours).
4. Later: native widgets, Pro collections, App Store prep (needs paid account).

## Commands
```
npm install
npm run typecheck
npm test
npx expo start --web
npm run gen:wallpapers | gen:icons | gen:brand   # Python 3 + Pillow + NumPy
```
Tests live in `__tests__/`; screen tests that navigate are split into separate files because expo-router's test harness leaks state between renders in one file. Wrap `fireEvent` calls in `await act(async () => ...)`.
