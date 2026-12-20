import { requireOptionalNativeModule } from 'expo';

export interface LaunchableApp {
  label: string;
  packageName: string;
  activity: string;
}

export type MediaCommand = 'play' | 'pause' | 'toggle' | 'next' | 'previous';

interface Subscription {
  remove(): void;
}

interface AuraLauncherNative {
  getApps(): LaunchableApp[];
  launch(packageName: string, activity: string): boolean;
  openAppInfo(packageName: string): boolean;
  uninstall(packageName: string): boolean;
  openHomeSettings(): boolean;
  isDefaultHome(): boolean;
  launchedAsHome(): boolean;
  consumeHomeLaunch(): boolean;
  getBattery(): { level: number; charging: boolean };
  openCalendar(): boolean;
  openClock(): boolean;
  openSettings(): boolean;
  openWebSearch(query: string): boolean;
  expandNotifications(): boolean;
  isMusicActive(): boolean;
  mediaCommand(command: MediaCommand): boolean;
  openMusicApp(): boolean;
  openApp(packageName: string): boolean;
  addListener(event: 'onHome' | 'onPackagesChanged', fn: () => void): Subscription;
}

/** Present only in Android builds (not Expo Go or web). Every helper degrades to a no-op without it. */
const native = requireOptionalNativeModule<AuraLauncherNative>('AuraLauncher');

const safe = <T,>(fn: () => T, fallback: T): T => {
  try {
    return native ? fn() : fallback;
  } catch {
    return fallback;
  }
};

export const launcherAvailable = () => !!native;
export const getApps = () => safe(() => native!.getApps(), [] as LaunchableApp[]);
export const launchApp = (a: LaunchableApp) => safe(() => native!.launch(a.packageName, a.activity), false);
export const openAppInfo = (pkg: string) => safe(() => native!.openAppInfo(pkg), false);
export const uninstallApp = (pkg: string) => safe(() => native!.uninstall(pkg), false);
export const openHomeSettings = () => safe(() => native!.openHomeSettings(), false);
export const isDefaultHome = () => safe(() => native!.isDefaultHome(), false);
export const launchedAsHome = () => safe(() => native!.launchedAsHome(), false);
export const consumeHomeLaunch = () => safe(() => native!.consumeHomeLaunch(), false);
export const getBattery = () => safe(() => native!.getBattery(), { level: -1, charging: false });
export const openCalendar = () => safe(() => native!.openCalendar(), false);
export const openClock = () => safe(() => native!.openClock(), false);
export const openSettings = () => safe(() => native!.openSettings(), false);
export const openWebSearch = (q: string) => safe(() => native!.openWebSearch(q), false);
export const expandNotifications = () => safe(() => native!.expandNotifications(), false);

export const isMusicActive = () => safe(() => native!.isMusicActive(), false);
export const openMusicApp = () => safe(() => native!.openMusicApp(), false);
export const mediaCommand = (c: MediaCommand) => safe(() => native!.mediaCommand(c), false);
export const openApp = (pkg: string) => safe(() => native!.openApp(pkg), false);

export function onHomePressed(fn: () => void): Subscription {
  return safe(() => native!.addListener('onHome', fn), { remove() {} });
}

export function onPackagesChanged(fn: () => void): Subscription {
  return safe(() => native!.addListener('onPackagesChanged', fn), { remove() {} });
}
