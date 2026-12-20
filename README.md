# Aura Themes

A premium Android customisation app and launcher by **Darjeeling Web Studio**: 136 original wallpapers, 15 complete themes with matching icon packs, home-screen widgets, and **Aura Home** — a hidden, gesture-driven home screen with built-in widgets.

Built with Expo SDK 58, React Native 0.88, TypeScript and Expo Router.

## What's in the app

| Area | What works |
|---|---|
| Aura Home (launcher) | Set as the Android Home app. 6 designs (Widgets, Editorial, Centred, Minimal, Poster, Calendar), 6 font packs, unlimited home-screen and rail apps, "All apps" drawer (list or themed grid), secret-word vault for hidden apps, your own photo, Match lock screen |
| Built-in widgets | Music (now playing + controls), greeting with weather (Open-Meteo, any city) and battery, big clock, handwriting season card, glyph dock, Search pill |
| Discover | Greeting, Aura Home card, theme of the day, Trending / Recent / Editor's picks, category rails |
| Wallpapers | Categories, Dark / Light / Minimal / Lock-screen-ready filters, Popular / Newest / A–Z sort |
| Preview | Full-screen, Clean / Lock / Home overlays, Save to Gallery, Share, Favourite, related designs |
| Apply | Sets the wallpaper directly: Home screen, Lock screen or both (falls back to the system "Set as" sheet) |
| Themes | 15 sets: home + lock wallpaper, palette, install kit with progress, 124-icon pack in 5 styles |
| Icons | Original icons plus app logos (Simple Icons, CC0) for personal use. Aura is also an ADW/Nova icon pack ("Aura Ink") |
| Android widgets | Greeting, Quote, Day dial, Search — for other launchers (Aura Home draws its own) |
| Favourites | Wallpapers, themes, recently viewed. Stored on device, no account |
| Profile | Name, save history, Aura Home, widgets, guides, reduce motion, privacy, terms, licences, reset |

### Deliberately not claimed
- No launcher can draw on the lock screen; Aura sets the matching lock-screen wallpaper only.
- No in-app purchases yet. The Pro screen says "coming soon" with no buy button.

## Install on your Android phone

1. Push to `main` or any `claude/**` branch. GitHub Actions builds **Android APK**.
2. Download the **AuraThemes-apk** artifact, unzip, open `AuraThemes.apk` on the phone (allow installs from your browser/files app once).
3. New builds install over old ones; settings are kept.
4. To use Aura Home: Settings → Apps → Default apps → Home app → **Aura Themes**.

## Develop

```bash
npm install
npm run typecheck
npm test
npx expo start --web     # quick UI preview in a browser (launcher shows sample apps)
```

### Regenerate artwork (Python 3 + Pillow + NumPy)
```bash
npm run gen:wallpapers   # renders assets/wallpapers + src/data/wallpapers.generated.ts
npm run gen:icons        # renders assets/icons from src/data/themes.json
npm run gen:brand        # app icon + splash
npm run gen:tones        # wallpaper brightness for Aura Home text colours
python3 tools/gen/glyphs.py   # line glyphs for the Aura Home dock
```
Add a wallpaper by adding one line to `tools/gen/catalog.py`. Add a theme by adding an entry to `src/data/themes.json`.

## Project layout
```
src/app/              screens (Expo Router); launcher.tsx is Aura Home
src/launcher/         Aura Home designs, widgets, fonts, weather, model
src/widgets/          Android home-screen widgets (react-native-android-widget)
modules/aura-launcher Kotlin: app list, launch, HOME events, battery, music session
modules/aura-wallpaper Kotlin: set wallpaper directly
plugins/              config plugins: Home intent filter, icon pack
src/data/             catalogue, themes.json, generated asset maps
src/lib/actions.ts    Save to Gallery, Share, set wallpaper
tools/gen/            wallpaper, icon, glyph and brand generators
```
