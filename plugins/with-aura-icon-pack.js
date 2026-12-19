/**
 * Makes Aura a launcher icon pack ("Aura Ink") for Nova, Lawnchair, Niagara, Smart Launcher and
 * other launchers that read the ADW/Nova icon-pack format.
 *  - copies one theme's icons into res/drawable-nodpi as aura_<slot>
 *  - writes res/xml/appfilter.xml (app → icon) and res/xml/drawable.xml (picker list)
 *  - adds the icon-pack intent filters to MainActivity
 */
const fs = require('fs');
const path = require('path');
const { withAndroidManifest, withDangerousMod, AndroidConfig } = require('expo/config-plugins');

const ACTIONS = [
  'org.adw.launcher.THEMES',
  'org.adw.launcher.icons.ACTION_PICK_ICON',
  'com.novalauncher.THEME',
  'com.teslacoilsw.launcher.THEME',
  'com.gau.go.launcherex.theme',
  'ch.deletescape.lawnchair.ICONPACK',
  'app.lawnchair.icons.THEMED_ICON',
];

const res = (slot) => 'aura_' + slot.replace(/[^a-z0-9]+/gi, '_').toLowerCase();
const esc = (s) => s.replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;');

function withIconPackFiles(config, { theme, variant }) {
  return withDangerousMod(config, [
    'android',
    async (cfg) => {
      const root = cfg.modRequest.projectRoot;
      const resDir = path.join(cfg.modRequest.platformProjectRoot, 'app/src/main/res');
      const srcDir = path.join(root, 'assets/icons', theme, variant);
      const brands = JSON.parse(fs.readFileSync(path.join(root, 'tools/gen/brands.json'), 'utf8'));
      const system = JSON.parse(fs.readFileSync(path.join(root, 'tools/gen/system-apps.json'), 'utf8'));

      const drawDir = path.join(resDir, 'drawable-nodpi');
      const xmlDir = path.join(resDir, 'xml');
      fs.mkdirSync(drawDir, { recursive: true });
      fs.mkdirSync(xmlDir, { recursive: true });

      const slots = fs.readdirSync(srcDir).filter((f) => f.endsWith('.jpg')).map((f) => f.slice(0, -4)).sort();
      for (const s of slots) fs.copyFileSync(path.join(srcDir, s + '.jpg'), path.join(drawDir, res(s) + '.jpg'));

      const items = [];
      for (const b of brands) for (const c of b.components) items.push([c, res('app-' + b.id)]);
      for (const [slot, comps] of Object.entries(system)) for (const c of comps) items.push([c, res(slot)]);

      const appfilter = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<resources>',
        ...items.map(([c, d]) => `  <item component="ComponentInfo{${esc(c)}}" drawable="${d}" />`),
        '</resources>',
        '',
      ].join('\n');
      fs.writeFileSync(path.join(xmlDir, 'appfilter.xml'), appfilter);

      const apps = slots.filter((s) => s.startsWith('app-'));
      const others = slots.filter((s) => !s.startsWith('app-'));
      const drawable = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<resources>',
        '  <version>1</version>',
        '  <category title="Apps" />',
        ...apps.map((s) => `  <item drawable="${res(s)}" />`),
        '  <category title="Aura" />',
        ...others.map((s) => `  <item drawable="${res(s)}" />`),
        '</resources>',
        '',
      ].join('\n');
      fs.writeFileSync(path.join(xmlDir, 'drawable.xml'), drawable);

      // Some launchers read these from assets/ instead of res/xml.
      const assetsDir = path.join(cfg.modRequest.platformProjectRoot, 'app/src/main/assets');
      fs.mkdirSync(assetsDir, { recursive: true });
      fs.writeFileSync(path.join(assetsDir, 'appfilter.xml'), appfilter);
      fs.writeFileSync(path.join(assetsDir, 'drawable.xml'), drawable);
      return cfg;
    },
  ]);
}

function withIconPackManifest(config) {
  return withAndroidManifest(config, (cfg) => {
    const activity = AndroidConfig.Manifest.getMainActivityOrThrow(cfg.modResults);
    activity['intent-filter'] = activity['intent-filter'] ?? [];
    const has = activity['intent-filter'].some((f) =>
      (f.action ?? []).some((a) => a.$['android:name'] === ACTIONS[0]),
    );
    if (!has) {
      activity['intent-filter'].push({
        action: ACTIONS.map((name) => ({ $: { 'android:name': name } })),
        category: [{ $: { 'android:name': 'android.intent.category.DEFAULT' } }],
      });
    }
    return cfg;
  });
}

module.exports = function withAuraIconPack(config, props = {}) {
  const opts = { theme: props.theme ?? 'ink-coast', variant: props.variant ?? 'signature' };
  return withIconPackManifest(withIconPackFiles(config, opts));
};
