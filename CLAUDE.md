# Aura Themes — handoff notes for Claude Code

Owner: Adhar Limbu, Darjeeling Web Studio. Keep replies concise; give complete copy-paste-ready files, not diffs. Ask before changing prices or logos.

## Constraints (decided)
- **No paid Apple Developer account.** Install route = unsigned `.ipa` from GitHub Actions → **Sideloadly** with a free Apple ID (apps expire after 7 days; re-sign to refresh).
- No App Store submission, TestFlight, In-App Purchase or WidgetKit until a paid account exists.
- iOS cannot apply wallpapers/icons from an app. "Apply" = copy image to clipboard + run the user's **"Aura Apply"** Shortcut (Get Clipboard → Set Wallpaper Photo), returning via `aura://applied`. Never claim something was applied unless the Shortcut reports back.
- All artwork must be original or properly licensed. No brand logos in icon packs.

## Stack
Expo SDK 58, React Native 0.88, TypeScript, Expo Router (`src/app`). Install packages with `EXPO_OFFLINE=1 npx expo install <pkg>` if the Expo API is unreachable. Expo APIs changed recently: read `node_modules/*/build/*.d.ts` before using one (e.g. `expo-media-library` uses `requestPermissionsAsync(true)` + `MediaLibrary.Asset.create(uri)`; `expo-file-system` uses `new File(...)`, `Paths`; navigation types come from `expo-router` / `expo-router/tabs`, not `@react-navigation/*`).

## Status
Done and verified: 106 procedural wallpapers + catalogue, 13 themes with 79-icon packs in 4 styles (Signature / Light / Dark / Tinted, 256px JPEG, 7 groups), Theme screen redesigned as an install kit with per-theme progress, Discover / Wallpapers / Themes / Favourites / Profile tabs, preview with Save / Share / Apply, search + filters, onboarding, guides, legal pages, Pro "coming soon" (no purchase). `npx tsc --noEmit` passes; `npx jest` = 31/31 passing (testTimeout 60s: screen tests load the 4,108-icon map); web export compiles.

NOT verified yet:
1. GitHub repo is live (limbunowan1234-cell/aura-themes, public). The iOS build succeeded on 2026-10-20 (pre-icon-kit); artifacts expire after 14 days.
2. Nothing tested on a real iPhone (Save to Photos permission flow, Shortcut Apply round-trip, `aura://applied` deep link, Set Wallpaper Photo wording in iOS 26).

## Android: Launcher AD (android-theme/)
Standalone home-screen launcher (category HOME), Kotlin + Compose, package `com.darjeelingwebstudio.aura.themes`, app name **Launcher AD**, target Samsung S24 (API 36, min 28). Adhar asked for no dependency on Nova/Lawnchair. Opening the app (while not default) immediately requests the HOME role — no setup screens; falls back to the Home-app setting if the dialog returns instantly (Android always shows one confirmation; never claim it can be silent) — then applies the Eclipse wallpapers once and opens home. Home: 6 switchable styles (Text default, HUD, Orbit, Glass, Terminal, Eclipse) in `launcher/Styles.kt` with accent colours (`Accent`, incl. wallpaper colour); built-in cards Weather (Open-Meteo, coarse location) / Agenda (calendar) / Note / Screen time (usage access) in `Cards.kt`, `Weather.kt`, plus Big date (default) / Analog / World clock / Month / Countdown / Year progress / System / Toggles in `AdvancedCards.kt`; own swipe-down Control Center (`ControlCenter.kt`; the system shade can't be themed); fonts Sora (display) + Inter (UI), OFL, in `res/font` + `ui/Fonts.kt` per Adhar's ECLORA brand guide (ECLORA is a proposed name only: app still called Launcher AD, ask before renaming/logo change); quick actions (torch, timer, alarm, note, unit conversion) in `Commands.kt`/`Calc.kt`; time-of-day suggestions (`Usage.kt`); assignable gesture actions (`GestureSlot`); JSON backup/restore; command search (`Commands.kt`, `Calc.kt`, contacts on request) with A–Z bar + categories (`Drawer.kt`); live stats (`Stats.kt`); gestures (`GestureUi.kt`, $1 recognizer in `Unistroke.kt`, double-tap lock via `LockService` accessibility service); animated tilt background (`LiveBackground.kt`); hidden apps; 5 favourites, swipe-up drawer with search, long-press app menu, swipe-down notifications (reflection, may silently fail), hosts any third-party widget via AppWidgetHost in a slideable HorizontalPager stack with the Eclipse clock (SwipeHostView intercepts horizontal drags over widgets; edit: reorder/resize/remove). Icons themed automatically: appfilter line icon → Android 13+ monochrome in white → greyscale in ring. Assets from `npm run gen:android` (`tools/gen/android.py`, mapping in `tools/gen/android_apps.json`); shared wallpapers copied from `assets/wallpapers` at build time. `./gradlew lintRelease testReleaseUnitTest assembleRelease` passes (21 tests + 33 opt-in screenshot tests, lint 0 errors; screens in `android-theme/screens/`). APK = `LauncherAD-android` artifact of `.github/workflows/android-apk.yml`, debug-signed unless `AURA_KEYSTORE_*` secrets exist. In this container: `--max-workers=1` (Maven Central rate-limits), SDK in the scratchpad, no KVM so no emulator.

NOT verified on Android yet (never run on a device/emulator): UI look, gesture feel (long-press/double-tap/draw thresholds), LockService enable flow + restricted settings, animated background battery use, weather fetch (location fix may be missing until another app gets one), usage-access/restricted-settings flow, timer/alarm hand-off to Samsung Clock, HOME role dialog on One UI, wallpaper apply (esp. lock), widget bind/configure flows with real widgets, notification swipe, icon quality, activity names in `android_apps.json`.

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
