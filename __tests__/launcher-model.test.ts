import { THEMES } from '../src/data/catalog';
import { appKey, DEMO_APPS, filterApps, homeClock, iconFor, launcherLook, sections, slotFor } from '../src/launcher/model';

describe('Aura Home model', () => {
  it('maps packages to Aura icon slots', () => {
    expect(slotFor('com.whatsapp')).toBe('app-whatsapp');
    expect(slotFor('com.google.android.dialer')).toBe('phone');
    expect(slotFor('com.sec.android.app.camera')).toBe('camera');
    expect(slotFor('com.example.unknown')).toBeUndefined();
    const crimson = THEMES.find((t) => t.id === 'crimson-drift')!;
    expect(iconFor(crimson, 'com.spotify.music')).toBeDefined();
  });

  it('hides apps unless the secret word is typed', () => {
    const wa = DEMO_APPS.find((a) => a.label === 'WhatsApp')!;
    const hidden = [appKey(wa)];
    expect(filterApps(DEMO_APPS, '', hidden, 'drift').list).not.toContain(wa);
    expect(filterApps(DEMO_APPS, 'whats', hidden, 'drift').list).toHaveLength(0);
    const vault = filterApps(DEMO_APPS, ' Drift ', hidden, 'drift');
    expect(vault.vault).toBe(true);
    expect(vault.list).toEqual([wa]);
    expect(filterApps(DEMO_APPS, '', hidden, '').vault).toBe(false);
  });

  it('ranks prefix matches first and groups by letter', () => {
    const r = filterApps(DEMO_APPS, 'ca', [], '').list.map((a) => a.label);
    expect(r.slice(0, 3)).toEqual(['Calculator', 'Calendar', 'Camera']);
    const s = sections(DEMO_APPS);
    expect(s[0].letter).toBe('C');
    expect(s.map((x) => x.letter)).toEqual([...new Set(s.map((x) => x.letter))]);
  });

  it('formats the editorial clock and picks readable ink', () => {
    const c = homeClock(new Date(2026, 11, 17, 9, 5));
    expect(c).toMatchObject({ weekday: 'THURSDAY', time: '09:05', date: '17 DECEMBER', year: '2026' });
    const crimson = launcherLook(THEMES.find((t) => t.id === 'crimson-drift')!);
    expect(crimson.lightWallpaper).toBe(true);
    expect(crimson.fg).toBe('#1a0d10');
  });
});
