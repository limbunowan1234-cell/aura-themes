// Aura Home — a hidden, gesture-driven home screen. Nothing on show: a weekday, the time, the wallpaper.
// Swipe up: app list (type to find, secret word reveals hidden apps). Right edge: pinned rail.
// Swipe down: notifications. Tap time/date: clock/calendar. Hold the weekday: settings.
import * as Haptics from 'expo-haptics';
import { Image } from 'expo-image';
import { router, useFocusEffect } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  Animated,
  AppState,
  BackHandler,
  Keyboard,
  PanResponder,
  Pressable,
  ScrollView,
  FlatList,
  SectionList,
  StyleSheet,
  Text,
  TextInput,
  View,
  useWindowDimensions,
} from 'react-native';
import { useFonts } from 'expo-font';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import * as L from '../../modules/aura-launcher';
import { getTheme, THEMES } from '../data/catalog';
import { WALLPAPER_FULL, WALLPAPER_THUMB } from '../data/wallpapers.generated';
import { homeBus } from '../launcher/bus';
import { appKey, DEMO_APPS, filterApps, homeClock, launcherLook, sections, type LaunchableApp } from '../launcher/model';
import { setWallpaperAndroid } from '../lib/actions';
import { setWallpaperAsync } from '../../modules/aura-wallpaper';
import { pickHomePhoto, removeHomePhoto } from '../launcher/photo';
import { HomeFace } from '../launcher/HomeFace';
import { WIDGET_CATALOG } from '../launcher/WidgetsFace';
import { AppTile, GestureGuide, Hairline, SERIF, SheetRow } from '../launcher/parts';
import { DESIGNS, FONT_FILES, FONTS, fontPack } from '../launcher/style';
import { fetchWeather, findPlace, type Weather } from '../launcher/weather';
import { Ionicons } from '@expo/vector-icons';
import { useStore } from '../store/store';

const RAIL_W = 86;
const EDGE = 34;

const loadApps = () => (L.launcherAvailable() ? L.getApps() : DEMO_APPS);
const tick = () => Haptics.selectionAsync().catch(() => {});

function weekOfYear(d: Date) {
  const start = new Date(d.getFullYear(), 0, 1);
  return Math.ceil(((d.getTime() - start.getTime()) / 86400000 + start.getDay() + 1) / 7);
}

export default function AuraHome() {
  const { state, setLauncher } = useStore();
  const prefs = state.launcher;
  const theme = getTheme(prefs.theme) ?? THEMES[0];
  const look = launcherLook(theme, prefs.photo ? { ink: prefs.photoInk } : undefined);
  const { width: W, height: H } = useWindowDimensions();
  const [fontsReady] = useFonts(FONT_FILES);
  const font = fontsReady ? fontPack(prefs.font) : FONTS[0];
  const insets = useSafeAreaInsets();

  const [apps, setApps] = useState<LaunchableApp[]>(loadApps);
  const [now, setNow] = useState(() => new Date());
  const [battery, setBattery] = useState(L.getBattery);
  const [panel, setPanel] = useState<'none' | 'drawer' | 'rail' | 'settings'>('none');
  const [query, setQuery] = useState('');
  const [searchOpen, setSearchOpen] = useState(false);
  const [musicOn, setMusicOn] = useState(L.isMusicActive);
  const [weather, setWeather] = useState<Weather | null>(null);
  const [cityState, setCityState] = useState<'idle' | 'busy' | 'missing'>('idle');
  const [actionsFor, setActionsFor] = useState<LaunchableApp | null>(null);
  const [isHome, setIsHome] = useState(L.isDefaultHome);
  const [lockState, setLockState] = useState<'idle' | 'busy' | 'done' | 'failed'>('idle');

  const panelRef = useRef(panel);
  panelRef.current = panel;
  const drawerY = useRef(new Animated.Value(H)).current;
  const railX = useRef(new Animated.Value(RAIL_W + 30)).current;
  const input = useRef<React.ComponentRef<typeof TextInput>>(null);

  // Live data: clock, battery, app list.
  useEffect(() => {
    const t = setInterval(() => setNow(new Date()), 10_000);
    const b = setInterval(() => setBattery(L.getBattery()), 60_000);
    const app = AppState.addEventListener('change', (s) => {
      if (s !== 'active') return;
      setNow(new Date());
      setBattery(L.getBattery());
      setApps(loadApps());
      setIsHome(L.isDefaultHome());
    });
    const pk = L.onPackagesChanged(() => setApps(loadApps()));
    return () => {
      clearInterval(t);
      clearInterval(b);
      app.remove();
      pk.remove();
    };
  }, []);

  // Music widget: is anything playing? (no permission needed)
  useEffect(() => {
    if (prefs.design !== 'widgets') return;
    const poll = () => {
      setMusicOn(L.isMusicActive());
    };
    poll();
    const t = setInterval(() => {
      if (AppState.currentState === 'active') poll();
    }, 2000);
    return () => clearInterval(t);
  }, [prefs.design]);

  // Weather: refresh every 30 minutes and whenever the city changes.
  useEffect(() => {
    if (prefs.design !== 'widgets') return;
    let alive = true;
    const load = () =>
      fetchWeather(prefs.place)
        .then((w) => alive && w && setWeather(w))
        .catch(() => {});
    load();
    const t = setInterval(load, 30 * 60_000);
    return () => {
      alive = false;
      clearInterval(t);
    };
  }, [prefs.design, prefs.place]);

  const closeAll = useCallback(() => {
    Keyboard.dismiss();
    setActionsFor(null);
    Animated.parallel([
      Animated.timing(drawerY, { toValue: H, duration: 240, useNativeDriver: true }),
      Animated.timing(railX, { toValue: RAIL_W + 30, duration: 200, useNativeDriver: true }),
    ]).start(() => {
      setPanel('none');
      setQuery('');
      setSearchOpen(false);
    });
  }, [H, drawerY, railX]);

  /** Opens the app drawer. The keyboard only comes up when asked for (search icon or the Search pill). */
  const openDrawer = useCallback(
    (withSearch = false) => {
      setPanel('drawer');
      setSearchOpen(withSearch);
      tick();
      Animated.spring(drawerY, { toValue: 0, useNativeDriver: true, damping: 24, stiffness: 210, mass: 0.9 }).start(() => {
        if (withSearch) input.current?.focus();
      });
    },
    [drawerY],
  );
  const startSearch = () => {
    setSearchOpen(true);
    setTimeout(() => input.current?.focus(), 60);
  };

  const openRail = useCallback(() => {
    setPanel('rail');
    tick();
    Animated.spring(railX, { toValue: 0, useNativeDriver: true, damping: 20, stiffness: 220 }).start();
  }, [railX]);

  // HOME while already home: fold everything away. Back on home does nothing.
  useEffect(() => homeBus.on(closeAll), [closeAll]);
  useFocusEffect(
    useCallback(() => {
      const sub = BackHandler.addEventListener('hardwareBackPress', () => {
        if (panelRef.current !== 'none') closeAll();
        return true;
      });
      return () => sub.remove();
    }, [closeAll]),
  );

  // Home-screen gestures. Panels follow the finger, then settle open or closed.
  const homePan = useMemo(
    () =>
      PanResponder.create({
        onMoveShouldSetPanResponder: (_, g) => panelRef.current === 'none' && (Math.abs(g.dx) > 12 || Math.abs(g.dy) > 12),
        onPanResponderMove: (_, g) => {
          if (g.x0 > W - EDGE && g.dx < 0 && Math.abs(g.dx) > Math.abs(g.dy)) {
            railX.setValue(Math.max(0, RAIL_W + 30 + g.dx));
          } else if (g.dy < 0 && Math.abs(g.dy) > Math.abs(g.dx)) {
            drawerY.setValue(Math.max(0, H + g.dy * 1.15));
          }
        },
        onPanResponderRelease: (_, g) => {
          const horizontal = Math.abs(g.dx) > Math.abs(g.dy);
          if (horizontal && g.x0 > W - EDGE && (g.dx < -40 || g.vx < -0.4)) return openRail();
          if (!horizontal && (g.dy < -H * 0.12 || g.vy < -0.45)) return openDrawer(false);
          if (!horizontal && g.dy > 50) L.expandNotifications();
          closeAll();
        },
        onPanResponderTerminate: () => closeAll(),
      }),
    [W, H, drawerY, railX, openDrawer, openRail, closeAll],
  );

  // Drag the drawer's top area down to close it.
  const drawerPan = useMemo(
    () =>
      PanResponder.create({
        onMoveShouldSetPanResponderCapture: (_, g) => g.dy > 14 && Math.abs(g.dy) > Math.abs(g.dx) * 1.4,
        onPanResponderMove: (_, g) => drawerY.setValue(Math.max(0, g.dy)),
        onPanResponderRelease: (_, g) => {
          if (g.dy > 110 || g.vy > 0.5) closeAll();
          else Animated.spring(drawerY, { toValue: 0, useNativeDriver: true, damping: 24, stiffness: 210 }).start();
        },
      }),
    [drawerY, closeAll],
  );

  const railPan = useMemo(
    () =>
      PanResponder.create({
        onMoveShouldSetPanResponder: (_, g) => g.dx > 10 && Math.abs(g.dx) > Math.abs(g.dy),
        onPanResponderMove: (_, g) => railX.setValue(Math.max(0, g.dx)),
        onPanResponderRelease: (_, g) => {
          if (g.dx > 30 || g.vx > 0.3) closeAll();
          else Animated.spring(railX, { toValue: 0, useNativeDriver: true }).start();
        },
      }),
    [railX, closeAll],
  );

  const launch = (a: LaunchableApp) => {
    tick();
    L.launchApp(a);
    setTimeout(closeAll, 350);
  };

  const { vault, list } = filterApps(apps, query, prefs.hidden, prefs.secret);
  const grouped = useMemo(() => sections(list), [list]);
  const pinned = prefs.pinned.map((k) => apps.find((a) => appKey(a) === k)).filter((a): a is LaunchableApp => !!a);
  const hiddenApps = apps.filter((a) => prefs.hidden.includes(appKey(a)));

  const togglePin = (a: LaunchableApp) => {
    const k = appKey(a);
    const on = prefs.pinned.includes(k);
    setLauncher({ pinned: on ? prefs.pinned.filter((x) => x !== k) : [...prefs.pinned, k] });
    setActionsFor(null);
  };
  const favorites = prefs.favorites.map((k) => apps.find((a) => appKey(a) === k)).filter((a): a is LaunchableApp => !!a);
  const toggleFav = (a: LaunchableApp) => {
    const k = appKey(a);
    const on = prefs.favorites.includes(k);
    setLauncher({ favorites: on ? prefs.favorites.filter((x) => x !== k) : [...prefs.favorites, k] });
    setActionsFor(null);
  };
  const openSettings = () => {
    Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Medium).catch(() => {});
    setIsHome(L.isDefaultHome());
    setPanel('settings');
  };
  const holdApp = (a: LaunchableApp) => {
    tick();
    setActionsFor(a);
  };
  /** Puts a widget in the top stack, the bottom stack, or nowhere (appended at the end). */
  const placeWidget = (id: string, where: 'top' | 'bottom' | 'off') => {
    const top = prefs.topWidgets.filter((x) => x !== id);
    const bottom = prefs.bottomWidgets.filter((x) => x !== id);
    if (where === 'top') top.push(id);
    if (where === 'bottom') bottom.push(id);
    setLauncher({ topWidgets: top, bottomWidgets: bottom });
  };
  /** Moves a widget one place earlier in its stack. */
  const raiseWidget = (id: string) => {
    for (const key of ['topWidgets', 'bottomWidgets'] as const) {
      const list = [...prefs[key]];
      const i = list.indexOf(id);
      if (i > 0) {
        [list[i - 1], list[i]] = [list[i], list[i - 1]];
        setLauncher({ [key]: list });
      }
    }
  };
  const toggleHide = (a: LaunchableApp) => {
    const k = appKey(a);
    const on = prefs.hidden.includes(k);
    setLauncher({ hidden: on ? prefs.hidden.filter((x) => x !== k) : [...prefs.hidden, k] });
    setActionsFor(null);
  };

  const clock = homeClock(now);
  const wallpaper = prefs.photo ? { uri: prefs.photo } : WALLPAPER_FULL[theme.homeWallpaper];
  const matchLockScreen = async () => {
    setLockState('busy');
    try {
      if (prefs.photo) {
        await setWallpaperAsync(prefs.photo, 'lock');
        setLockState('done');
      } else {
        const r = await setWallpaperAndroid(WALLPAPER_FULL[theme.lockWallpaper], `aura-home-lock-${theme.id}.jpg`, 'lock');
        setLockState(r.ok ? 'done' : 'failed');
      }
    } catch {
      setLockState('failed');
    }
  };
  const choosePhoto = async () => {
    try {
      const uri = await pickHomePhoto(prefs.photo);
      if (uri) setLauncher({ photo: uri });
    } catch {}
  };

  return (
    <View style={[styles.root, { backgroundColor: theme.palette[0] }]} {...homePan.panHandlers}>
      <StatusBar style={look.lightWallpaper ? 'dark' : 'light'} />
      {wallpaper ? <Image source={wallpaper} style={StyleSheet.absoluteFill} contentFit="cover" transition={250} /> : null}
      {prefs.photo ? (
        <View style={[StyleSheet.absoluteFill, { backgroundColor: prefs.photoInk === 'dark' ? 'rgba(255,250,245,0.10)' : 'rgba(8,4,5,0.18)' }]} pointerEvents="none" />
      ) : null}

      <Pressable style={StyleSheet.absoluteFill} onLongPress={openSettings} delayLongPress={600} accessibilityLabel="Hold for Aura Home settings" />
      <HomeFace
        design={prefs.design}
        fontId={fontsReady ? prefs.font : 'classic'}
        font={font}
        look={look}
        theme={theme}
        clock={clock}
        week={weekOfYear(now)}
        battery={battery}
        W={W}
        H={H}
        insets={insets}
        favorites={favorites}
        favLabels={prefs.favLabels}
        onLaunch={launch}
        onAppLongPress={holdApp}
        onHold={openSettings}
        onClock={() => L.openClock()}
        extra={{
          now,
          musicOn,
          weather,
          placeName: prefs.place.name,
          railApps: pinned,
          onMedia: (c) => {
            tick();
            L.mediaCommand(c);
            setTimeout(() => setMusicOn(L.isMusicActive()), 600);
          },
          onOpenPlayer: () => L.openMusicApp(),
          onSearch: () => openDrawer(true),
          top: prefs.topWidgets,
          bottom: prefs.bottomWidgets,
        }}
        onCalendar={() => L.openCalendar()}
      />
      <View style={[styles.handle, { backgroundColor: look.fg, top: H * 0.44 }]} pointerEvents="none" />

      {/* Rail */}
      {panel === 'rail' ? <Pressable style={StyleSheet.absoluteFill} onPress={closeAll} accessibilityLabel="Close rail" /> : null}
      <Animated.View
        {...railPan.panHandlers}
        pointerEvents={panel === 'rail' ? 'auto' : 'none'}
        style={[styles.rail, { backgroundColor: look.panel, top: H * 0.2, transform: [{ translateX: railX }] }]}
      >
        {pinned.length ? (
          <ScrollView style={{ maxHeight: H * 0.6 }} contentContainerStyle={{ gap: 16, alignItems: 'center' }} showsVerticalScrollIndicator={false}>
          {pinned.map((a) => (
            <Pressable key={appKey(a)} onPress={() => launch(a)} onLongPress={() => setActionsFor(a)} accessibilityLabel={a.label}>
              {({ pressed }) => (
                <View style={{ opacity: pressed ? 0.6 : 1, transform: [{ scale: pressed ? 0.94 : 1 }] }}>
                  <AppTile app={a} theme={theme} size={54} />
                </View>
              )}
            </Pressable>
          ))}
          </ScrollView>
        ) : (
          <Text style={[styles.railEmpty, { color: look.panelText }]}>Hold an app in the list to pin it here</Text>
        )}
      </Animated.View>

      {/* Drawer */}
      <Animated.View
        pointerEvents={panel === 'drawer' ? 'auto' : 'none'}
        style={[styles.drawer, { backgroundColor: look.panel, paddingTop: insets.top + 18, transform: [{ translateY: drawerY }] }]}
      >
        {wallpaper ? <Image source={wallpaper} style={StyleSheet.absoluteFill} contentFit="cover" blurRadius={36} /> : null}
        <View style={[StyleSheet.absoluteFill, { backgroundColor: look.panel, opacity: 0.86 }]} />
        <View {...drawerPan.panHandlers} style={styles.drawerHead}>
          <View style={styles.drawerTop}>
            <View>
              <Text style={[styles.kicker, { color: look.accent }]}>{vault ? 'VAULT' : `${list.length} APPS`}</Text>
              <Text style={[font.text, styles.drawerTitle, { color: look.panelText }]}>{vault ? 'Hidden apps' : 'All apps'}</Text>
            </View>
            <Pressable
              onPress={() => (searchOpen ? (setSearchOpen(false), setQuery(''), Keyboard.dismiss()) : startSearch())}
              hitSlop={14}
              accessibilityLabel={searchOpen ? 'Close search' : 'Search apps'}
              style={[styles.searchIcon, { borderColor: `${look.panelText}40` }]}
            >
              <Ionicons name={searchOpen ? 'close' : 'search'} size={20} color={look.panelText} />
            </Pressable>
          </View>
          {searchOpen ? (
          <TextInput
            ref={input}
            value={query}
            onChangeText={setQuery}
            placeholder="Type to find"
            placeholderTextColor={`${look.panelText}55`}
            selectionColor={look.accent}
            cursorColor={look.accent}
            autoCorrect={false}
            autoCapitalize="none"
            returnKeyType="go"
            onSubmitEditing={() => (list[0] ? launch(list[0]) : query.trim() && (L.openWebSearch(query.trim()), closeAll()))}
            style={[styles.search, font.text, { color: look.panelText, borderBottomColor: look.accent }]}
          />
          ) : null}
        </View>
        {prefs.drawer === 'grid' ? (
          <FlatList
            key="grid"
            data={list}
            numColumns={4}
            keyExtractor={(a) => appKey(a)}
            keyboardShouldPersistTaps="handled"
            keyboardDismissMode="on-drag"
            contentContainerStyle={{ paddingHorizontal: 14, paddingTop: 18, paddingBottom: insets.bottom + 60 }}
            renderItem={({ item }) => (
              <Pressable onPress={() => launch(item)} onLongPress={() => holdApp(item)} style={({ pressed }) => [styles.gridCell, pressed && { opacity: 0.55 }]}>
                <AppTile app={item} theme={theme} size={54} />
                <Text numberOfLines={1} style={[font.text, styles.gridLabel, { color: look.panelText }]}>{item.label}</Text>
              </Pressable>
            )}
          />
        ) : (
        <SectionList
          sections={grouped}
          keyExtractor={(a) => appKey(a)}
          keyboardShouldPersistTaps="handled"
          keyboardDismissMode="on-drag"
          stickySectionHeadersEnabled={false}
          contentContainerStyle={{ paddingHorizontal: 30, paddingBottom: insets.bottom + 60 }}
          renderSectionHeader={({ section }) => (
            <Text style={[styles.letter, { color: look.accent }]}>{section.letter}</Text>
          )}
          renderItem={({ item }) => (
            <Pressable
              onPress={() => launch(item)}
              onLongPress={() => holdApp(item)}
              style={({ pressed }) => [styles.appRow, pressed && { opacity: 0.5 }]}
            >
              <Text numberOfLines={1} style={[styles.appName, font.text, { color: look.panelText }]}>
                {item.label}
              </Text>
              {prefs.favorites.includes(appKey(item)) ? <Text style={[styles.favMark, { color: look.accent }]}>HOME</Text> : null}
              {prefs.pinned.includes(appKey(item)) ? <View style={[styles.pinDot, { backgroundColor: look.accent }]} /> : null}
            </Pressable>
          )}
          ListEmptyComponent={
            query.trim() ? (
              <Pressable onPress={() => (L.openWebSearch(query.trim()), closeAll())} style={styles.appRow}>
                <Text style={[styles.appName, { color: look.panelText, opacity: 0.7, fontStyle: 'italic' }]}>
                  Search the web for “{query.trim()}”
                </Text>
              </Pressable>
            ) : undefined
          }
        />
        )}
      </Animated.View>

      {/* Long-press actions for one app */}
      {actionsFor ? (
        <Pressable style={styles.scrim} onPress={() => setActionsFor(null)}>
          <Pressable style={[styles.sheet, { backgroundColor: look.panel, paddingBottom: insets.bottom + 18 }]}>
            <View style={styles.sheetHead}>
              <AppTile app={actionsFor} theme={theme} size={46} />
              <Text numberOfLines={1} style={[styles.sheetTitle, font.text, { color: look.panelText }]}>{actionsFor.label}</Text>
            </View>
            <Hairline color={look.panelText} />
            <SheetRow
              look={look}
              label={prefs.favorites.includes(appKey(actionsFor)) ? 'Remove from home screen' : 'Add to home screen'}
              detail={`${favorites.length} on home`}
              onPress={() => toggleFav(actionsFor)}
            />
            <Hairline color={look.panelText} />
            <SheetRow
              look={look}
              label={prefs.pinned.includes(appKey(actionsFor)) ? 'Remove from rail' : 'Pin to rail'}
              detail={`${pinned.length} on rail`}
              onPress={() => togglePin(actionsFor)}
            />
            <Hairline color={look.panelText} />
            <SheetRow
              look={look}
              label={prefs.hidden.includes(appKey(actionsFor)) ? 'Unhide' : 'Hide from list'}
              detail={prefs.secret ? 'secret word reveals' : 'set a secret word first'}
              onPress={() => toggleHide(actionsFor)}
            />
            <Hairline color={look.panelText} />
            <SheetRow look={look} label="App info" onPress={() => L.openAppInfo(actionsFor.packageName)} />
            <Hairline color={look.panelText} />
            <SheetRow look={look} label="Uninstall" danger onPress={() => L.uninstallApp(actionsFor.packageName)} />
          </Pressable>
        </Pressable>
      ) : null}

      {/* Settings (hold the weekday) */}
      {panel === 'settings' ? (
        <View style={[StyleSheet.absoluteFill, { backgroundColor: look.panel }]}>
          <ScrollView contentContainerStyle={{ padding: 30, paddingTop: insets.top + 30, paddingBottom: insets.bottom + 40 }} keyboardShouldPersistTaps="handled">
            <View style={styles.drawerTop}>
              <Text style={[styles.kicker, { color: look.accent }]}>AURA HOME</Text>
              <Pressable onPress={() => setPanel('none')} hitSlop={14} accessibilityLabel="Close settings">
                <Text style={[styles.kicker, { color: look.panelText }]}>CLOSE</Text>
              </Pressable>
            </View>
            <Text style={[styles.settingsTitle, font.text, { color: look.panelText }]}>Only you{'\n'}know the way in.</Text>

            <Text style={[styles.group, { color: look.accent }]}>HOME APP</Text>
            <SheetRow
              look={look}
              label={isHome ? 'Aura is your Home app' : 'Set Aura as Home app'}
              detail={isHome ? 'change' : 'Android settings'}
              onPress={() => L.openHomeSettings()}
            />

            <Text style={[styles.group, { color: look.accent }]}>DESIGN</Text>
            <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 10, paddingVertical: 6 }}>
              {DESIGNS.map((d) => {
                const on = prefs.design === d.id;
                return (
                  <Pressable
                    key={d.id}
                    onPress={() => setLauncher({ design: d.id })}
                    accessibilityState={{ selected: on }}
                    style={[styles.chip, { borderColor: on ? look.accent : `${look.panelText}30`, backgroundColor: on ? `${look.accent}22` : 'transparent' }]}
                  >
                    <Text style={[styles.chipTitle, { color: look.panelText }]}>{d.label}</Text>
                    <Text style={[styles.chipNote, { color: look.panelText }]}>{d.note}</Text>
                  </Pressable>
                );
              })}
            </ScrollView>

            <Text style={[styles.group, { color: look.accent }]}>FONT</Text>
            <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 10, paddingVertical: 6 }}>
              {FONTS.map((fp) => {
                const on = prefs.font === fp.id;
                return (
                  <Pressable
                    key={fp.id}
                    onPress={() => setLauncher({ font: fp.id })}
                    accessibilityLabel={`${fp.label} font`}
                    accessibilityState={{ selected: on }}
                    style={[styles.fontChip, { borderColor: on ? look.accent : `${look.panelText}30`, backgroundColor: on ? `${look.accent}22` : 'transparent' }]}
                  >
                    <Text style={[fontsReady ? fp.display : FONTS[0].display, { fontSize: 30, color: on ? look.accent : look.panelText }]}>Aa</Text>
                    <Text style={[fontsReady ? fp.time : FONTS[0].time, { fontSize: 18, color: look.panelText, marginTop: 2 }]}>12:45</Text>
                    <Text style={[styles.chipNote, { color: look.panelText, marginTop: 6 }]}>{fp.label}</Text>
                  </Pressable>
                );
              })}
            </ScrollView>

            <Text style={[styles.group, { color: look.accent }]}>HOME SCREEN APPS · {favorites.length}</Text>
            {favorites.length ? (
              <View style={styles.favRow}>
                {favorites.map((a) => (
                  <Pressable key={appKey(a)} onPress={() => toggleFav(a)} accessibilityLabel={`Remove ${a.label} from home`}>
                    <AppTile app={a} theme={theme} size={40} />
                  </Pressable>
                ))}
              </View>
            ) : null}
            <Text style={[styles.note, { color: look.panelText }]}>
              Swipe up, hold any app and choose “Add to home screen”. Tap an icon here to remove it.
            </Text>
            <SheetRow
              look={look}
              label="Names under icons"
              detail={prefs.favLabels ? 'on' : 'off'}
              onPress={() => setLauncher({ favLabels: !prefs.favLabels })}
            />
            <Hairline color={look.panelText} />

            <Text style={[styles.group, { color: look.accent }]}>APP DRAWER</Text>
            <SheetRow
              look={look}
              label="Layout"
              detail={prefs.drawer === 'grid' ? 'grid of themed icons — tap for list' : 'list of names — tap for grid'}
              onPress={() => setLauncher({ drawer: prefs.drawer === 'grid' ? 'list' : 'grid' })}
            />
            <Hairline color={look.panelText} />

            <Text style={[styles.group, { color: look.accent }]}>WIDGETS</Text>
            <Text style={[styles.note, { color: look.panelText, marginTop: 0, marginBottom: 6 }]}>
              Used by the Widgets design. Put each widget in the top or bottom stack, then swipe between them on your home screen.
            </Text>
            {WIDGET_CATALOG.map((w) => {
              const where = prefs.topWidgets.includes(w.id) ? 'top' : prefs.bottomWidgets.includes(w.id) ? 'bottom' : 'off';
              const pos = where === 'top' ? prefs.topWidgets.indexOf(w.id) : where === 'bottom' ? prefs.bottomWidgets.indexOf(w.id) : -1;
              return (
                <View key={w.id} style={styles.widgetRow}>
                  <View style={{ flex: 1 }}>
                    <Text style={[styles.widgetName, { color: look.panelText }]}>
                      {w.label}
                      {pos >= 0 ? <Text style={{ color: look.accent }}>{`  ${pos + 1}`}</Text> : null}
                    </Text>
                    <Text style={[styles.chipNote, { color: look.panelText }]}>{w.note}</Text>
                  </View>
                  {pos > 0 ? (
                    <Pressable onPress={() => raiseWidget(w.id)} hitSlop={8} accessibilityLabel={`Move ${w.label} earlier`} style={styles.widgetUp}>
                      <Ionicons name="arrow-up" size={16} color={look.panelText} />
                    </Pressable>
                  ) : null}
                  <View style={[styles.seg, { borderColor: `${look.panelText}30` }]}>
                    {(['top', 'bottom', 'off'] as const).map((k) => (
                      <Pressable
                        key={k}
                        onPress={() => placeWidget(w.id, k)}
                        accessibilityState={{ selected: where === k }}
                        accessibilityLabel={`${w.label}: ${k}`}
                        style={[styles.segBtn, where === k && { backgroundColor: k === 'off' ? `${look.panelText}22` : look.accent }]}
                      >
                        <Text style={[styles.segText, { color: where === k && k !== 'off' ? '#fff' : look.panelText }]}>{k === 'off' ? 'Off' : k === 'top' ? 'Top' : 'Bottom'}</Text>
                      </Pressable>
                    ))}
                  </View>
                </View>
              );
            })}
            <Hairline color={look.panelText} />
            <TextInput
              defaultValue={prefs.place.name}
              placeholder="Weather city"
              placeholderTextColor={`${look.panelText}55`}
              autoCorrect={false}
              selectionColor={look.accent}
              returnKeyType="done"
              onSubmitEditing={async (e) => {
                const q = e.nativeEvent.text.trim();
                if (!q) return;
                setCityState('busy');
                try {
                  const place = await findPlace(q);
                  if (place) {
                    setLauncher({ place });
                    setCityState('idle');
                  } else setCityState('missing');
                } catch {
                  setCityState('missing');
                }
              }}
              style={[styles.search, font.text, { color: look.panelText, borderBottomColor: look.accent, fontSize: 22 }]}
            />
            <Text style={[styles.note, { color: look.panelText }]}>
              {cityState === 'busy'
                ? 'Finding it…'
                : cityState === 'missing'
                  ? 'Could not find that place — check the spelling and that you are online.'
                  : `Weather for ${prefs.place.name}. Type another city and press done. Free Open-Meteo data, no location access.`}
            </Text>

            <Text style={[styles.group, { color: look.accent }]}>LOOK</Text>
            <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 12, paddingVertical: 6 }}>
              <Pressable onPress={choosePhoto} accessibilityLabel="Use my own photo" accessibilityState={{ selected: !!prefs.photo }}>
                {prefs.photo ? (
                  <Image source={{ uri: prefs.photo }} style={[styles.lookThumb, { borderColor: look.accent }]} contentFit="cover" />
                ) : (
                  <View style={[styles.lookThumb, styles.lookAdd, { borderColor: `${look.panelText}40` }]}>
                    <Text style={[styles.lookPlus, { color: look.panelText }]}>+</Text>
                  </View>
                )}
                <Text numberOfLines={1} style={[styles.lookName, { color: look.panelText, opacity: prefs.photo ? 1 : 0.5 }]}>
                  {prefs.photo ? 'Change photo' : 'Your photo'}
                </Text>
              </Pressable>
              {THEMES.map((t) => {
                const on = !prefs.photo && t.id === theme.id;
                return (
                  <Pressable key={t.id} onPress={() => (removeHomePhoto(prefs.photo), setLauncher({ theme: t.id, photo: '' }))} accessibilityLabel={t.name} accessibilityState={{ selected: on }}>
                    <Image
                      source={WALLPAPER_THUMB[t.homeWallpaper]}
                      style={[styles.lookThumb, { borderColor: on ? look.accent : 'transparent' }]}
                      contentFit="cover"
                    />
                    <Text numberOfLines={1} style={[styles.lookName, { color: look.panelText, opacity: on ? 1 : 0.5 }]}>{t.name}</Text>
                  </Pressable>
                );
              })}
            </ScrollView>

            {prefs.photo ? (
              <>
                <SheetRow
                  look={look}
                  label="Text colour"
                  detail={prefs.photoInk === 'dark' ? 'dark ink — tap for light' : 'light — tap for dark ink'}
                  onPress={() => setLauncher({ photoInk: prefs.photoInk === 'dark' ? 'light' : 'dark' })}
                />
                <Hairline color={look.panelText} />
                <Text style={[styles.note, { color: look.panelText }]}>
                  Accent and app icons follow {theme.name}. Pick a theme above to go back to Aura artwork.
                </Text>
              </>
            ) : null}

            <Text style={[styles.group, { color: look.accent }]}>LOCK SCREEN</Text>
            <SheetRow
              look={look}
              label="Match lock screen"
              detail={{ idle: prefs.photo ? 'your photo' : `${theme.name} lock art`, busy: 'setting…', done: 'done', failed: 'not allowed here' }[lockState]}
              onPress={matchLockScreen}
            />
            <Hairline color={look.panelText} />
            <Text style={[styles.note, { color: look.panelText }]}>
              Android keeps its own clock and notifications on the lock screen; no launcher can replace them. This sets the
              matching wallpaper there.
            </Text>

            <Text style={[styles.group, { color: look.accent }]}>SECRET WORD</Text>
            <TextInput
              defaultValue={prefs.secret}
              onEndEditing={(e) => setLauncher({ secret: e.nativeEvent.text.trim() })}
              onSubmitEditing={(e) => setLauncher({ secret: e.nativeEvent.text.trim() })}
              placeholder="Choose a word"
              placeholderTextColor={`${look.panelText}55`}
              secureTextEntry
              autoCapitalize="none"
              autoCorrect={false}
              selectionColor={look.accent}
              style={[styles.search, { color: look.panelText, borderBottomColor: look.accent, fontSize: 24 }]}
            />
            <Text style={[styles.note, { color: look.panelText }]}>
              Hidden apps never appear in the list. Type this word in the app search to open the vault.
            </Text>

            <Text style={[styles.group, { color: look.accent }]}>HIDDEN · {hiddenApps.length}</Text>
            {hiddenApps.length ? (
              hiddenApps.map((a) => (
                <React.Fragment key={appKey(a)}>
                  <SheetRow look={look} label={a.label} detail="unhide" onPress={() => toggleHide(a)} />
                  <Hairline color={look.panelText} />
                </React.Fragment>
              ))
            ) : (
              <Text style={[styles.note, { color: look.panelText }]}>Hold any app in the list and choose “Hide”.</Text>
            )}

            <Text style={[styles.group, { color: look.accent }]}>RAIL · {pinned.length}</Text>
            <SheetRow look={look} label="Clear the rail" onPress={() => setLauncher({ pinned: [] })} />
            <Hairline color={look.panelText} />
            <SheetRow look={look} label="Show the gesture guide" onPress={() => (setPanel('none'), setLauncher({ guided: false }))} />
            <Hairline color={look.panelText} />
            <SheetRow look={look} label="Open Aura Studio" detail="themes · icons · widgets" onPress={() => (setPanel('none'), router.push('/(tabs)'))} />
            <Hairline color={look.panelText} />
            <SheetRow look={look} label="Android settings" onPress={() => L.openSettings()} />
          </ScrollView>
        </View>
      ) : null}

      {!prefs.guided ? <GestureGuide look={look} onDone={() => setLauncher({ guided: true })} /> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, overflow: 'hidden' },
  weekday: { fontWeight: '900', includeFontPadding: false },
  meta: { position: 'absolute', alignItems: 'flex-end' },
  time: { fontSize: 66, fontWeight: '200', letterSpacing: -2, fontVariant: ['tabular-nums'], includeFontPadding: false },
  date: { fontSize: 12, letterSpacing: 4, fontWeight: '700', marginTop: 2 },
  rule: { width: 30, height: 2, borderRadius: 1, marginVertical: 14 },
  small: { fontSize: 10, letterSpacing: 3.4, fontWeight: '600' },
  colophon: { position: 'absolute', fontSize: 10, letterSpacing: 3.4, fontWeight: '600' },
  handle: { position: 'absolute', right: 5, width: 2, height: 46, borderRadius: 1, opacity: 0.16 },
  rail: {
    position: 'absolute',
    right: 0,
    width: RAIL_W,
    paddingVertical: 18,
    alignItems: 'center',
    gap: 16,
    borderTopLeftRadius: 30,
    borderBottomLeftRadius: 30,
    elevation: 12,
  },
  railEmpty: { fontSize: 11, lineHeight: 16, textAlign: 'center', paddingHorizontal: 10, opacity: 0.6, fontFamily: SERIF, fontStyle: 'italic' },
  drawer: { ...StyleSheet.absoluteFill },
  drawerHead: { paddingHorizontal: 30, paddingBottom: 6 },
  drawerTop: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  kicker: { fontSize: 11, letterSpacing: 4, fontWeight: '700' },
  search: { fontFamily: SERIF, fontSize: 34, paddingVertical: 10, marginTop: 14, borderBottomWidth: 1, outlineStyle: 'none' } as object,
  letter: { fontSize: 11, letterSpacing: 3, fontWeight: '700', paddingTop: 22, paddingBottom: 4 },
  appRow: { flexDirection: 'row', alignItems: 'center', paddingVertical: 9 },
  appName: { fontFamily: SERIF, fontSize: 25, flexShrink: 1 },
  drawerTitle: { fontSize: 30, marginTop: 4 },
  searchIcon: { width: 44, height: 44, borderRadius: 22, borderWidth: 1, alignItems: 'center', justifyContent: 'center' },
  widgetRow: { flexDirection: 'row', alignItems: 'center', gap: 10, paddingVertical: 12 },
  widgetName: { fontSize: 13, letterSpacing: 2, fontWeight: '700', textTransform: 'uppercase' },
  widgetUp: { width: 30, height: 30, borderRadius: 15, alignItems: 'center', justifyContent: 'center' },
  seg: { flexDirection: 'row', borderWidth: 1, borderRadius: 999, padding: 3 },
  segBtn: { paddingHorizontal: 10, paddingVertical: 6, borderRadius: 999 },
  segText: { fontSize: 11, fontWeight: '700', letterSpacing: 0.6 },
  favMark: { fontSize: 9, letterSpacing: 2, fontWeight: '700', marginLeft: 10 },
  drawerGlow: { position: 'absolute', top: -120, right: -80, width: 260, height: 260, borderRadius: 130, opacity: 0.12 },
  gridCell: { width: '25%', alignItems: 'center', marginBottom: 22 },
  gridLabel: { fontSize: 11, marginTop: 7, paddingHorizontal: 4, textAlign: 'center' },
  chip: { borderWidth: 1, borderRadius: 18, paddingHorizontal: 16, paddingVertical: 12, width: 150 },
  chipTitle: { fontSize: 13, letterSpacing: 2, fontWeight: '700', textTransform: 'uppercase' },
  chipNote: { fontSize: 11, opacity: 0.6, marginTop: 4 },
  fontChip: { borderWidth: 1, borderRadius: 18, paddingHorizontal: 16, paddingVertical: 12, alignItems: 'center', minWidth: 92 },
  favRow: { flexDirection: 'row', flexWrap: 'wrap', gap: 12, marginTop: 10 },
  pinDot: { width: 5, height: 5, borderRadius: 3, marginLeft: 10 },
  scrim: { ...StyleSheet.absoluteFill, backgroundColor: 'rgba(8,4,5,0.55)', justifyContent: 'flex-end' },
  sheet: { borderTopLeftRadius: 30, borderTopRightRadius: 30, paddingHorizontal: 28, paddingTop: 24 },
  sheetHead: { flexDirection: 'row', alignItems: 'center', gap: 16, marginBottom: 18 },
  sheetTitle: { fontFamily: SERIF, fontSize: 26, flexShrink: 1 },
  settingsTitle: { fontFamily: SERIF, fontSize: 36, lineHeight: 42, marginTop: 26 },
  group: { fontSize: 11, letterSpacing: 4, fontWeight: '700', marginTop: 34, marginBottom: 4 },
  lookThumb: { width: 76, height: 150, borderRadius: 16, borderWidth: 2 },
  lookAdd: { alignItems: 'center', justifyContent: 'center', borderStyle: 'dashed', borderWidth: 1 },
  lookPlus: { fontSize: 34, fontWeight: '200', opacity: 0.7 },
  lookName: { fontSize: 10, letterSpacing: 1.4, marginTop: 6, width: 76, textAlign: 'center' },
  note: { fontSize: 13, lineHeight: 20, opacity: 0.55, marginTop: 10, fontFamily: SERIF, fontStyle: 'italic' },
});
