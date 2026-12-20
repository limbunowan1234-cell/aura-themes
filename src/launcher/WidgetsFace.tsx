// "Widgets" design for Aura Home: independent widgets the user picks for two swipeable stacks
// (top and bottom), a dock of line glyphs and a search pill. All drawn by Aura Home itself.
import { Ionicons } from '@expo/vector-icons';
import { Image } from 'expo-image';
import React, { useEffect, useRef, useState } from 'react';
import { Animated, Easing, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { GLYPHS } from '../data/glyphs.generated';
import type { HomeFaceProps } from './HomeFace';
import { appKey, slotFor, type LaunchableApp } from './model';
import { quoteFor } from '../widgets/design';
import { greetingOf, seasonOf, type Weather } from './weather';

export interface WidgetsExtra {
  now: Date;
  /** Some app is playing audio right now. */
  musicOn: boolean;
  weather: Weather | null;
  placeName: string;
  railApps: LaunchableApp[];
  onMedia(cmd: 'toggle' | 'next' | 'previous'): void;
  onOpenPlayer(): void;
  onSearch(): void;
  /** Widget ids for the top and bottom stacks, in order. */
  top: string[];
  bottom: string[];
}

/** Every widget Aura Home can show. Each one stands alone; the user chooses where it goes. */
export const WIDGET_CATALOG: { id: string; label: string; note: string }[] = [
  { id: 'music', label: 'Music', note: 'Play, pause, skip, waveform' },
  { id: 'greeting', label: 'Greeting', note: 'Good morning + full date' },
  { id: 'weather', label: 'Weather', note: 'Temperature, sky, high / low' },
  { id: 'battery', label: 'Battery', note: 'Big percentage and bar' },
  { id: 'clock', label: 'Big clock', note: 'Hours over minutes' },
  { id: 'season', label: 'Season', note: '“It’s Winter” in handwriting' },
  { id: 'quick', label: 'Quick apps', note: 'Rail apps as round buttons + time' },
  { id: 'quote', label: 'Quote', note: 'A new line every day' },
];

export const DEFAULT_TOP = ['music', 'greeting', 'clock'];
export const DEFAULT_BOTTOM = ['season', 'weather', 'quick'];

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

type Ctx = {
  p: HomeFaceProps & { extra: WidgetsExtra };
  c: string; // ink colour
  onC: string; // ink on a filled pill of colour c
};

function Music({ p, c }: Ctx) {
  const { extra, W } = p;
  const playing = extra.musicOn;
  return (
    <>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: 18 }}>
        <Pressable onPress={() => extra.onMedia('toggle')} onLongPress={extra.onOpenPlayer} accessibilityLabel={playing ? 'Pause' : 'Play'} style={[styles.playBtn, { borderColor: c }]}>
          <View style={[styles.playInner, { backgroundColor: `${p.look.accent}cc` }]}>
            <Ionicons name={playing ? 'pause' : 'play'} size={22} color="#fff" style={{ marginLeft: playing ? 0 : 3 }} />
          </View>
        </Pressable>
        <Wave color={c} playing={playing} width={Math.min(W - 160, 240)} />
      </View>
      <Pressable onPress={extra.onOpenPlayer} style={{ marginTop: 12 }}>
        <Text numberOfLines={1} style={[p.font.text, { color: c, fontSize: 19 }]}>{playing ? 'Now playing' : 'Your music'}</Text>
        <Text numberOfLines={1} style={[styles.sub, { color: c }]}>{playing ? 'Tap to open your player' : 'Tap to open your music app'}</Text>
      </Pressable>
      <View style={styles.mediaRow}>
        <Pressable onPress={() => extra.onMedia('previous')} hitSlop={10} accessibilityLabel="Previous"><Ionicons name="play-skip-back" size={18} color={c} /></Pressable>
        <Pressable onPress={() => extra.onMedia('toggle')} hitSlop={10} accessibilityLabel="Play or pause"><Ionicons name={playing ? 'pause' : 'play'} size={20} color={c} /></Pressable>
        <Pressable onPress={() => extra.onMedia('next')} hitSlop={10} accessibilityLabel="Next"><Ionicons name="play-skip-forward" size={18} color={c} /></Pressable>
      </View>
    </>
  );
}

function Greeting({ p, c }: Ctx) {
  const d = p.extra.now;
  return (
    <>
      <Text style={[styles.sub, { color: c, marginTop: 0 }]}>{greetingOf(d)}</Text>
      <Pressable onPress={p.onCalendar} onLongPress={p.onHold} delayLongPress={550}>
        <Text style={[p.font.display, { color: c, fontSize: 30, marginTop: 4 }]}>{DAYS[d.getDay()]},</Text>
        <Text style={[p.font.display, { color: c, fontSize: 30 }]}>{d.getDate()} {MONTHS[d.getMonth()]}</Text>
      </Pressable>
      <View style={[styles.rule, { backgroundColor: p.look.accent }]} />
      <Text style={[styles.sub, { color: c }]}>Week {p.week} · {p.clock.year}</Text>
    </>
  );
}

function WeatherW({ p, c }: Ctx) {
  const wx = p.extra.weather;
  return (
    <>
      <Text style={[styles.sub, { color: c, marginTop: 0 }]}>{p.extra.placeName}</Text>
      <View style={styles.wxRow}>
        <Ionicons name={wx?.icon ?? 'partly-sunny-outline'} size={44} color={p.look.accent} />
        <Text style={[p.font.time, { color: c, fontSize: 56, marginLeft: 12 }]}>{wx ? `${wx.temp}°` : '—'}</Text>
      </View>
      <Text style={[styles.sub, { color: c }]}>{wx ? `${wx.text} · high ${wx.high}° · low ${wx.low}°` : 'Weather loads when you are online'}</Text>
    </>
  );
}

function BatteryW({ p, c }: Ctx) {
  const b = p.battery;
  const lvl = Math.max(0, b.level);
  return (
    <>
      <Text style={[styles.sub, { color: c, marginTop: 0 }]}>{b.charging ? 'Charging' : 'Battery left'}</Text>
      <Text style={[p.font.time, { color: c, fontSize: 56 }]}>{b.level >= 0 ? `${b.level}%` : '—'}</Text>
      <View style={[styles.bigBat, { borderColor: c }]}>
        <View style={{ width: `${lvl}%`, height: '100%', borderRadius: 6, backgroundColor: b.charging || lvl <= 20 ? p.look.accent : c }} />
      </View>
    </>
  );
}

function ClockW({ p, c }: Ctx) {
  const [hh, mm] = p.clock.time.split(':');
  return (
    <>
      <Pressable onPress={p.onClock}>
        <Text style={[p.font.time, styles.tight, { color: c, fontSize: 84, lineHeight: 84 }]}>{hh}</Text>
        <Text style={[p.font.time, styles.tight, { color: p.look.accent, fontSize: 84, lineHeight: 84 }]}>{mm}</Text>
      </Pressable>
      <Pressable onPress={p.onCalendar} onLongPress={p.onHold} delayLongPress={550}>
        <Text style={[styles.sub, { color: c, marginTop: 6 }]}>{shortDate(p.extra.now)}</Text>
      </Pressable>
    </>
  );
}

function Season({ p, c }: Ctx) {
  const d = p.extra.now;
  const wx = p.extra.weather;
  return (
    <>
      <Text style={[styles.sub, { color: c, marginTop: 0 }]}>It's</Text>
      <Text style={[SCRIPT, { color: c, fontSize: Math.min(64, p.H * 0.075), lineHeight: Math.min(80, p.H * 0.095), marginTop: 2 }]}>{seasonOf(d)}</Text>
      <Text numberOfLines={1} style={[styles.sub, { color: c, marginTop: -2 }]}>
        {shortDate(d)} | {p.extra.placeName}
        {wx ? `, ${wx.text}` : ''}
      </Text>
    </>
  );
}

function Quick({ p, c, onC }: Ctx) {
  const quick = p.extra.railApps.slice(0, 4);
  return (
    <>
      <Text style={[styles.sub, { color: c, marginTop: 0 }]}>{quick.length ? 'Quick apps' : 'Pin apps to the rail to see them here'}</Text>
      <View style={styles.quickRow}>
        {quick.map((a) => (
          <Pressable key={appKey(a)} onPress={() => p.onLaunch(a)} onLongPress={() => p.onAppLongPress(a)} style={[styles.round, { backgroundColor: c }]} accessibilityLabel={a.label}>
            <AppGlyph app={a} size={20} color={onC} />
          </Pressable>
        ))}
        <View style={{ flex: 1 }} />
        <Pressable onPress={p.onClock} style={[styles.timePill, { backgroundColor: p.look.accent }]} accessibilityLabel="Open clock">
          <Text style={styles.timePillText}>{p.clock.time}</Text>
        </Pressable>
      </View>
    </>
  );
}

function Quote({ p, c }: Ctx) {
  const q = quoteFor(p.extra.now);
  return (
    <>
      <Text style={[p.font.text, { color: c, fontSize: 24, lineHeight: 32 }]}>“{q.text.replace('\n', ' ')}”</Text>
      <View style={[styles.rule, { backgroundColor: p.look.accent }]} />
      <Text style={[styles.sub, { color: c, letterSpacing: 2 }]}>{q.sign.toUpperCase()}</Text>
    </>
  );
}

const RENDER: Record<string, (x: Ctx) => React.ReactElement> = {
  music: Music,
  greeting: Greeting,
  weather: WeatherW,
  battery: BatteryW,
  clock: ClockW,
  season: Season,
  quick: Quick,
  quote: Quote,
};

const shortDate = (d: Date) => `${DAYS[d.getDay()].slice(0, 3)}, ${d.getDate()} ${MONTHS[d.getMonth()].slice(0, 3)}`;

/** A swipeable stack of widgets with page dots. Cards get a frosted veil (bottom stack). */
function Stack({ ids, ctx, width, card, light }: { ids: string[]; ctx: Ctx; width: number; card?: boolean; light: boolean }) {
  const [page, setPage] = useState(0);
  const list = ids.filter((id) => RENDER[id]);
  if (!list.length) return null;
  const onEnd = (x: number) => setPage(Math.round(x / width));
  return (
    <View>
      <ScrollView
        horizontal
        pagingEnabled
        showsHorizontalScrollIndicator={false}
        onMomentumScrollEnd={(e) => onEnd(e.nativeEvent.contentOffset.x)}
        onScroll={(e) => onEnd(e.nativeEvent.contentOffset.x)}
        scrollEventThrottle={64}
        style={card ? { borderRadius: 26 } : undefined}
      >
        {list.map((id) => {
          const W = RENDER[id];
          return (
            <View key={id} style={{ width }}>
              {card ? (
                <Card light={light}>
                  <W {...ctx} />
                </Card>
              ) : (
                <View style={styles.page}>
                  <W {...ctx} />
                </View>
              )}
            </View>
          );
        })}
      </ScrollView>
      {list.length > 1 ? (
        <View style={styles.dots}>
          {list.map((id, i) => (
            <View key={id} style={[styles.dot, { backgroundColor: ctx.c, opacity: i === page ? 0.95 : 0.3, width: i === page ? 14 : 5 }]} />
          ))}
        </View>
      ) : null}
    </View>
  );
}

export function WidgetsFace(p: HomeFaceProps & { extra: WidgetsExtra }) {
  const { W, insets, look, font, extra } = p;
  const fg = look.fg;
  const fgB = look.fgBottom;
  const lightTop = isDarkInk(fg);
  const lightBottom = isDarkInk(fgB);
  const onPill = lightBottom ? '#f4efe8' : '#141416';
  const topCtx: Ctx = { p, c: fg, onC: lightTop ? '#f4efe8' : '#141416' };
  const bottomCtx: Ctx = { p, c: fgB, onC: onPill };
  const dockCount = p.favorites.length;

  return (
    <>
      <View style={[styles.abs, { top: insets.top + 14, left: 0, width: W }]}>
        <Stack ids={extra.top} ctx={topCtx} width={W} light={lightTop} />
      </View>

      <View style={[styles.abs, { left: 18, right: 18, bottom: insets.bottom + 18 }]}>
        <Stack ids={extra.bottom} ctx={bottomCtx} width={W - 36} card light={lightBottom} />

        {dockCount ? (
          <ScrollView
            horizontal
            showsHorizontalScrollIndicator={false}
            style={{ marginTop: 16 }}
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
  page: { paddingHorizontal: 24, paddingVertical: 6 },
  rule: { width: 30, height: 2, borderRadius: 1, marginVertical: 12 },
  bigBat: { width: '100%', height: 20, borderRadius: 8, borderWidth: 1.4, padding: 2.5, marginTop: 10 },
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
