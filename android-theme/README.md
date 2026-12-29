# Aura Themes for Android

A native Kotlin + Jetpack Compose theme app built for Samsung Galaxy (tested target: S24, One UI / Android 16).
It sits next to the iOS Expo app in this repo and reuses the same wallpapers.

## What it does

| Feature | How |
|---|---|
| 108 wallpapers (106 shared + 2 Eclipse) | One-tap **Apply** to home, lock or both via `WallpaperManager`. Success is only shown when the system accepts the image. |
| Themes | Applies a theme's home + lock wallpapers together. |
| **Eclipse** icon pack (79 white line icons) | Standard ADW/Nova icon-pack format (`res/xml/appfilter.xml`, `drawable.xml`, `iconback`). Works in Nova, Lawnchair, Niagara, Smart, Action… **not** in Samsung One UI Home. |
| Apply in Nova | Sends Nova's `APPLY_ICON_THEME` intent; Nova asks the user to confirm. |
| Icon picker | Launchers can open Aura to pick one icon (`ACTION_PICK_ICON`). |
| Coverage check | Lists installed apps that have no mapped icon; **Share list** sends the exact lines to add to `tools/gen/android_apps.json`. |
| Aura Eclipse widget (4×2) | Live time + date, battery %, greeting. Battery/greeting refresh every 30 min and when the app opens. |
| Setup guide | Step-by-step for a Galaxy: install a launcher, set default home, icons, wallpapers, widget, lock screen. |

No brand logos anywhere: apps map to generic glyphs (Ionicons, MIT).

## Build

```
# from the repo root: regenerate icons, Eclipse wallpapers, appfilter, catalog
npm run gen:android            # Python 3 + Pillow + NumPy, needs node_modules (Ionicons font)

cd android-theme
./gradlew testReleaseUnitTest  # checks catalogue, wallpapers, appfilter
./gradlew assembleRelease      # app/build/outputs/apk/release/app-release.apk
```

Needs JDK 17+ and the Android SDK (platform 36). Shared wallpapers are copied from `../assets/wallpapers` at build time.
CI: `.github/workflows/android-apk.yml` builds the APK on every push that touches `android-theme/` and uploads it as an artifact.

## Install on the phone

1. Download `AuraThemes-android` from the latest successful GitHub Actions run and unzip it.
2. Copy the `.apk` to the phone (or download it there) and open it. Allow "Install unknown apps" for Files/Chrome when asked.
3. Play Protect may warn about an unknown developer — choose **Install anyway**.

APKs are signed with a debug key unless the `AURA_KEYSTORE_*` secrets are set. Builds signed by different keys
can't update each other: uninstall the old one first. Set up a real keystore before any Play Store release.

## Adding apps to the icon pack

Edit `tools/gen/android_apps.json` (`["package/activity", "slot"]`), run `npm run gen:android`, rebuild.
Activity names in the list are best-effort; the in-app coverage check shows what a real phone actually needs.
