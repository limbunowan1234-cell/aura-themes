// "Widgets" design for Aura Home: swipeable widget pages (music · greeting & weather · big clock),
// a season card in handwriting, a dock of line glyphs and a search pill. All drawn by Aura Home itself.
import { Ionicons } from '@expo/vector-icons';
import { Image } from 'expo-image';
import React, { useEffect, useRef, useState } from 'react';
import { Animated, Easing, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import type { NowPlaying } from '../../modules/aura-launcher';
import { GLYPHS } from '../data/glyphs.generated';
import type { HomeFaceProps } from './HomeFace';
import { appKey, slotFor, type LaunchableApp } from './model';
import { greetingOf, seasonOf, type Weather } from './weather';

export interface WidgetsExtra {
  now: Date;
  nowPlaying: NowPlaying | null;
  mediaAccess: boolean;
  weather: Weather | null;
  placeName: string;
  railApps: LaunchableApp[];
  onMedia(cmd: 'toggle' | 'next' | 'previous'): void;
  onOpenPlayer(): void;
  onGrantMedia(): void;
  onSearch(): void;
}

const DAYS = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
const MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
const SCRIPT = { fontFamily: 'MrsSaintDelafield_400Regular', fontWeight: 'normal' as const };

/** An app as a bare line glyph, tinted; a letter when Aura has no glyph for it. */
export function AppGlyph({ app, size, color }: { app: LaunchableApp; size: number; color: string }) {
  const slot = slotFor(app.packageName);
  const src = slot ? GLYPHS[slot] : undefined;
  if (src) return <Image source={src} style={{ width: size, height: size }} tintColor={color} contentFit="contain" />;
  return (
    <View style={{ width: size, height: size, borderRadius: size / 2, borderWidth: 1.5, borderColor: color, alignItems: 'center', justifyContent: 'center' }}>
      <Text style={{ color, fontSize: size * 0.48, fontWeight: '700' }}>{app.label.trim().charAt(0).toUpperCase()}</Text>
    </View>
  );
}

/** Equaliser line: thin bars that breathe while music plays. */
function Wave({ color, playing, width }: { color: string; playing: boolean; width: number }) {
  const t = useRef(new Animated.Value(0)).current;
  useEffect(() => {
    if (!playing) {
      t.stopAnimation();
      return;
    }
    const loop = Animated.loop(Animated.timing(t, { toValue: 1, duration: 1400, easing: Easing.linear, useNativeDriver: true }));
    loop.start();
    return () => loop.stop();
  }, [playing, t]);
  const bars = Math.floor(width / 7);
  return (
    <View style={{ flexDirection: 'row', alignItems: 'center', height: 44, width, gap: 3 }}>
      {Array.from({ length: bars }, (_, i) => {
        const base = 0.25 + 0.75 * Math.abs(Math.sin(i * 1.7) * Math.cos(i * 0.45));
        const scale = t.interpolate({
          inputRange: [0, 0.5, 1],
          outputRange: playing ? [base, Math.max(0.15, 1 - base * 0.8), base] : [base * 0.35, base * 0.35, base * 0.35],
        });
        return <Animated.View key={i} style={{ width: 2.5, height: 44, borderRadius: 2, backgroundColor: color, opacity: 0.85, transform: [{ scaleY: scale }] }} />;
      })}
    </View>
  );
}

const isDarkInk = (hex: string) => {
  const n = parseInt(hex.slice(1, 7), 16);
  return 0.2126 * ((n >> 16) & 255) + 0.7152 * ((n >> 8) & 255) + 0.0722 * (n & 255) < 128;
};

/** Frosted card: a light veil on light wallpaper, a dark veil on dark. */
function Card({ children, light }: { children: React.ReactNode; light: boolean }) {
  return <View style={[styles.card, { backgroundColor: light ? 'rgba(255,255,255,0.34)' : 'rgba(10,10,12,0.34)' }]}>{children}</View>;
}

export function WidgetsFace(p: HomeFaceProps & { extra: WidgetsExtra }) {
  const { W, H, insets, look, font, extra } = p;
  const [page, setPage] = useState(0);
  const d = extra.now;
  const pageW = W;
  const np = extra.nowPlaying;
  const fg = look.fg;
  const fgB = look.fgBottom;
  const hh = String(d.getHours()).padStart(2, '0');
  const mm = String(d.getMinutes()).padStart(2, '0');
  const shortDate = `${DAYS[d.getDay()].slice(0, 3)}, ${d.getDate()} ${MONTHS[d.getMonth()].slice(0, 3)}`;
  const wx = extra.weather;
  // Bottom area: is the wallpaper light there (dark ink) or dark (light ink)?
  const lightBottom = isDarkInk(fgB);
  const onPill = lightBottom ? '#f4efe8' : '#141416';

  const music = (
    <View style={[styles.page, { width: pageW }]}>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: 18 }}>
        <Pressable
          onPress={() => extra.onMedia('toggle')}
          onLongPress={extra.onOpenPlayer}
          accessibilityLabel={np?.playing ? 'Pause' : 'Play'}
          style={[styles.playBtn, { borderColor: fg }]}
        >
          {np?.art ? <Image source={{ uri: np.art }} style={[StyleSheet.absoluteFill, { borderRadius: 40, opacity: 0.55 }]} contentFit="cover" /> : null}
          <View style={[styles.playInner, { backgroundColor: `${look.accent}cc` }]}>
            <Ionicons name={np?.playing ? 'pause' : 'play'} size={22} color="#fff" style={{ marginLeft: np?.playing ? 0 : 3 }} />
          </View>
        </Pressable>
        <Wave color={fg} playing={!!np?.playing} width={W - 24 * 2 - 80 - 18} />
      </View>
      <Pressable onPress={extra.mediaAccess ? extra.onOpenPlayer : extra.onGrantMedia} style={{ marginTop: 14 }}>
        <Text numberOfLines={1} style={[font.text, { color: fg, fontSize: 19 }]}>
          {np?.title ?? (extra.mediaAccess ? 'Nothing playing' : 'Your music')}
        </Text>
        <Text numberOfLines={1} style={[styles.sub, { color: fg }]}>
          {np ? np.artist || 'Now playing' : extra.mediaAccess ? 'Play something — controls work here' : 'Tap to show song names here'}
        </Text>
      </Pressable>
      <View style={styles.mediaRow}>
        <Pressable onPress={() => extra.onMedia('previous')} hitSlop={10} accessibilityLabel="Previous">
          <Ionicons name="play-skip-back" size={18} color={fg} />
        </Pressable>
        <Pressable onPress={() => extra.onMedia('toggle')} hitSlop={10} accessibilityLabel="Play or pause">
          <Ionicons name={np?.playing ? 'pause' : 'play'} size={20} color={fg} />
        </Pressable>
        <Pressable onPress={() => extra.onMedia('next')} hitSlop={10} accessibilityLabel="Next">
          <Ionicons name="play-skip-forward" size={18} color={fg} />
        </Pressable>
      </View>
    </View>
  );

  const greeting = (
    <View style={[styles.page, { width: pageW }]}>
      <Text style={[styles.sub, { color: fg, opacity: 0.8 }]}>{greetingOf(d)}</Text>
      <Pressable onLongPress={p.onHold} onPress={p.onCalendar} delayLongPress={550}>
        <Text style={[font.display, { color: fg, fontSize: 26, marginTop: 2 }]}>
          {DAYS[d.getDay()]}, {d.getDate()} {MONTHS[d.getMonth()]}
        </Text>
      </Pressable>
      <View style={styles.wxRow}>
        <Ionicons name={wx?.icon ?? 'partly-sunny-outline'} size={34} color={look.accent} />
        <Text style={[font.time, { color: fg, fontSize: 38, marginLeft: 10 }]}>{wx ? `${wx.temp}°` : '—'}</Text>
        <Text numberOfLines={2} style={[styles.sub, { color: fg, marginLeft: 12, flex: 1 }]}>
          {wx ? `${wx.text} · ${wx.high}° / ${wx.low}°\n${extra.placeName}` : `${extra.placeName}\nweather loads when online`}
        </Text>
      </View>
      {p.battery.level >= 0 ? (
        <View style={styles.batRow}>
          <View style={[styles.batShell, { borderColor: fg }]}>
            <View style={{ width: `${p.battery.level}%`, height: '100%', borderRadius: 3, backgroundColor: p.battery.charging ? look.accent : fg }} />
          </View>
          <Text style={[styles.sub, { color: fg, marginTop: 0, marginLeft: 10 }]}>
            Battery left {p.battery.level}%{p.battery.charging ? ' · charging' : ''}
          </Text>
        </View>
      ) : null}
    </View>
  );

  const bigClock = (
    <View style={[styles.page, { width: pageW }]}>
      <Pressable onPress={p.onClock}>
        <Text style={[font.time, styles.tight, { color: fg, fontSize: 84, lineHeight: 84 }]}>{hh}</Text>
        <Text style={[font.time, styles.tight, { color: look.accent, fontSize: 84, lineHeight: 84 }]}>{mm}</Text>
      </Pressable>
      <Pressable onLongPress={p.onHold} onPress={p.onCalendar} delayLongPress={550}>
        <Text style={[styles.sub, { color: fg, marginTop: 6 }]}>{shortDate}</Text>
      </Pressable>
    </View>
  );

  const quick = extra.railApps.slice(0, 3);
  const dockCount = p.favorites.length;

  return (
    <>
      {/* Widget pages */}
      <View style={[styles.abs, { top: insets.top + 14, left: 0, width: W }]}>
        <ScrollView
          horizontal
          pagingEnabled
          showsHorizontalScrollIndicator={false}
          onMomentumScrollEnd={(e) => setPage(Math.round(e.nativeEvent.contentOffset.x / pageW))}
          onScroll={(e) => setPage(Math.round(e.nativeEvent.contentOffset.x / pageW))}
          scrollEventThrottle={64}
        >
          {music}
          {greeting}
          {bigClock}
        </ScrollView>
        <View style={styles.dots}>
          {[0, 1, 2].map((i) => (
            <View key={i} style={[styles.dot, { backgroundColor: fg, opacity: i === page ? 0.95 : 0.3, width: i === page ? 14 : 5 }]} />
          ))}
        </View>
      </View>

      {/* Season card, dock, search */}
      <View style={[styles.abs, { left: 18, right: 18, bottom: insets.bottom + 18 }]}>
        <Card light={lightBottom}>
          <Text style={[styles.sub, { color: fgB, marginTop: 0 }]}>It's</Text>
          <Pressable onLongPress={p.onHold} delayLongPress={550}>
            <Text style={[SCRIPT, { color: fgB, fontSize: Math.min(64, H * 0.075), lineHeight: Math.min(80, H * 0.095), marginTop: 2 }]}>
              {seasonOf(d)}
            </Text>
          </Pressable>
          <Text numberOfLines={1} style={[styles.sub, { color: fgB, marginTop: -2 }]}>
            {shortDate} | {extra.placeName}
            {wx ? `, ${wx.text}` : ''}
          </Text>
          <View style={styles.quickRow}>
            {quick.map((a) => (
              <Pressable key={appKey(a)} onPress={() => p.onLaunch(a)} onLongPress={() => p.onAppLongPress(a)} style={[styles.round, { backgroundColor: fgB }]}>
                <AppGlyph app={a} size={19} color={onPill} />
              </Pressable>
            ))}
            <View style={{ flex: 1 }} />
            <Pressable onPress={p.onClock} style={[styles.timePill, { backgroundColor: look.accent }]} accessibilityLabel="Open clock">
              <Text style={styles.timePillText}>{hh}:{mm}</Text>
            </Pressable>
          </View>
        </Card>

        {dockCount ? (
          <ScrollView
            horizontal
            showsHorizontalScrollIndicator={false}
            style={{ marginTop: 18 }}
            contentContainerStyle={[styles.dock, dockCount <= 6 && { flexGrow: 1, justifyContent: 'space-between' }]}
          >
            {p.favorites.map((a) => (
              <Pressable key={appKey(a)} onPress={() => p.onLaunch(a)} onLongPress={() => p.onAppLongPress(a)} hitSlop={6} accessibilityLabel={a.label}>
                {({ pressed }) => (
                  <View style={{ opacity: pressed ? 0.5 : 1, alignItems: 'center', width: 44 }}>
                    <AppGlyph app={a} size={30} color={fgB} />
                    {p.favLabels ? <Text numberOfLines={1} style={[font.text, { color: fgB, fontSize: 10, marginTop: 5, width: 52, textAlign: 'center' }]}>{a.label}</Text> : null}
                  </View>
                )}
              </Pressable>
            ))}
          </ScrollView>
        ) : null}

        <Pressable onPress={extra.onSearch} style={[styles.search, { backgroundColor: fgB }]} accessibilityRole="search" accessibilityLabel="Search apps and the web">
          <Text style={[font.text, styles.searchText, { color: onPill }]}>Search</Text>
          <View style={[styles.searchGo, { backgroundColor: look.accent }]}>
            <Ionicons name="arrow-forward" size={18} color="#fff" />
          </View>
        </Pressable>
      </View>
    </>
  );
}

const styles = StyleSheet.create({
  abs: { position: 'absolute' },
  tight: { includeFontPadding: false },
  page: { paddingHorizontal: 24, paddingVertical: 6, minHeight: 200 },
  playBtn: { width: 80, height: 80, borderRadius: 40, borderWidth: 1.5, alignItems: 'center', justifyContent: 'center', overflow: 'hidden' },
  playInner: { width: 50, height: 50, borderRadius: 25, alignItems: 'center', justifyContent: 'center' },
  sub: { fontSize: 12.5, opacity: 0.75, marginTop: 3, letterSpacing: 0.2 },
  mediaRow: { flexDirection: 'row', alignItems: 'center', gap: 28, marginTop: 14 },
  wxRow: { flexDirection: 'row', alignItems: 'center', marginTop: 16 },
  batRow: { flexDirection: 'row', alignItems: 'center', marginTop: 18 },
  batShell: { width: 46, height: 14, borderRadius: 5, borderWidth: 1.2, padding: 1.5 },
  dots: { flexDirection: 'row', gap: 5, justifyContent: 'center', marginTop: 6 },
  dot: { height: 5, borderRadius: 3 },
  card: { borderRadius: 26, padding: 18, paddingBottom: 16 },
  quickRow: { flexDirection: 'row', alignItems: 'center', gap: 10, marginTop: 12 },
  round: { width: 40, height: 40, borderRadius: 20, alignItems: 'center', justifyContent: 'center' },
  timePill: { paddingHorizontal: 22, height: 40, borderRadius: 20, alignItems: 'center', justifyContent: 'center' },
  timePillText: { color: '#fff', fontSize: 14, fontWeight: '700', letterSpacing: 1 },
  dock: { alignItems: 'center', gap: 18, paddingHorizontal: 6 },
  search: { flexDirection: 'row', alignItems: 'center', height: 56, borderRadius: 28, marginTop: 18, paddingLeft: 24, paddingRight: 7 },
  searchText: { flex: 1, fontSize: 16 },
  searchGo: { width: 42, height: 42, borderRadius: 21, alignItems: 'center', justifyContent: 'center' },
});
