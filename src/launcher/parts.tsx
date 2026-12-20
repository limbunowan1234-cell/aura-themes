// Aura Home building blocks: app tile, matte sheet, gesture guide.
import { Ionicons } from '@expo/vector-icons';
import { Image } from 'expo-image';
import React, { useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import type { ThemeCollection } from '../data/types';
import { iconFor, launcherLook, type LaunchableApp } from './model';

export const SERIF = 'serif';

type Look = ReturnType<typeof launcherLook>;

/** Themed icon when Aura has one for the app, else a matte monogram tile in the same language. */
export function AppTile({ app, theme, size }: { app: LaunchableApp; theme: ThemeCollection; size: number }) {
  const src = iconFor(theme, app.packageName);
  const r = size * 0.32;
  if (src) return <Image source={src} style={{ width: size, height: size, borderRadius: r }} contentFit="cover" />;
  const look = launcherLook(theme);
  return (
    <View style={[styles.mono, { width: size, height: size, borderRadius: r, backgroundColor: look.tile }]}>
      <Text style={{ color: look.panelText, fontFamily: SERIF, fontSize: size * 0.44 }}>{app.label.trim().charAt(0).toUpperCase()}</Text>
      <View style={[styles.bar, { backgroundColor: look.accent, bottom: size * 0.12, width: size * 0.12 }]} />
    </View>
  );
}

export function Hairline({ color }: { color: string }) {
  return <View style={{ height: StyleSheet.hairlineWidth, backgroundColor: color, opacity: 0.35 }} />;
}

/** One row of a matte sheet: small caps label, optional detail on the right. */
export function SheetRow({ look, label, detail, onPress, danger }: { look: Look; label: string; detail?: string; onPress?: () => void; danger?: boolean }) {
  return (
    <Pressable onPress={onPress} style={({ pressed }) => [styles.row, pressed && { opacity: 0.55 }]} accessibilityRole="button">
      <Text style={[styles.rowLabel, { color: danger ? look.accent : look.panelText }]}>{label}</Text>
      {detail ? <Text style={[styles.rowDetail, { color: look.panelText }]}>{detail}</Text> : null}
    </Pressable>
  );
}

type IconName = React.ComponentProps<typeof Ionicons>['name'];

const STEPS: { icon: IconName; title: string; body: string }[] = [
  { icon: 'eye-off-outline', title: 'Only what you choose', body: 'Aura Home shows widgets and the apps you add — nothing else. Only you know where the rest are.' },
  { icon: 'arrow-up', title: 'Swipe up', body: 'All your apps. Tap the search icon to type — Enter opens the first match.' },
  { icon: 'arrow-back', title: 'Swipe in from the right edge', body: 'The rail: your pinned apps, without names.' },
  { icon: 'arrow-down', title: 'Swipe down', body: 'Opens your notifications.' },
  { icon: 'time-outline', title: 'Tap the time or the date', body: 'Time opens the clock. Date opens the calendar.' },
  { icon: 'finger-print-outline', title: 'Hold any empty space', body: 'Aura Home settings: design, font, widgets, apps on home, hidden apps and your secret word.' },
  { icon: 'key-outline', title: 'Your secret word', body: 'Hidden apps never show in the list. Type the secret word in search to reveal them.' },
];

/** First-run gesture guide, one card at a time. */
export function GestureGuide({ look, onDone }: { look: Look; onDone(): void }) {
  const [i, setI] = useState(0);
  const step = STEPS[i];
  const last = i === STEPS.length - 1;
  return (
    <View style={styles.guide} accessibilityViewIsModal>
      <View style={[styles.guideCard, { backgroundColor: look.panel }]}>
        <Text style={[styles.kicker, { color: look.accent }]}>AURA HOME · {i + 1} / {STEPS.length}</Text>
        <View style={[styles.guideIcon, { borderColor: look.accent }]}>
          <Ionicons name={step.icon} size={30} color={look.panelText} />
        </View>
        <Text style={[styles.guideTitle, { color: look.panelText }]}>{step.title}</Text>
        <Text style={[styles.guideBody, { color: look.panelText }]}>{step.body}</Text>
        <View style={styles.dots}>
          {STEPS.map((_, k) => (
            <View key={k} style={[styles.dot, { backgroundColor: k === i ? look.accent : look.panelText, opacity: k === i ? 1 : 0.25 }]} />
          ))}
        </View>
        <View style={styles.guideActions}>
          <Pressable onPress={onDone} hitSlop={12}>
            <Text style={[styles.skip, { color: look.panelText }]}>Skip</Text>
          </Pressable>
          <Pressable onPress={() => (last ? onDone() : setI(i + 1))} style={[styles.next, { backgroundColor: look.accent }]} accessibilityRole="button">
            <Text style={styles.nextText}>{last ? 'Begin' : 'Next'}</Text>
          </Pressable>
        </View>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  mono: { alignItems: 'center', justifyContent: 'center', overflow: 'hidden' },
  bar: { position: 'absolute', height: 2, borderRadius: 1 },
  row: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingVertical: 16 },
  rowLabel: { fontSize: 13, letterSpacing: 2.4, fontWeight: '600', textTransform: 'uppercase' },
  rowDetail: { fontSize: 13, opacity: 0.55, fontFamily: SERIF, fontStyle: 'italic' },
  guide: { ...StyleSheet.absoluteFill, backgroundColor: 'rgba(8,4,5,0.72)', justifyContent: 'flex-end', padding: 18 },
  guideCard: { borderRadius: 30, padding: 28, paddingBottom: 22 },
  kicker: { fontSize: 11, letterSpacing: 3.2, fontWeight: '700' },
  guideIcon: { width: 64, height: 64, borderRadius: 32, borderWidth: 1, alignItems: 'center', justifyContent: 'center', marginTop: 26, marginBottom: 22 },
  guideTitle: { fontFamily: SERIF, fontSize: 30, lineHeight: 36 },
  guideBody: { fontSize: 15, lineHeight: 23, opacity: 0.7, marginTop: 10, minHeight: 70 },
  dots: { flexDirection: 'row', gap: 6, marginTop: 18 },
  dot: { width: 14, height: 2, borderRadius: 1 },
  guideActions: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', marginTop: 24 },
  skip: { fontSize: 13, letterSpacing: 2.4, opacity: 0.6, fontWeight: '600', textTransform: 'uppercase' },
  next: { paddingHorizontal: 30, paddingVertical: 14, borderRadius: 999 },
  nextText: { color: '#f6efe9', fontSize: 13, letterSpacing: 2.4, fontWeight: '700', textTransform: 'uppercase' },
});
