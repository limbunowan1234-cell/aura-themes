/**
 * Real device actions on Android: save to the Gallery, share, and set the wallpaper directly
 * (falling back to the system "Set as" sheet).
 */
import { Asset } from 'expo-asset';
import { File, Paths } from 'expo-file-system';
import { getContentUriAsync } from 'expo-file-system/legacy';
import * as Haptics from 'expo-haptics';
import * as IntentLauncher from 'expo-intent-launcher';
import * as MediaLibrary from 'expo-media-library';
import * as Sharing from 'expo-sharing';
import { Linking, Platform } from 'react-native';
import {
  canSaveToGalleryNatively,
  canSetWallpaperDirectly,
  saveToGalleryAsync,
  setWallpaperAsync,
  type WallpaperTarget,
} from '../../modules/aura-wallpaper';

/** Android 10+ lets an app add its own images to the Gallery without any permission. */
const needsStoragePermission = () => Platform.OS === 'android' && Number(Platform.Version) < 29;

export type ActionResult =
  | { ok: true }
  | { ok: false; reason: 'denied' | 'unavailable' | 'error'; message: string; canAskAgain?: boolean };

/** Resolve a bundled image to a local file named nicely for Photos/sharing. */
async function localFile(module: number, fileName: string): Promise<string> {
  const asset = Asset.fromModule(module);
  await asset.downloadAsync();
  const src = asset.localUri ?? asset.uri;
  if (Platform.OS === 'web') return src;
  const dest = new File(Paths.cache, fileName);
  try {
    if (dest.exists) dest.delete();
    await new File(src).copy(dest);
    return dest.uri;
  } catch {
    return src;
  }
}

function webDownload(uri: string, fileName: string) {
  const a = (globalThis as any).document?.createElement('a');
  if (!a) return;
  a.href = uri;
  a.download = fileName;
  a.click();
}

export async function ensurePhotosPermission(): Promise<ActionResult> {
  try {
    const current = await MediaLibrary.getPermissionsAsync(true);
    if (current.granted) return { ok: true };
    if (!current.canAskAgain) {
      return {
        ok: false,
        reason: 'denied',
        canAskAgain: false,
        message:
          Platform.OS === 'android'
            ? 'Storage access is turned off for Aura. Open Settings → Apps → Aura → Permissions to allow it.'
            : 'Photos access is turned off for Aura. Open Settings → Aura → Photos and choose "Add Photos Only".',
      };
    }
    const req = await MediaLibrary.requestPermissionsAsync(true);
    if (req.granted) return { ok: true };
    return {
      ok: false,
      reason: 'denied',
      canAskAgain: req.canAskAgain,
      message: 'Aura needs permission to add images to your Gallery. Nothing else in your library is read.',
    };
  } catch (e: any) {
    return { ok: false, reason: 'error', message: e?.message ?? 'Could not check Photos permission.' };
  }
}

export async function saveImageToPhotos(module: number, fileName: string): Promise<ActionResult> {
  try {
    const uri = await localFile(module, fileName);
    if (Platform.OS === 'web') {
      webDownload(uri, fileName);
      return { ok: true };
    }
    if (canSaveToGalleryNatively()) {
      if (needsStoragePermission()) {
        const perm = await ensurePhotosPermission();
        if (!perm.ok) return perm;
      }
      await saveToGalleryAsync(uri, fileName);
    } else {
      const perm = await ensurePhotosPermission();
      if (!perm.ok) return perm;
      await MediaLibrary.Asset.create(uri);
    }
    Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success).catch(() => {});
    return { ok: true };
  } catch (e: any) {
    return { ok: false, reason: 'error', message: e?.message ?? 'Saving failed. Please try again.' };
  }
}

export async function saveManyToPhotos(
  items: { module: number; fileName: string }[],
  onProgress?: (done: number, total: number) => void,
): Promise<ActionResult & { count?: number }> {
  if (Platform.OS !== 'web' && (!canSaveToGalleryNatively() || needsStoragePermission())) {
    const perm = await ensurePhotosPermission();
    if (!perm.ok) return perm;
  }
  let count = 0;
  for (const it of items) {
    const r = await saveImageToPhotos(it.module, it.fileName);
    if (!r.ok) return { ...r, count };
    count++;
    onProgress?.(count, items.length);
  }
  return { ok: true, count };
}

export async function shareImage(module: number, fileName: string): Promise<ActionResult> {
  try {
    const uri = await localFile(module, fileName);
    if (Platform.OS === 'web' || !(await Sharing.isAvailableAsync())) {
      if (Platform.OS === 'web') {
        webDownload(uri, fileName);
        return { ok: true };
      }
      return { ok: false, reason: 'unavailable', message: 'Sharing is not available on this device.' };
    }
    await Sharing.shareAsync(uri, { mimeType: 'image/jpeg', UTI: 'public.jpeg', dialogTitle: fileName });
    return { ok: true };
  } catch (e: any) {
    return { ok: false, reason: 'error', message: e?.message ?? 'Sharing failed.' };
  }
}

const FLAG_GRANT_READ_URI_PERMISSION = 1;

/**
 * Android: hands the image to the system "Set as" sheet (ACTION_ATTACH_DATA). The user picks
 * their wallpaper app, then Home screen, Lock screen or both. Aura cannot see whether they
 * finished, so callers must not claim it was applied.
 */
export async function applyOnAndroid(module: number, fileName: string): Promise<ActionResult> {
  if (Platform.OS !== 'android') {
    return { ok: false, reason: 'unavailable', message: 'This Apply flow is for Android.' };
  }
  try {
    const uri = await localFile(module, fileName);
    const contentUri = await getContentUriAsync(uri);
    await IntentLauncher.startActivityAsync('android.intent.action.ATTACH_DATA', {
      data: contentUri,
      type: 'image/jpeg',
      flags: FLAG_GRANT_READ_URI_PERMISSION,
      extra: { mimeType: 'image/jpeg' },
    });
    return { ok: true };
  } catch (e: any) {
    return {
      ok: false,
      reason: 'error',
      message: 'Could not open “Set as wallpaper”. Save it to your Gallery and set it from there.',
    };
  }
}

export type { WallpaperTarget };
export { canSetWallpaperDirectly };

/**
 * Android: sets the wallpaper directly through WallpaperManager. Success here is real —
 * the system accepted the image — so callers may say it was applied.
 */
export async function setWallpaperAndroid(module: number, fileName: string, target: WallpaperTarget): Promise<ActionResult> {
  if (Platform.OS !== 'android' || !canSetWallpaperDirectly()) {
    return { ok: false, reason: 'unavailable', message: 'This device does not let apps set the wallpaper directly.' };
  }
  try {
    const uri = await localFile(module, fileName);
    await setWallpaperAsync(uri, target);
    Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success).catch(() => {});
    return { ok: true };
  } catch (e: any) {
    return { ok: false, reason: 'error', message: e?.message ?? 'Could not set the wallpaper.' };
  }
}

export const TARGET_LABEL: Record<WallpaperTarget, string> = {
  home: 'Home screen',
  lock: 'Lock screen',
  both: 'Home and Lock screens',
};

/** Where saved images go. */
export const PHOTOS_NAME = 'Gallery';

export function openAppSettings() {
  return Linking.openSettings();
}

export function fileNameFor(title: string, suffix = 'jpg') {
  return `Aura-${title.replace(/[^a-z0-9]+/gi, '-')}.${suffix}`;
}
