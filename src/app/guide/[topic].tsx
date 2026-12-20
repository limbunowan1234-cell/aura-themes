import { Ionicons } from '@expo/vector-icons';
import { router, useLocalSearchParams } from 'expo-router';
import React, { useEffect, useState } from 'react';
import { ScrollView, StyleSheet, Text, useWindowDimensions, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Header } from '../../components/Header';
import { Button, Card, Chip, EmptyState } from '../../components/ui';
import { getTheme, THEMES } from '../../data/catalog';
import type { ThemeCollection } from '../../data/types';
import { colors, radius, space, type } from '../../theme/tokens';

type Step = { title: string; body: string };

const GUIDES: Record<string, { title: string; subtitle: string; intro?: string; steps: Step[]; notes?: string[] }> = {
  wallpaper: {
    title: 'Set a wallpaper',
    subtitle: 'One tap, or the manual way',
    steps: [
      { title: 'Tap Apply', body: 'Open any wallpaper in Aura, tap Apply and choose Home screen, Lock screen or both. Done.' },
      { title: 'Or save it', body: 'Tap “Save to Gallery” to keep a copy.' },
      { title: 'Set it from your phone', body: 'Long-press an empty spot on your Home screen → Wallpaper (and style) → choose from Gallery.' },
      { title: 'Pick and crop', body: 'Choose the Aura wallpaper, adjust the crop, then set it for Home, Lock or both.' },
    ],
    notes: ['Aura wallpapers are 1179 × 2556 px, a tall 19.5:9 shape that fills modern phones without stretching.'],
  },
  icons: {
    title: 'Custom app icons',
    subtitle: 'Three ways on Android',
    intro: 'Android lets launchers change app icons. Aura gives you every theme’s icons as a ready icon pack.',
    steps: [
      { title: 'Aura Home (easiest)', body: 'Set Aura as your Home app. Your apps use the current theme’s icons automatically — nothing to save.' },
      { title: 'Icon pack in another launcher', body: 'In Nova, Lawnchair, Smart Launcher and most others: Settings → Look & feel → Icon pack → “Aura Ink”.' },
      { title: 'One app at a time', body: 'Save a set from a theme’s install kit. Then long-press an app → Edit → tap the icon → pick the Aura icon from your Gallery.' },
    ],
    notes: [
      'Samsung’s own launcher needs Theme Park (Good Lock) for custom icons; Aura Home or the icon pack is quicker.',
      'Icons cover 124 apps and system tools. Apps without one get a matching monogram tile in Aura Home.',
    ],
  },
  lockscreen: {
    title: 'Lock-screen tips',
    subtitle: 'Get a clean clock and a nice crop',
    steps: [
      { title: 'Choose a “Lock-screen ready” design', body: 'These have a calm area at the top so the clock stays readable. Filter for them in Wallpapers.' },
      { title: 'Preview with the clock', body: 'In any wallpaper, switch the preview to “Lock screen” to see where the time will sit.' },
      { title: 'Apply to the Lock screen', body: 'Tap Apply → Lock screen. In Aura Home: hold empty space → Match lock screen.' },
      { title: 'Style the clock', body: 'Long-press the Lock screen (or Settings → Lock screen) to pick a clock style and colour that matches your theme.' },
    ],
    notes: ['The clock and notifications on the Lock screen belong to Android. Aura sets the wallpaper; your phone’s settings style the rest.'],
  },
};

function useClock() {
  const [now, setNow] = useState(() => new Date());
  useEffect(() => {
    const t = setInterval(() => setNow(new Date()), 30_000);
    return () => clearInterval(t);
  }, []);
  return now;
}

const QUOTES = ['Slow down. You’re doing fine.', 'Make it simple, make it yours.', 'Little by little, a little becomes a lot.'];

function WidgetLooks({ theme }: { theme: ThemeCollection }) {
  const { width } = useWindowDimensions();
  const now = useClock();
  const small = (Math.min(width, 600) - space.lg * 2 - space.md) / 2;
  const [bg, mid, accent, light] = theme.palette;
  const time = now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  const days = Array.from({ length: 7 }, (_, i) => {
    const d = new Date(now);
    d.setDate(now.getDate() - now.getDay() + i);
    return d;
  });
  return (
    <View style={{ gap: space.md }}>
      <View style={{ flexDirection: 'row', gap: space.md }}>
        <View style={[styles.w, { width: small, height: small, backgroundColor: bg }]} accessible accessibilityLabel="Digital clock widget design">
          <Text style={{ color: accent, fontSize: 11, fontWeight: '800', letterSpacing: 1 }}>{now.toLocaleDateString([], { weekday: 'short' }).toUpperCase()}</Text>
          <Text style={{ color: light, fontSize: small * 0.26, fontWeight: '200', letterSpacing: -1 }}>{time}</Text>
        </View>
        <View style={[styles.w, { width: small, height: small, backgroundColor: mid, alignItems: 'center' }]} accessible accessibilityLabel="Minimal date widget design">
          <Text style={{ color: light, fontSize: 13, fontWeight: '600', opacity: 0.8 }}>{now.toLocaleDateString([], { month: 'long' })}</Text>
          <Text style={{ color: light, fontSize: small * 0.38, fontWeight: '700' }}>{now.getDate()}</Text>
        </View>
      </View>
      <View style={[styles.w, { height: small, backgroundColor: bg, flexDirection: 'row', alignItems: 'center', gap: space.md }]} accessible accessibilityLabel="Week calendar widget design">
        {days.map((d) => {
          const today = d.toDateString() === now.toDateString();
          return (
            <View key={d.toISOString()} style={{ flex: 1, alignItems: 'center' }}>
              <Text style={{ color: light, opacity: 0.6, fontSize: 11 }}>{d.toLocaleDateString([], { weekday: 'narrow' })}</Text>
              <View style={[styles.day, today && { backgroundColor: accent }]}>
                <Text style={{ color: today ? bg : light, fontWeight: '700' }}>{d.getDate()}</Text>
              </View>
            </View>
          );
        })}
      </View>
      <View style={[styles.w, { height: small * 0.8, backgroundColor: mid }]} accessible accessibilityLabel="Quote widget design">
        <Ionicons name="sparkles" size={16} color={accent} />
        <Text style={{ color: light, fontSize: 17, fontWeight: '600', marginTop: 8 }}>{QUOTES[now.getDate() % QUOTES.length]}</Text>
      </View>
    </View>
  );
}

export default function Guide() {
  const { topic, theme: themeId } = useLocalSearchParams<{ topic: string; theme?: string }>();
  const insets = useSafeAreaInsets();
  const [themeSel, setThemeSel] = useState(themeId ?? THEMES[0].id);

  if (topic === 'widgets') {
    const t = getTheme(themeSel) ?? THEMES[0];
    return (
      <ScrollView style={{ flex: 1, backgroundColor: colors.bg }} contentContainerStyle={{ paddingBottom: insets.bottom + 40 }}>
        <Header title="Widget looks" subtitle="Design previews in each theme’s palette" />
        <View style={{ paddingHorizontal: space.lg }}>
          <Card style={{ flexDirection: 'row', gap: space.sm, marginBottom: space.lg }}>
            <Ionicons name="construct-outline" size={20} color={colors.warning} />
            <Text style={[type.bodyMuted, { flex: 1 }]}>
              These are design previews. For live widgets, use Aura Home (hold empty space → Design → Widgets) or add Aura’s widgets from Profile → Home-screen widgets in another launcher.
            </Text>
          </Card>
        </View>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8, paddingHorizontal: space.lg, paddingBottom: space.lg }}>
          {THEMES.map((th) => (
            <Chip key={th.id} label={th.name} selected={th.id === t.id} onPress={() => setThemeSel(th.id)} />
          ))}
        </ScrollView>
        <View style={{ paddingHorizontal: space.lg }}>
          <WidgetLooks theme={t} />
        </View>
      </ScrollView>
    );
  }

  const g = GUIDES[topic ?? ''];
  if (!g) {
    return (
      <View style={{ flex: 1, backgroundColor: colors.bg, justifyContent: 'center' }}>
        <EmptyState icon="book-outline" title="Guide not found" body="Try another guide from your Profile." action={{ label: 'Go back', onPress: () => router.back() }} />
      </View>
    );
  }
  return (
    <ScrollView style={{ flex: 1, backgroundColor: colors.bg }} contentContainerStyle={{ paddingBottom: insets.bottom + 40 }}>
      <Header title={g.title} subtitle={g.subtitle} />
      <View style={{ paddingHorizontal: space.lg }}>
        {g.intro && (
          <Card style={{ flexDirection: 'row', gap: space.sm }}>
            <Ionicons name="information-circle" size={22} color={colors.accentText} />
            <Text style={[type.bodyMuted, { flex: 1 }]}>{g.intro}</Text>
          </Card>
        )}
        {g.steps.map((s, i) => (
          <View key={s.title} style={styles.step}>
            <View style={styles.n}>
              <Text style={styles.nText}>{i + 1}</Text>
            </View>
            <View style={{ flex: 1 }}>
              <Text style={type.label}>{s.title}</Text>
              <Text style={[type.bodyMuted, { marginTop: 2 }]}>{s.body}</Text>
            </View>
          </View>
        ))}
        {g.notes?.map((n) => (
          <View key={n} style={styles.note}>
            <Ionicons name="bulb-outline" size={16} color={colors.warning} />
            <Text style={[type.caption, { flex: 1, fontSize: 13, lineHeight: 18 }]}>{n}</Text>
          </View>
        ))}
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  step: { flexDirection: 'row', gap: space.sm, marginTop: space.lg },
  n: { width: 26, height: 26, borderRadius: 13, backgroundColor: colors.accentSoft, alignItems: 'center', justifyContent: 'center' },
  nText: { color: colors.accentText, fontWeight: '800', fontSize: 13 },
  note: { flexDirection: 'row', gap: 8, marginTop: space.lg, padding: space.md, borderRadius: radius.md, backgroundColor: colors.surface },
  w: { borderRadius: 24, padding: 16, justifyContent: 'center', borderWidth: 1, borderColor: 'rgba(255,255,255,0.08)' },
  day: { width: 30, height: 30, borderRadius: 15, alignItems: 'center', justifyContent: 'center', marginTop: 6 },
});
