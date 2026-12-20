# Aura Themes — handoff notes for Claude Code

Owner: Adhar Limbu, Darjeeling Web Studio. Android only. Keep replies concise; give complete copy-paste-ready files, not diffs. Ask before changing prices or logos.

## Android (decided 2026-12-19)
- Android is the main target now: installable APK from `.github/workflows/android-apk.yml` (runs on pushes to main and `claude/**`; artifact `AuraThemes-apk`; signed builds are also published as a GitHub Release, stable link `releases/latest/download/AuraThemes.apk`, used by the Khabar Darjeeling Apps & Games listing). Signed with Aura's own private key (decided 2026-12-20, after Chrome flagged debug-key APKs as dangerous): `plugins/with-aura-signing.js` + repo secrets `AURA_KEYSTORE_BASE64` / `AURA_KEYSTORE_PASSWORD` (alias `aura`, SHA-256 B5:C9:5C:2F…53:EF:14). Never commit the keystore (public repo) and never change the key, or updates won't install over the app. Without the secrets the build falls back to the public debug key.
- Apply sets the wallpaper directly via the local module `modules/aura-wallpaper` (WallpaperManager, Home / Lock / Both); falls back to the system "Set as" sheet.
- Widgets (`src/widgets`, react-native-android-widget): Greeting, Quote, Day dial, Search. Cream or black ink. Picker previews: `node --experimental-strip-types tools/gen/widget_previews.mjs`.
- App logos are allowed for personal use (Adhar's decision): `tools/gen/brands.json` + Simple Icons (CC0) → "Apps" icon group. Masks: `node tools/gen/brand_masks.mjs`. Remove/rethink before any Play Store release (trademarks).
- `plugins/with-aura-icon-pack.js` makes Aura an ADW/Nova icon pack ("Aura Ink" = ink-coast/signature). Component names in brands.json / system-apps.json are best-known values; unverified on devices.
- Premium look matters: cream #ece6da, ink #0c0c0d, champagne #cbb68a.
- **Aura Home = Aura is a launcher** (decided 2026-12-19: "we are making launcher"). `src/app/launcher.tsx` + `src/launcher/*` + native `modules/aura-launcher` (app list, launch, HOME-press event, battery, notifications shade) + `plugins/with-aura-home.js` (HOME intent filter). Deliberately hidden UI: no icons on home; swipe up = "All apps" drawer, right-edge swipe = nameless pinned rail, swipe down = notifications, tap time/date = clock/calendar, hold weekday = settings, secret word in search = hidden-app vault. Default look Crimson Drift (matte). Hold-empty-space (or weekday) settings pick: 6 home designs (Widgets — default; widgets are independent (`WIDGET_CATALOG` in `src/launcher/WidgetsFace.tsx`: music, greeting, weather, battery, clock, season, quick apps, quote), each set to Top / Bottom / Off in settings, each stack swipes sideways (prefs `topWidgets`/`bottomWidgets`): music via media keys + AudioManager.isMusicActive (NO NotificationListener: Play Protect's India fraud protection blocks sideloaded APKs that declare one — decided 2026-12-20; never add BIND_NOTIFICATION_LISTENER_SERVICE, BIND_ACCESSIBILITY_SERVICE or SMS permissions), greeting/Open-Meteo weather (city setting, default Darjeeling)/battery, handwriting season card, glyph dock from `assets/glyphs` (`python3 tools/gen/glyphs.py`), Search pill — plus Editorial/Centred/Minimal/Poster/Calendar, `src/launcher/HomeFace.tsx`), 6 font packs (`src/launcher/style.ts`, @expo-google-fonts, OFL), unlimited home-screen apps and rail apps, drawer opens without keyboard (search icon / Search pill), drawer List/Grid (blurred theme wallpaper), own photo, Match lock screen. Text colour comes from measured wallpaper brightness (`npm run gen:tones` after changing a theme wallpaper). Android home-screen widgets cannot be added while Aura is the Home app (it is not an AppWidgetHost); the Widgets screen says so. HOME press opens /launcher; opening Aura from its icon shows the Studio (themes app).

## Stack
Expo SDK 58, React Native 0.88, TypeScript, Expo Router (`src/app`). Install packages with `EXPO_OFFLINE=1 npx expo install <pkg>` if the Expo API is unreachable. Expo APIs changed recently: read `node_modules/*/build/*.d.ts` before using one (e.g. `expo-media-library` uses `requestPermissionsAsync(true)` + `MediaLibrary.Asset.create(uri)`; `expo-file-system` uses `new File(...)`, `Paths`; navigation types come from `expo-router` / `expo-router/tabs`, not `@react-navigation/*`).

## Status
Android only (decided 2026-12-20: all iOS references removed — no iOS build, Shortcuts flow or iPhone wording). Done: 136 wallpapers, 15 themes × 124-icon packs, Aura Home launcher with widgets, Android widgets, direct wallpaper Apply. `npx tsc --noEmit` passes; `npx jest` passes. APK builds on every push to `claude/**`.

NOT verified on a real phone yet: launcher gestures, music widget, Open-Meteo weather, Match lock screen, icon-pack component names.

## Next steps
1. Adhar installs the latest APK and reports device issues → fix.
2. Polish weak wallpapers (Ascent stairs, Stardust, Desert/Glacier Contours).
3. Later: hosting third-party Android widgets inside Aura Home (AppWidgetHost), Pro collections, Play Store prep (remove brand logos first).

## Commands
```
npm install
npm run typecheck
npm test
npx expo start --web
npm run gen:wallpapers | gen:icons | gen:brand   # Python 3 + Pillow + NumPy
```
Tests live in `__tests__/`; screen tests that navigate are split into separate files because expo-router's test harness leaks state between renders in one file. Wrap `fireEvent` calls in `await act(async () => ...)`.
