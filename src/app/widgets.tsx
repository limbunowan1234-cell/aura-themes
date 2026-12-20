import AsyncStorage from '@react-native-async-storage/async-storage';
import { Image } from 'expo-image';
import React, { useEffect, useState } from 'react';
import { Platform, ScrollView, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Header } from '../components/Header';
import { useToast } from '../components/Toast';
import { Button, Chip } from '../components/ui';
import { colors, radius, space, type } from '../theme/tokens';
import { WIDGET_TONE_KEY, type WidgetTone } from '../widgets/design';
import { pinWidget, setWidgetTone } from '../widgets/update';
import { router } from 'expo-router';
import { isDefaultHome } from '../../modules/aura-launcher';

const WIDGETS: { name: string; title: string; body: string; size: string; preview: number; aspect: number }[] = [
  { name: 'AuraGreeting', title: 'Greeting', body: 'Good morning to good night in heavy type, with the date beside it.', size: '4 × 2', preview: require('../../assets/widgets/AuraGreeting.png'), aspect: 500 / 200 },
  { name: 'AuraQuote', title: 'Quote', body: 'A new line every day, set like a magazine page, with a vertical wordmark.', size: '4 × 2', preview: require('../../assets/widgets/AuraQuote.png'), aspect: 500 / 240 },
  { name: 'AuraDial', title: 'Day dial', body: 'A fine ring of 24 dots with a champagne arc for how much of the day has passed.', size: '2 × 2', preview: require('../../assets/widgets/AuraDial.png'), aspect: 240 / 260 },
  { name: 'AuraSearch', title: 'Search', body: 'A cream pill that opens a web search in your browser.', size: '4 × 1', preview: require('../../assets/widgets/AuraSearch.png'), aspect: 500 / 100 },
];

const IS_ANDROID = Platform.OS === 'android';

export default function Widgets() {
  const insets = useSafeAreaInsets();
  const toast = useToast();
  const [tone, setTone] = useState<WidgetTone>('cream');

  useEffect(() => {
    AsyncStorage.getItem(WIDGET_TONE_KEY).then((v) => v === 'ink' && setTone('ink')).catch(() => {});
  }, []);

  const chooseTone = async (t: WidgetTone) => {
    setTone(t);
    await setWidgetTone(t);
    toast(t === 'cream' ? 'Widgets now use cream ink — for dark wallpapers' : 'Widgets now use black ink — for light wallpapers', 'success');
  };

  const auraIsHome = IS_ANDROID && isDefaultHome();

  const add = async (name: string, title: string) => {
    if (auraIsHome) {
      toast('Aura Home has these built in: hold empty space → Design → Widgets', 'info');
      return router.push('/launcher');
    }
    const shown = await pinWidget(name);
    if (!shown) toast(`Long-press your Home screen → Widgets → Aura → ${title}`, 'info');
  };

  return (
    <View style={{ flex: 1, backgroundColor: colors.bg }}>
      <ScrollView contentContainerStyle={{ paddingBottom: insets.bottom + 40 }}>
        <Header title="Widgets" subtitle="Editorial ink widgets for your Android Home screen" />
        <View style={{ paddingHorizontal: space.lg, gap: space.lg }}>
          {auraIsHome && (
            <View style={[styles.card, { borderColor: colors.accent }]}>
              <Text style={type.title}>Aura is your Home app</Text>
              <Text style={[type.bodyMuted, { marginTop: 4 }]}>
                Aura Home draws its widgets itself — music, greeting, weather, battery, season and search. In Aura Home, hold any
                empty space → Design → Widgets. These classic widgets below are for other launchers.
              </Text>
              <Button label="Open Aura Home" icon="home-outline" onPress={() => router.push('/launcher')} style={{ marginTop: space.md }} />
            </View>
          )}
          {!IS_ANDROID && (
            <Text style={type.bodyMuted}>These widgets are for Android. On iPhone they arrive with a later update.</Text>
          )}
          <View>
            <Text style={[type.label, { marginBottom: space.xs }]}>Ink colour</Text>
            <View style={{ flexDirection: 'row', gap: space.xs }}>
              <Chip label="Cream · dark wallpapers" selected={tone === 'cream'} onPress={() => chooseTone('cream')} />
              <Chip label="Black · light wallpapers" selected={tone === 'ink'} onPress={() => chooseTone('ink')} />
            </View>
          </View>
          {WIDGETS.map((w) => (
            <View key={w.name} style={styles.card}>
              <View style={styles.stage}>
                <Image
                  source={w.preview}
                  style={{ width: w.aspect > 1.5 ? '100%' : '55%', aspectRatio: w.aspect }}
                  contentFit="contain"
                  accessibilityLabel={`${w.title} widget preview`}
                />
              </View>
              <View style={{ flexDirection: 'row', alignItems: 'baseline', justifyContent: 'space-between', marginTop: space.md }}>
                <Text style={type.title}>{w.title}</Text>
                <Text style={styles.size}>{w.size}</Text>
              </View>
              <Text style={[type.bodyMuted, { marginTop: 4 }]}>{w.body}</Text>
              {IS_ANDROID && (
                <Button label="Add to Home screen" icon="add-circle-outline" variant="secondary" onPress={() => add(w.name, w.title)} style={{ marginTop: space.md }} />
              )}
            </View>
          ))}
          <Text style={[type.caption, { textAlign: 'center' }]}>
            Android refreshes widgets about every 30 minutes, so the dial shows the time of day rather than ticking.
          </Text>
        </View>
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  card: { backgroundColor: colors.surface, borderRadius: radius.xl, padding: space.md, borderWidth: 1, borderColor: colors.border },
  stage: { backgroundColor: '#1b1a1c', borderRadius: radius.lg, padding: space.md, alignItems: 'center', justifyContent: 'center' },
  size: { color: '#cbb68a', fontSize: 12, fontWeight: '700', letterSpacing: 1 },
});
