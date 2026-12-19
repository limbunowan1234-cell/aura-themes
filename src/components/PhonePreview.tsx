import { Image } from 'expo-image';
import React, { useEffect, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { ICON_IMAGES, ICON_SLOTS, type IconVariant } from '../data/icons.generated';
import type { ThemeCollection, Wallpaper } from '../data/types';
import { WALLPAPER_RATIO } from '../theme/tokens';

function useNow() {
  const [now, setNow] = useState(() => new Date());
  useEffect(() => {
    const t = setInterval(() => setNow(new Date()), 30_000);
    return () => clearInterval(t);
  }, []);
  return now;
}

const DOCK = ['phone', 'messages', 'browser', 'camera'];

function greetingFor(h: number) {
  if (h < 5) return 'Night';
  if (h < 12) return 'Morning';
  if (h < 17) return 'Afternoon';
  if (h < 21) return 'Evening';
  return 'Night';
}

/**
 * Illustrative, Galaxy-style mock of a themed home screen: editorial greeting, app grid,
 * a clean dock and a search pill. Text colour follows the wallpaper's tone.
 */
export function HomePreview({
  theme,
  wallpaper,
  width,
  variant = 'signature',
}: {
  theme: ThemeCollection;
  wallpaper: Wallpaper;
  width: number;
  variant?: IconVariant;
}) {
  const now = useNow();
  const height = width * WALLPAPER_RATIO;
  const s = width / 300;
  const icons = ICON_IMAGES[theme.id]?.[variant] ?? {};
  const grid = ICON_SLOTS.map((x) => x.id).filter((id) => !DOCK.includes(id)).slice(0, 8);
  const iconSize = 46 * s;
  const light = wallpaper.tone === 'light';
  const fg = light ? '#0c0c0d' : '#f5f1ea';
  const muted = light ? 'rgba(12,12,13,0.62)' : 'rgba(245,241,234,0.7)';
  const day = now.toLocaleDateString([], { weekday: 'long' });
  const date = now.toLocaleDateString([], { day: 'numeric', month: 'long' });
  const round = { width: iconSize, height: iconSize, borderRadius: iconSize * 0.32 };
  // A soft halo in the opposite tone keeps text legible over busy artwork.
  const halo = { textShadowColor: light ? 'rgba(236,230,218,0.95)' : 'rgba(0,0,0,0.65)', textShadowRadius: 6 * s };
  return (
    <View
      style={[styles.phone, { width, height, borderRadius: 44 * s }]}
      accessible
      accessibilityLabel={`Illustrative home-screen preview of the ${theme.name} theme`}
    >
      <Image source={wallpaper.full} style={StyleSheet.absoluteFill} contentFit="cover" cachePolicy="memory-disk" />
      <View style={[styles.island, { width: 14 * s, height: 14 * s, top: 12 * s, borderRadius: 7 * s }]} />
      <View style={{ paddingHorizontal: 22 * s, paddingTop: 54 * s }}>
        <Text style={{ color: theme.accent, fontSize: 10 * s, fontWeight: '700', letterSpacing: 2 * s }}>{day.toUpperCase()} · {date.toUpperCase()}</Text>
        <Text style={{ color: fg, fontSize: 34 * s, fontWeight: '800', letterSpacing: -1 * s, lineHeight: 36 * s, marginTop: 4 * s, ...halo }}>
          {'Good\n' + greetingFor(now.getHours())}
        </Text>
        <View style={{ width: 26 * s, height: 2 * s, backgroundColor: fg, marginTop: 10 * s }} />
        <Text style={{ color: muted, fontSize: 10.5 * s, marginTop: 6 * s, fontStyle: 'italic', maxWidth: '62%', ...halo }} numberOfLines={2}>
          {theme.tagline}
        </Text>
        <View style={[styles.grid, { marginTop: 26 * s, rowGap: 16 * s }]}>
          {grid.map((id) => (
            <View key={id} style={{ width: '25%', alignItems: 'center' }}>
              <Image source={icons[id]} style={round} />
              <Text style={{ color: fg, fontSize: 9 * s, marginTop: 4 * s, fontWeight: '600', ...halo }} numberOfLines={1}>
                {ICON_SLOTS.find((x) => x.id === id)?.label}
              </Text>
            </View>
          ))}
        </View>
      </View>
      <View style={{ position: 'absolute', left: 16 * s, right: 16 * s, bottom: 18 * s }}>
        <View style={styles.dock}>
          {DOCK.map((id) => (
            <Image key={id} source={icons[id]} style={round} />
          ))}
        </View>
        <View style={[styles.search, { height: 38 * s, borderRadius: 19 * s, marginTop: 14 * s, paddingLeft: 16 * s, paddingRight: 4 * s }]}>
          <Text style={{ color: '#0c0c0d', fontSize: 11 * s, fontWeight: '500' }}>Search the web</Text>
          <View style={{ width: 30 * s, height: 30 * s, borderRadius: 15 * s, backgroundColor: '#0c0c0d', alignItems: 'center', justifyContent: 'center' }}>
            <Text style={{ color: '#ece6da', fontSize: 14 * s, fontWeight: '700', marginTop: -2 * s }}>→</Text>
          </View>
        </View>
      </View>
    </View>
  );
}

export function LockPreview({ wallpaper, width }: { wallpaper: Wallpaper; width: number }) {
  const now = useNow();
  const s = width / 300;
  const time = now.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' }).replace(/\s?[AP]M/i, '');
  const date = now.toLocaleDateString([], { weekday: 'long', day: 'numeric', month: 'long' });
  const fg = wallpaper.tone === 'light' ? '#0c0c0d' : '#f5f1ea';
  return (
    <View
      style={[styles.phone, { width, height: width * WALLPAPER_RATIO, borderRadius: 44 * s }]}
      accessible
      accessibilityLabel="Illustrative lock-screen preview"
    >
      <Image source={wallpaper.full} style={StyleSheet.absoluteFill} contentFit="cover" cachePolicy="memory-disk" />
      <View style={[styles.island, { width: 90 * s, height: 26 * s, top: 10 * s, borderRadius: 13 * s }]} />
      <View style={{ alignItems: 'center', marginTop: 70 * s }}>
        <Text style={{ color: fg, opacity: 0.9, fontSize: 14 * s, fontWeight: '600' }}>{date}</Text>
        <Text style={{ color: fg, fontSize: 84 * s, fontWeight: '700', letterSpacing: -2, lineHeight: 92 * s }}>{time}</Text>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  phone: { overflow: 'hidden', backgroundColor: '#000', borderWidth: 3, borderColor: '#2a2a30' },
  island: { position: 'absolute', alignSelf: 'center', backgroundColor: '#000', zIndex: 2 },
  widget: { justifyContent: 'center' },
  grid: { flexDirection: 'row', flexWrap: 'wrap' },
  dock: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-around' },
  search: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', backgroundColor: '#ece6da' },
});
