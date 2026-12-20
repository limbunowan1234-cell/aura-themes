// Aura Home type and layout choices. Fonts: Google Fonts via @expo-google-fonts (SIL Open Font License).
import type { TextStyle } from 'react-native';

export const FONT_FILES = {
  PlayfairDisplay_900Black: require('@expo-google-fonts/playfair-display/900Black/PlayfairDisplay_900Black.ttf'),
  PlayfairDisplay_400Regular: require('@expo-google-fonts/playfair-display/400Regular/PlayfairDisplay_400Regular.ttf'),
  PlayfairDisplay_400Regular_Italic: require('@expo-google-fonts/playfair-display/400Regular_Italic/PlayfairDisplay_400Regular_Italic.ttf'),
  BebasNeue_400Regular: require('@expo-google-fonts/bebas-neue/400Regular/BebasNeue_400Regular.ttf'),
  CormorantGaramond_300Light: require('@expo-google-fonts/cormorant-garamond/300Light/CormorantGaramond_300Light.ttf'),
  CormorantGaramond_500Medium: require('@expo-google-fonts/cormorant-garamond/500Medium/CormorantGaramond_500Medium.ttf'),
  CormorantGaramond_700Bold: require('@expo-google-fonts/cormorant-garamond/700Bold/CormorantGaramond_700Bold.ttf'),
  SpaceGrotesk_300Light: require('@expo-google-fonts/space-grotesk/300Light/SpaceGrotesk_300Light.ttf'),
  SpaceGrotesk_400Regular: require('@expo-google-fonts/space-grotesk/400Regular/SpaceGrotesk_400Regular.ttf'),
  SpaceGrotesk_500Medium: require('@expo-google-fonts/space-grotesk/500Medium/SpaceGrotesk_500Medium.ttf'),
  SpaceGrotesk_700Bold: require('@expo-google-fonts/space-grotesk/700Bold/SpaceGrotesk_700Bold.ttf'),
  MrsSaintDelafield_400Regular: require('@expo-google-fonts/mrs-saint-delafield/400Regular/MrsSaintDelafield_400Regular.ttf'),
  Anton_400Regular: require('@expo-google-fonts/anton/400Regular/Anton_400Regular.ttf'),
};

export type FontId = 'classic' | 'editorial' | 'poster' | 'luxe' | 'modern' | 'heavy';

export interface FontPack {
  id: FontId;
  label: string;
  /** Weekday, big numbers. */
  display: TextStyle;
  /** The clock. */
  time: TextStyle;
  /** App names, search, settings titles. */
  text: TextStyle;
}

const f = (fontFamily: string): TextStyle => ({ fontFamily, fontWeight: 'normal' });

export const FONTS: FontPack[] = [
  { id: 'classic', label: 'Classic', display: { fontWeight: '900' }, time: { fontWeight: '200' }, text: { fontFamily: 'serif' } },
  { id: 'editorial', label: 'Editorial', display: f('PlayfairDisplay_900Black'), time: f('PlayfairDisplay_400Regular'), text: f('PlayfairDisplay_400Regular_Italic') },
  { id: 'poster', label: 'Poster', display: f('BebasNeue_400Regular'), time: f('BebasNeue_400Regular'), text: f('SpaceGrotesk_400Regular') },
  { id: 'luxe', label: 'Luxe', display: f('CormorantGaramond_700Bold'), time: f('CormorantGaramond_300Light'), text: f('CormorantGaramond_500Medium') },
  { id: 'modern', label: 'Modern', display: f('SpaceGrotesk_700Bold'), time: f('SpaceGrotesk_300Light'), text: f('SpaceGrotesk_400Regular') },
  { id: 'heavy', label: 'Heavy', display: f('Anton_400Regular'), time: f('Anton_400Regular'), text: f('SpaceGrotesk_500Medium') },
];

export const fontPack = (id: string | undefined) => FONTS.find((x) => x.id === id) ?? FONTS[0];

/** Width of a capital in the display font, as a share of the font size (for fitting the weekday). */
export const DISPLAY_WIDTH: Record<FontId, number> = { classic: 0.66, editorial: 0.72, poster: 0.42, luxe: 0.62, modern: 0.66, heavy: 0.5 };

export type DesignId = 'widgets' | 'editorial' | 'centered' | 'minimal' | 'poster' | 'calendar';

export const DESIGNS: { id: DesignId; label: string; note: string }[] = [
  { id: 'widgets', label: 'Widgets', note: 'Music, weather, season, glyph dock' },
  { id: 'editorial', label: 'Editorial', note: 'Vertical weekday, time set right' },
  { id: 'centered', label: 'Centred', note: 'Big centred clock, icon dock' },
  { id: 'minimal', label: 'Minimal', note: 'No icons — favourites as words' },
  { id: 'poster', label: 'Poster', note: 'Stacked giant hours and minutes' },
  { id: 'calendar', label: 'Calendar', note: 'Big date, favourites grid' },
];

