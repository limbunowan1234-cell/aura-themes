# Launcher AD (Android)

A standalone Android home-screen launcher by Darjeeling Web Studio, built in Kotlin + Jetpack Compose for
Samsung Galaxy (target: S24, Android 16). No other launcher needed. It shares its wallpapers with the iOS Aura Themes app in this repo.

## Screens

Rendered from the real Compose UI at Galaxy S24 size (`./gradlew testDebugUnitTest --tests '*ScreensTest*' -Pscreens`, output in `app/build/screens/`). Sample apps and stats stand in for real ones.

**Six home styles** (long-press home → Home style), any accent colour:

| Text | HUD | Orbit | Glass | Terminal | Eclipse |
|---|---|---|---|---|---|
| ![](screens/10-style-text.jpg) | ![](screens/11-style-hud.jpg) | ![](screens/12-style-orbit.jpg) | ![](screens/13-style-glass.jpg) | ![](screens/18-style-terminal.jpg) | ![](screens/01-home.jpg) |

**Built-in cards and accents:**

| Weather | Agenda | Note (amber) | Screen time | HUD in red |
|---|---|---|---|---|
| ![](screens/19-card-weather.jpg) | ![](screens/20-card-agenda.jpg) | ![](screens/21-card-note-amber.jpg) | ![](screens/22-card-screen-time.jpg) | ![](screens/23-accent-red.jpg) |

**Advanced widgets and Control Center** (Big date, Analog, World clock, Month, Countdown, Year progress, System monitor, Quick toggles):

| Big date | Glass | HUD | Month | Terminal | Control Center |
|---|---|---|---|---|---|
| ![](screens/26-widget-big-date.jpg) | ![](screens/27-widgets-glass.jpg) | ![](screens/28-widgets-hud.jpg) | ![](screens/29-widgets-month.jpg) | ![](screens/30-widgets-terminal.jpg) | ![](screens/31-control-center.jpg) |

**Quick actions in search:**

| timer 10 min | 5 km in mi |
|---|---|
| ![](screens/24-search-timer.jpg) | ![](screens/25-search-units.jpg) |

| All apps (A–Z bar, categories) | With icons | Search | Maths | Menu | Gestures | Draw to open |
|---|---|---|---|---|---|---|
| ![](screens/02-all-apps.jpg) | ![](screens/02b-all-apps-icons.jpg) | ![](screens/14-search.jpg) | ![](screens/15-search-maths.jpg) | ![](screens/03-long-press-menu.jpg) | ![](screens/16-gestures.jpg) | ![](screens/17-draw-to-open.jpg) |

| Widget stack slid | Add widget | First open | Themes | Wallpapers | Icons | Preview |
|---|---|---|---|---|---|---|
| ![](screens/01b-home-widget-slid.jpg) | ![](screens/04-add-widget.jpg) | ![](screens/05-first-open.jpg) | ![](screens/06-settings-themes.jpg) | ![](screens/07-settings-wallpapers.jpg) | ![](screens/08-settings-icons.jpg) | ![](screens/09-wallpaper-preview.jpg) |

If Maven Central rate-limits Robolectric's downloads, add `-ProbolectricRepo=https://maven-central.storage-download.googleapis.com/maven2`.

## Features

| | |
|---|---|
| **6 home styles** | **Text** (words only, Olauncher/Niagara-like), **HUD** (sci-fi gauges for battery/RAM/storage, network speed, seconds), **Orbit** (favourites circle the eclipse; drag to spin), **Glass** (frosted neon cards), **Terminal** (command-line look over falling code), **Eclipse** (icon dock + clock). Switch any time from the long-press menu. |
| **Advanced widgets** | Big date (day, ordinal date and month in giant letters; on by default), Analog clock, World clock (pick 4 of 25 cities), Month calendar, Countdown (tap to set), Year progress, System monitor rings, Quick toggles. Stack height follows each card; optional auto-rotate every 7 s. |
| **Control Center** | Swipe down opens Launcher AD's own themed panel (big date, toggles, stats, note) with a button for Android notifications. The system shade itself can't be restyled by any launcher. |
| **Type** | Sora for clocks and display text, Inter for the interface (both SIL Open Font License, licences in `app/src/main/assets/licenses`). Text style's clock is now a widget card. |
| **Accent colours** | Style default, White, Cyan, Matrix green, Amber, Red, Violet, Pink, or **Wallpaper** (the wallpaper's main colour, brightened for black). |
| **Built-in cards** | Add widget → Launcher AD cards: **Weather** (Open-Meteo, no account; asks for rough location), **Agenda** (next events; asks for calendar), **Quick note**, **Screen time** (today's total + top apps; needs Usage access). They slide in the widget stack with app widgets and can be reordered/removed in Edit widgets. |
| **Quick actions** | Type in search: `torch`, `timer 10 min`, `90 sec`, `alarm 6:30` / `alarm 7pm`, `note buy milk`, unit conversions (`5 km in mi`, `30 c to f`, `70 kg = lb`, `2 gb in mb`), plus calendar events by title. |
| **Smart suggestions** | The drawer shows the apps you usually open at this time of day (learned on the phone only); search ties are ranked by your use. |
| **Gesture actions** | Swipe left/right/up/down and double-tap can each do: all apps, search, notifications, lock, flashlight, camera, phone, launcher menu, nothing, or open any app. |
| **Backup & restore** | Save all settings to a JSON file and restore them on a new phone (app widgets are re-added by hand: their ids belong to the old phone). |
| **Command search** | One box: apps (prefix, initials like "yt", skipped letters like "wtsp"), maths ("18% of 2450"), contacts (after you allow it), 18 settings pages ("brightness" → Display), web search. Keyboard Go runs the top result; tap an answer to copy it. |
| **App drawer** | A–Z letter bar (tap or slide), automatic categories (Social, Chat, Media, Money…), hidden apps. |
| **Live stats** | Battery, RAM, storage free, network ↓/↑, updated every second only while home is in front. |
| **Gestures** | Defaults: double-tap to lock (needs the "Launcher AD Lock" accessibility switch; Android may first need App info → ⋮ → Allow restricted settings for APK installs), swipe left/right open any app (default Camera/Phone), swipe up = apps, down = notifications, and **draw a shape** to open an app (long-press app → Draw a gesture). |
| **Animated background** | Moving star field + eclipse corona (HUD: scanning grid, Glass: aurora), shifts as you tilt the phone; pauses when home isn't visible. Off = your wallpaper. |
| **Home screen** | Your wallpaper, a slideable widget stack (Eclipse clock + any widgets, page dots) and a 5-app dock. |
| **Automatic setup** | Opening Launcher AD goes straight to Android's "Set as default home" dialog (no setup screens). After you accept, the Eclipse wallpapers are set on home + lock and the new home screen opens. If a phone doesn't show the dialog, the system Home-app setting opens instead. Android always requires that one confirmation. |
| **Any app's widgets** | Long-press home → **Add widget** lists every installed widget (weather, calendar, music, search…). Android asks once to allow Launcher AD to create widgets, then the widget's own setup screen if it has one. Widgets join the stack: swipe left/right between them, even over clickable widgets. **Edit widgets**: ◀ ▶ reorder, 4 sizes, remove. |
| **App drawer** | Swipe up (or tap ︿): all apps A–Z, search (keyboard Go opens the top result), work-profile apps marked. |
| **Themed icons, automatic** | Each app gets (1) a hand-drawn Eclipse line icon if mapped in `appfilter.xml`, else (2) its own Android 13+ monochrome icon in white, else (3) its icon in black and white inside the Eclipse ring. |
| **Long-press an app** | Add to / remove from dock · App info · Uninstall. |
| **Gestures** | Swipe down for notifications. Back and Home stay on the home screen and close the drawer/menus. |
| **Wallpapers & themes** | 108 wallpapers (106 shared + 2 original Eclipse), applied directly with `WallpaperManager`. |
| **Extras** | The icon pack still works in other launchers (ADW/Nova format), and there's a standalone AD Eclipse widget for them. |

No brand logos anywhere: apps map to generic glyphs (Ionicons, MIT).

## Build

```
npm run gen:android            # from repo root: icons, Eclipse wallpapers, appfilter, catalog (Python 3 + Pillow + NumPy)
cd android-theme
./gradlew testReleaseUnitTest  # catalogue, wallpapers, appfilter, dock + widget storage
./gradlew assembleRelease      # app/build/outputs/apk/release/app-release.apk
```

JDK 17+, Android SDK platform 36. CI: `.github/workflows/android-apk.yml` uploads `LauncherAD-android` on every push touching `android-theme/`.

## Install on the phone

1. Download the APK (GitHub Actions artifact, unzip) and open it on the phone. Allow "Install unknown apps"; tap **Install anyway** if Play Protect warns.
2. Open **Launcher AD**: Android's dialog appears by itself → choose Launcher AD → **Set as default**.
3. To go back: Settings → Apps → Choose default apps → Home app → One UI Home.

APKs are debug-signed unless the `AURA_KEYSTORE_*` secrets are set; builds with different keys can't update each other (uninstall first).

## Adding hand-drawn icons for more apps

Settings tab **Icons** → **Share list**, add the lines to `tools/gen/android_apps.json` with a slot name, run `npm run gen:android`, rebuild.
