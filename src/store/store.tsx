import AsyncStorage from '@react-native-async-storage/async-storage';
import React, { createContext, useCallback, useContext, useEffect, useMemo, useReducer, useRef } from 'react';

const KEY = 'aura.state.v1';

export interface SavedEntry {
  id: string;
  kind: 'wallpaper' | 'icon';
  at: number;
}

/** Per-theme install-kit progress. */
export interface KitProgress {
  variant?: string;
  savedIcons: string[];
  done: string[];
}

/** Aura Home (launcher) preferences. Apps are keyed "package/activity". */
export interface LauncherPrefs {
  theme: string;
  pinned: string[];
  hidden: string[];
  secret: string;
  guided: boolean;
  /** Your own home photo (private file copy); empty = use the theme wallpaper. */
  photo: string;
  /** Text colour over your photo. */
  photoInk: 'dark' | 'light';
  /** Apps shown on the home screen itself (no limit). */
  favorites: string[];
  favLabels: boolean;
  design: 'widgets' | 'editorial' | 'centered' | 'minimal' | 'poster' | 'calendar';
  /** Widget ids in the top and bottom stacks (Widgets design). */
  topWidgets: string[];
  bottomWidgets: string[];
  /** Weather city for the widgets. */
  place: { name: string; lat: number; lon: number };
  font: 'classic' | 'editorial' | 'poster' | 'luxe' | 'modern' | 'heavy';
  drawer: 'list' | 'grid';
}

export const defaultLauncher: LauncherPrefs = {
  theme: 'crimson-drift',
  pinned: [],
  hidden: [],
  secret: '',
  guided: false,
  photo: '',
  photoInk: 'light',
  favorites: [],
  favLabels: false,
  design: 'widgets',
  place: { name: 'Darjeeling', lat: 27.041, lon: 88.2663 },
  topWidgets: ['music', 'greeting', 'clock'],
  bottomWidgets: ['season', 'weather', 'quick'],
  font: 'classic',
  drawer: 'list',
};

export interface AppState {
  hydrated: boolean;
  favWallpapers: string[];
  favThemes: string[];
  recent: string[];
  saved: SavedEntry[];
  onboarded: boolean;
  name: string;
  reduceMotion: boolean;
  kits: Record<string, KitProgress>;
  launcher: LauncherPrefs;
}

const initial: AppState = {
  hydrated: false,
  favWallpapers: [],
  favThemes: [],
  recent: [],
  saved: [],
  onboarded: false,
  name: '',
  reduceMotion: false,
  kits: {},
  launcher: defaultLauncher,
};

const emptyKit: KitProgress = { savedIcons: [], done: [] };

type Action =
  | { type: 'hydrate'; state: Partial<AppState> }
  | { type: 'toggleFavWallpaper'; id: string }
  | { type: 'toggleFavTheme'; id: string }
  | { type: 'viewed'; id: string }
  | { type: 'saved'; entry: SavedEntry }
  | { type: 'set'; patch: Partial<AppState> }
  | { type: 'kitVariant'; theme: string; variant: string }
  | { type: 'kitIconsSaved'; theme: string; ids: string[] }
  | { type: 'kitToggleStep'; theme: string; step: string }
  | { type: 'launcher'; patch: Partial<LauncherPrefs> }
  | { type: 'clearHistory' }
  | { type: 'reset' };

function toggle(list: string[], id: string) {
  return list.includes(id) ? list.filter((x) => x !== id) : [id, ...list];
}

function reducer(s: AppState, a: Action): AppState {
  switch (a.type) {
    case 'hydrate':
      return { ...s, ...a.state, hydrated: true };
    case 'toggleFavWallpaper':
      return { ...s, favWallpapers: toggle(s.favWallpapers, a.id) };
    case 'toggleFavTheme':
      return { ...s, favThemes: toggle(s.favThemes, a.id) };
    case 'viewed':
      return { ...s, recent: [a.id, ...s.recent.filter((x) => x !== a.id)].slice(0, 24) };
    case 'saved':
      return { ...s, saved: [a.entry, ...s.saved].slice(0, 100) };
    case 'set':
      return { ...s, ...a.patch };
    case 'kitVariant':
      return { ...s, kits: { ...s.kits, [a.theme]: { ...emptyKit, ...s.kits[a.theme], variant: a.variant } } };
    case 'kitIconsSaved': {
      const k = { ...emptyKit, ...s.kits[a.theme] };
      return { ...s, kits: { ...s.kits, [a.theme]: { ...k, savedIcons: [...new Set([...k.savedIcons, ...a.ids])] } } };
    }
    case 'kitToggleStep': {
      const k = { ...emptyKit, ...s.kits[a.theme] };
      return { ...s, kits: { ...s.kits, [a.theme]: { ...k, done: toggle(k.done, a.step) } } };
    }
    case 'launcher':
      return { ...s, launcher: { ...s.launcher, ...a.patch } };
    case 'clearHistory':
      return { ...s, recent: [], saved: [] };
    case 'reset':
      return { ...initial, hydrated: true, onboarded: true, launcher: s.launcher };
  }
}

interface Ctx {
  state: AppState;
  toggleFavWallpaper(id: string): void;
  toggleFavTheme(id: string): void;
  markViewed(id: string): void;
  recordSave(id: string, kind: SavedEntry['kind']): void;
  set(patch: Partial<AppState>): void;
  kit(theme: string): KitProgress;
  setKitVariant(theme: string, variant: string): void;
  markIconsSaved(theme: string, ids: string[]): void;
  toggleKitStep(theme: string, step: string): void;
  setLauncher(patch: Partial<LauncherPrefs>): void;
  clearHistory(): void;
  resetAll(): void;
}

function hydrateSaved(saved: Partial<AppState>): Partial<AppState> {
  return { kits: {}, ...saved, launcher: { ...defaultLauncher, ...saved.launcher } };
}

const StoreContext = createContext<Ctx | null>(null);

export function StoreProvider({ children }: { children: React.ReactNode }) {
  const [state, dispatch] = useReducer(reducer, initial);
  const ready = useRef(false);

  useEffect(() => {
    (async () => {
      try {
        const raw = await AsyncStorage.getItem(KEY);
        dispatch({ type: 'hydrate', state: raw ? hydrateSaved(JSON.parse(raw)) : {} });
      } catch {
        dispatch({ type: 'hydrate', state: {} });
      } finally {
        ready.current = true;
      }
    })();
  }, []);

  useEffect(() => {
    if (!ready.current || !state.hydrated) return;
    const { hydrated, ...persist } = state;
    AsyncStorage.setItem(KEY, JSON.stringify(persist)).catch(() => {});
  }, [state]);

  const toggleFavWallpaper = useCallback((id: string) => dispatch({ type: 'toggleFavWallpaper', id }), []);
  const toggleFavTheme = useCallback((id: string) => dispatch({ type: 'toggleFavTheme', id }), []);
  const markViewed = useCallback((id: string) => dispatch({ type: 'viewed', id }), []);
  const recordSave = useCallback(
    (id: string, kind: SavedEntry['kind']) => dispatch({ type: 'saved', entry: { id, kind, at: Date.now() } }),
    [],
  );
  const set = useCallback((patch: Partial<AppState>) => dispatch({ type: 'set', patch }), []);
  const kit = useCallback((theme: string) => ({ ...emptyKit, ...state.kits[theme] }), [state.kits]);
  const setKitVariant = useCallback((theme: string, variant: string) => dispatch({ type: 'kitVariant', theme, variant }), []);
  const markIconsSaved = useCallback((theme: string, ids: string[]) => dispatch({ type: 'kitIconsSaved', theme, ids }), []);
  const toggleKitStep = useCallback((theme: string, step: string) => dispatch({ type: 'kitToggleStep', theme, step }), []);
  const setLauncher = useCallback((patch: Partial<LauncherPrefs>) => dispatch({ type: 'launcher', patch }), []);
  const clearHistory = useCallback(() => dispatch({ type: 'clearHistory' }), []);
  const resetAll = useCallback(() => dispatch({ type: 'reset' }), []);

  const value = useMemo(
    () => ({
      state, toggleFavWallpaper, toggleFavTheme, markViewed, recordSave, set,
      kit, setKitVariant, markIconsSaved, toggleKitStep, setLauncher, clearHistory, resetAll,
    }),
    [state, toggleFavWallpaper, toggleFavTheme, markViewed, recordSave, set, kit, setKitVariant, markIconsSaved, toggleKitStep, setLauncher, clearHistory, resetAll],
  );
  return <StoreContext.Provider value={value}>{children}</StoreContext.Provider>;
}

export function useStore() {
  const ctx = useContext(StoreContext);
  if (!ctx) throw new Error('useStore must be used inside StoreProvider');
  return ctx;
}
