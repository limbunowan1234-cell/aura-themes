import { useLocalSearchParams } from 'expo-router';
import React from 'react';
import { ScrollView, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Header } from '../../components/Header';
import { BRAND } from '../../config/brand';
import { colors, space, type } from '../../theme/tokens';

const UPDATED = '20 October 2026';

const DOCS: Record<string, { title: string; sections: [string, string][] }> = {
  privacy: {
    title: 'Privacy policy',
    sections: [
      ['Summary', `${BRAND.appName} works without an account and does not collect personal data. There are no ads, analytics or tracking SDKs.`],
      ['What stays on your device', 'Your favourites, recently viewed items, save history, display name and settings are stored only on your phone. Deleting the app removes them. You can also erase them from Profile → Reset all data.'],
      ['Gallery', 'Aura asks permission to add images to your Gallery so it can save wallpapers and icons you choose. It never reads, uploads or analyses your photo library. A photo you pick for Aura Home is copied privately inside the app.'],
      ['Wallpaper', 'Apply sets the wallpaper directly through Android. Aura changes nothing else.'],
      ['Home app and apps list', 'As your Home app, Aura Home lists your installed apps on the phone to show and open them. The list never leaves your device.'],
      ['Notification access (optional)', 'If you allow it, Aura Home reads only what music is playing (title, artist, play state) for its music widget. It does not read or store your notifications.'],
      ['Weather', 'The weather widget sends only the city you choose to Open-Meteo to get a forecast. No location access is used.'],
      ['Contact', `Questions: ${BRAND.supportEmail}`],
    ],
  },
  terms: {
    title: 'Terms of use',
    sections: [
      ['Personal use', `Wallpapers and icons in ${BRAND.appName} are licensed to you for personal use on your own devices. Please don’t resell or redistribute them as your own.`],
      ['No guarantees', 'Customisation depends on Android and on your phone maker, which can change. Aura provides tools and guidance but can’t guarantee every phone behaves the same way.'],
      ['Trademarks', 'Icon packs use generic symbols (Phone, Mail, Camera…). They are not affiliated with, or endorsed by, any app maker.'],
      ['Contact', `${BRAND.studio} · ${BRAND.supportEmail}`],
    ],
  },
  licences: {
    title: 'Artwork & licences',
    sections: [
      ['Wallpapers', `All wallpapers are original procedural artwork created by ${BRAND.studio} for ${BRAND.appName}. No stock or third-party images are used.`],
      ['Icon glyphs', 'Icon packs are composed by Darjeeling Web Studio using glyphs from Ionicons (MIT licence, © Ionic).'],
      ['App logos', 'The Apps set uses logo shapes from Simple Icons (CC0). Each logo is a trademark of its owner, is used only to label that app on your own device, and does not imply endorsement.'],
      ['Open-source software', 'Built with Expo and React Native (MIT licence) and related open-source libraries, each under its own licence.'],
    ],
  },
};

export default function Legal() {
  const { doc } = useLocalSearchParams<{ doc: string }>();
  const insets = useSafeAreaInsets();
  const d = DOCS[doc ?? ''] ?? DOCS.privacy;
  return (
    <ScrollView style={{ flex: 1, backgroundColor: colors.bg }} contentContainerStyle={{ paddingBottom: insets.bottom + 40 }}>
      <Header title={d.title} subtitle={`Last updated ${UPDATED}`} />
      <View style={{ paddingHorizontal: space.lg, gap: space.lg }}>
        {d.sections.map(([h, b]) => (
          <View key={h}>
            <Text style={type.label}>{h}</Text>
            <Text style={[type.bodyMuted, { marginTop: 4 }]}>{b}</Text>
          </View>
        ))}
      </View>
    </ScrollView>
  );
}
