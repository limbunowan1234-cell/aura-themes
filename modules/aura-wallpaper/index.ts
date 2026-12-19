import { requireOptionalNativeModule } from 'expo';

export type WallpaperTarget = 'home' | 'lock' | 'both';

interface AuraWallpaperNative {
  isSupported(): boolean;
  setWallpaperAsync(uri: string, target: WallpaperTarget): Promise<boolean>;
}

/** Present only in Android builds that include the native module (not in Expo Go, iOS or web). */
const native = requireOptionalNativeModule<AuraWallpaperNative>('AuraWallpaper');

export function canSetWallpaperDirectly() {
  try {
    return !!native && native.isSupported();
  } catch {
    return false;
  }
}

export async function setWallpaperAsync(uri: string, target: WallpaperTarget) {
  if (!native) throw new Error('Direct wallpaper setting is not available in this build.');
  return native.setWallpaperAsync(uri, target);
}
