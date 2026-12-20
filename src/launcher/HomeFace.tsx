// The visible part of Aura Home: five layouts sharing one set of pieces (weekday, clock, favourites).
import React from 'react';
import { Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import type { ThemeCollection } from '../data/types';
import { appKey, launcherLook, type LaunchableApp } from './model';
import { AppTile } from './parts';
import { WidgetsFace, type WidgetsExtra } from './WidgetsFace';
import { DISPLAY_WIDTH, type DesignId, type FontId, type FontPack } from './style';

type Look = ReturnType<typeof launcherLook>;

export interface HomeFaceProps {
  design: DesignId;
  fontId: FontId;
  font: FontPack;
  look: Look;
  theme: ThemeCollection;
  clock: { weekday: string; time: string; date: string; year: string };
  week: number;
  battery: { level: number; charging: boolean };
  W: number;
  H: number;
  insets: { top: number; bottom: number; left: number; right: number };
  favorites: LaunchableApp[];
  favLabels: boolean;
  onLaunch(a: LaunchableApp): void;
  onAppLongPress(a: LaunchableApp): void;
  onHold(): void;
  onClock(): void;
  onCalendar(): void;
  extra?: WidgetsExtra;
}

/** Favourites as icon rows (4 a row) or as words. */
function Favourites({
  p,
  mode,
  size = 50,
  align = 'center',
  wordSize = 30,
  maxRows = 2,
}: {
  p: HomeFaceProps;
  mode: 'icons' | 'words';
  size?: number;
  align?: 'left' | 'center' | 'right';
  wordSize?: number;
  maxRows?: number;
}) {
  if (!p.favorites.length) return null;
  if (mode === 'words') {
    return (
      <ScrollView
        style={{ maxHeight: (wordSize * 1.45) * 9, flexGrow: 0 }}
        contentContainerStyle={{ gap: wordSize * 0.28, alignItems: align === 'right' ? 'flex-end' : 'flex-start' }}
        showsVerticalScrollIndicator={false}
        nestedScrollEnabled
      >
        {p.favorites.map((a) => (
          <Pressable key={appKey(a)} onPress={() => p.onLaunch(a)} onLongPress={() => p.onAppLongPress(a)} hitSlop={6}>
            {({ pressed }) => (
              <Text numberOfLines={1} style={[p.font.text, { fontSize: wordSize, color: p.look.fg, opacity: pressed ? 0.45 : 1 }]}>
                {a.label}
              </Text>
            )}
          </Pressable>
        ))}
      </ScrollView>
    );
  }
  const gap = size * 0.3;
  const cell = size + gap;
  const rows: LaunchableApp[][] = [];
  for (let i = 0; i < p.favorites.length; i += 4) rows.push(p.favorites.slice(i, i + 4));
  const justify = align === 'left' ? 'flex-start' : align === 'right' ? 'flex-end' : 'center';
  const rowH = size + (p.favLabels ? 22 : 0) + (p.favLabels ? gap * 0.6 : gap);
  return (
    <ScrollView
      style={{ maxHeight: rowH * maxRows - gap * 0.5, flexGrow: 0 }}
      contentContainerStyle={{ gap: p.favLabels ? gap * 0.6 : gap }}
      showsVerticalScrollIndicator={false}
      nestedScrollEnabled
    >
      {rows.map((row, r) => (
        <View key={r} style={{ flexDirection: 'row', justifyContent: justify }}>
          {row.map((a) => (
            <Pressable
              key={appKey(a)}
              onPress={() => p.onLaunch(a)}
              onLongPress={() => p.onAppLongPress(a)}
              accessibilityLabel={a.label}
              style={{ width: cell, alignItems: 'center' }}
            >
              {({ pressed }) => (
                <>
                  <View style={{ transform: [{ scale: pressed ? 0.92 : 1 }], opacity: pressed ? 0.7 : 1 }}>
                    <AppTile app={a} theme={p.theme} size={size} />
                  </View>
                  {p.favLabels ? (
                    <Text numberOfLines={1} style={[p.font.text, styles.favLabel, { color: p.look.fgBottom, width: cell }]}>
                      {a.label}
                    </Text>
                  ) : null}
                </>
              )}
            </Pressable>
          ))}
        </View>
      ))}
    </ScrollView>
  );
}

function Weekday({ p, style, size, color }: { p: HomeFaceProps; style?: object; size: number; color?: string }) {
  return (
    <Pressable onLongPress={p.onHold} delayLongPress={550} accessibilityLabel={`${p.clock.weekday}. Hold for Aura Home settings`} style={style}>
      <Text numberOfLines={1} style={[p.font.display, styles.tight, { fontSize: size, lineHeight: size * 1.08, color: color ?? p.look.accent }]}>
        {p.clock.weekday}
      </Text>
    </Pressable>
  );
}

function Battery({ p, align = 'right', bottom }: { p: HomeFaceProps; align?: 'left' | 'right' | 'center'; bottom?: boolean }) {
  if (p.battery.level < 0) return null;
  return (
    <Text style={[styles.small, { color: bottom ? p.look.fgBottomSoft : p.look.fgSoft, textAlign: align }]}>
      BATTERY {p.battery.level}%{p.battery.charging ? <Text style={{ color: p.look.accent }}>  ·  CHARGING</Text> : null}
    </Text>
  );
}

function Editorial(p: HomeFaceProps) {
  const { W, H, insets, clock, look } = p;
  const top = insets.top + 26;
  const bottom = insets.bottom + 26;
  const span = H - top - bottom;
  const fs = Math.min(W * 0.27, span / (clock.weekday.length * DISPLAY_WIDTH[p.fontId]));
  const box = fs * 1.08;
  return (
    <>
      <Pressable
        onLongPress={p.onHold}
        delayLongPress={550}
        accessibilityLabel={`${clock.weekday}. Hold for Aura Home settings`}
        style={{
          position: 'absolute',
          width: span,
          height: box,
          left: insets.left + 4 + box / 2 - span / 2,
          top: top + span / 2 - box / 2,
          transform: [{ rotate: '-90deg' }],
          justifyContent: 'center',
        }}
      >
        <Text numberOfLines={1} style={[p.font.display, styles.tight, { fontSize: fs, lineHeight: box, color: look.accent, letterSpacing: -fs * 0.02 }]}>
          {clock.weekday}
        </Text>
      </Pressable>
      <View style={[styles.abs, { top, right: insets.right + 26, alignItems: 'flex-end' }]}>
        <Pressable onPress={p.onClock} hitSlop={8}>
          <Text style={[p.font.time, styles.tight, { fontSize: 66, color: look.fg, letterSpacing: -1.5 }]}>{clock.time}</Text>
        </Pressable>
        <Pressable onPress={p.onCalendar} hitSlop={8}>
          <Text style={[styles.date, { color: look.fg }]}>{clock.date}</Text>
        </Pressable>
        <View style={[styles.rule, { backgroundColor: look.accent }]} />
        <Battery p={p} />
      </View>
      <View style={[styles.abs, { right: insets.right + 14, bottom: bottom + 30, left: box + 30 }]}>
        <Favourites p={p} mode="icons" size={44} align="right" maxRows={3} />
      </View>
      <Text style={[styles.small, styles.abs, { color: look.fgBottomSoft, bottom, right: insets.right + 26 }]}>
        WEEK {p.week} · {clock.year}
      </Text>
    </>
  );
}

function Centered(p: HomeFaceProps) {
  const { W, H, insets, clock, look } = p;
  return (
    <>
      <View style={[styles.abs, { top: insets.top + H * 0.1, left: 0, right: 0, alignItems: 'center' }]}>
        <Weekday p={p} size={13} style={{ marginBottom: 6 }} />
        <Pressable onPress={p.onClock}>
          <Text style={[p.font.time, styles.tight, { fontSize: W * 0.27, color: look.fg, letterSpacing: -2 }]}>{clock.time}</Text>
        </Pressable>
        <Pressable onPress={p.onCalendar} hitSlop={8}>
          <Text style={[styles.date, { color: look.fg, marginTop: 4 }]}>{clock.date}</Text>
        </Pressable>
        <View style={[styles.rule, { backgroundColor: look.accent }]} />
        <Battery p={p} align="center" />
      </View>
      <View style={[styles.abs, { left: 16, right: 16, bottom: insets.bottom + 34 }]}>
        <Favourites p={p} mode="icons" size={56} />
      </View>
    </>
  );
}

function Minimal(p: HomeFaceProps) {
  const { H, insets, clock, look } = p;
  return (
    <>
      <View style={[styles.abs, { top: insets.top + 40, left: insets.left + 30 }]}>
        <Weekday p={p} size={13} />
        <Pressable onPress={p.onClock}>
          <Text style={[p.font.time, styles.tight, { fontSize: 52, color: look.fg, marginTop: 4 }]}>{clock.time}</Text>
        </Pressable>
        <Pressable onPress={p.onCalendar} hitSlop={8}>
          <Text style={[styles.date, { color: look.fgSoft }]}>{clock.date}</Text>
        </Pressable>
      </View>
      <View style={[styles.abs, { top: H * 0.36, left: insets.left + 30, right: 40 }]}>
        <Favourites p={p} mode="words" wordSize={30} align="left" />
      </View>
      <View style={[styles.abs, { bottom: insets.bottom + 26, left: insets.left + 30 }]}>
        <Battery p={p} align="left" bottom />
      </View>
    </>
  );
}

function Poster(p: HomeFaceProps) {
  const { W, insets, clock, look } = p;
  const [hh, mm] = clock.time.split(':');
  const size = W * (p.fontId === 'poster' || p.fontId === 'heavy' ? 0.62 : 0.46);
  return (
    <>
      <Pressable onPress={p.onClock} style={[styles.abs, { top: insets.top + 18, left: insets.left + 22 }]}>
        <Text style={[p.font.display, styles.tight, { fontSize: size, lineHeight: size * 0.92, color: look.fg }]}>{hh}</Text>
        <Text style={[p.font.display, styles.tight, { fontSize: size, lineHeight: size * 0.92, color: look.accent }]}>{mm}</Text>
      </Pressable>
      <View style={[styles.abs, { top: insets.top + 18 + size * 1.9, left: insets.left + 26, right: 26 }]}>
        <Weekday p={p} size={26} color={look.fg} />
        <Pressable onPress={p.onCalendar} hitSlop={8}>
          <Text style={[styles.date, { color: look.fgSoft, marginTop: 2 }]}>{clock.date} · {clock.year}</Text>
        </Pressable>
      </View>
      <View style={[styles.abs, { left: 14, right: 14, bottom: insets.bottom + 34 }]}>
        <Favourites p={p} mode="icons" size={50} align="left" />
      </View>
    </>
  );
}

function Calendar(p: HomeFaceProps) {
  const { W, insets, clock, look } = p;
  const [day, ...month] = clock.date.split(' ');
  const size = W * 0.44;
  return (
    <>
      <View style={[styles.abs, { top: insets.top + 30, left: insets.left + 22, right: 24 }]}>
        <View style={{ flexDirection: 'row', alignItems: 'flex-start' }}>
          <Pressable onPress={p.onCalendar}>
            <Text style={[p.font.display, styles.tight, { fontSize: size, lineHeight: size, color: look.accent, letterSpacing: -size * 0.04 }]}>{day}</Text>
          </Pressable>
          <View style={{ marginLeft: 14, marginTop: size * 0.14, flexShrink: 1 }}>
            <Text numberOfLines={1} style={[p.font.display, { fontSize: 24, color: look.fg }]}>{month.join(' ')}</Text>
            <Weekday p={p} size={14} color={look.fgSoft} style={{ marginTop: 4 }} />
          </View>
        </View>
        <View style={[styles.rule, { backgroundColor: look.accent, marginTop: 18, marginBottom: 10 }]} />
        <Pressable onPress={p.onClock} hitSlop={8} style={{ alignSelf: 'flex-start' }}>
          <Text style={[p.font.time, styles.tight, { fontSize: 40, color: look.fg }]}>{clock.time}</Text>
        </Pressable>
        <View style={{ marginTop: 8 }}>
          <Battery p={p} align="left" />
        </View>
      </View>
      <View style={[styles.abs, { left: 16, right: 16, bottom: insets.bottom + 34 }]}>
        <Favourites p={p} mode="icons" size={54} />
      </View>
    </>
  );
}

export function HomeFace(p: HomeFaceProps) {
  switch (p.design) {
    case 'widgets':
      return p.extra ? <WidgetsFace {...p} extra={p.extra} /> : <Editorial {...p} />;
    case 'centered':
      return <Centered {...p} />;
    case 'minimal':
      return <Minimal {...p} />;
    case 'poster':
      return <Poster {...p} />;
    case 'calendar':
      return <Calendar {...p} />;
    default:
      return <Editorial {...p} />;
  }
}

const styles = StyleSheet.create({
  abs: { position: 'absolute' },
  tight: { includeFontPadding: false },
  date: { fontSize: 12, letterSpacing: 4, fontWeight: '700', marginTop: 2 },
  rule: { width: 30, height: 2, borderRadius: 1, marginVertical: 14 },
  small: { fontSize: 10, letterSpacing: 3.4, fontWeight: '600' },
  favLabel: { fontSize: 11, textAlign: 'center', marginTop: 6, opacity: 0.85 },
});
