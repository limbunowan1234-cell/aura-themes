# Launcher AD (Android)

A standalone Android home-screen launcher by Darjeeling Web Studio, built in Kotlin + Jetpack Compose for
Samsung Galaxy (target: S24, Android 16). No other launcher needed. It shares its wallpapers with the iOS Aura Themes app in this repo.

## Screens

Rendered from the real Compose UI at Galaxy S24 size (`./gradlew testDebugUnitTest --tests '*ScreensTest*' -Pscreens`, output in `app/build/screens/`). Sample apps stand in for installed ones.

| Home | Widget stack slid | All apps | Long-press | Add widget |
|---|---|---|---|---|
| ![](screens/01-home.jpg) | ![](screens/01b-home-widget-slid.jpg) | ![](screens/02-all-apps.jpg) | ![](screens/03-long-press-menu.jpg) | ![](screens/04-add-widget.jpg) |

| First open | Themes | Wallpapers | Icons | Preview |
|---|---|---|---|---|
| ![](screens/05-first-open.jpg) | ![](screens/06-settings-themes.jpg) | ![](screens/07-settings-wallpapers.jpg) | ![](screens/08-settings-icons.jpg) | ![](screens/09-wallpaper-preview.jpg) |

If Maven Central rate-limits Robolectric's downloads, add `-ProbolectricRepo=https://maven-central.storage-download.googleapis.com/maven2`.

## Features

| | |
|---|---|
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
