// "Use my own photo" for Aura Home: pick from the gallery (Android photo picker, no permission needed),
// crop to a phone shape, keep a private copy so it survives the gallery item being deleted.
import { File, Paths } from 'expo-file-system';
import * as ImagePicker from 'expo-image-picker';
import { Platform } from 'react-native';

export async function pickHomePhoto(previous?: string): Promise<string | null> {
  const res = await ImagePicker.launchImageLibraryAsync({
    mediaTypes: ['images'],
    allowsEditing: true,
    aspect: [9, 19.5],
    quality: 0.92,
  });
  if (res.canceled || !res.assets?.length) return null;
  const picked = res.assets[0].uri;
  if (Platform.OS === 'web') return picked;
  // New name each time so the image cache never shows the old photo.
  const dest = new File(Paths.document, `aura-home-${Date.now()}.jpg`);
  await new File(picked).copy(dest);
  removeHomePhoto(previous);
  return dest.uri;
}

export function removeHomePhoto(uri?: string) {
  if (!uri || Platform.OS === 'web') return;
  try {
    const f = new File(uri);
    if (f.exists) f.delete();
  } catch {}
}
