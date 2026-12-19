// Registers Aura's main activity as a Home screen (launcher), so Android offers it under
// Settings → Apps → Default apps → Home app. The app still opens normally from its own icon.
const { withAndroidManifest, AndroidConfig } = require('expo/config-plugins');

module.exports = function withAuraHome(config) {
  return withAndroidManifest(config, (cfg) => {
    const activity = AndroidConfig.Manifest.getMainActivityOrThrow(cfg.modResults);
    activity.$['android:launchMode'] = 'singleTask';
    activity.$['android:stateNotNeeded'] = 'true';
    activity.$['android:clearTaskOnLaunch'] = 'true';
    activity.$['android:excludeFromRecents'] = activity.$['android:excludeFromRecents'] ?? 'false';
    const filters = (activity['intent-filter'] = activity['intent-filter'] || []);
    const isHome = (f) => (f.category || []).some((c) => c.$['android:name'] === 'android.intent.category.HOME');
    if (!filters.some(isHome)) {
      filters.push({
        action: [{ $: { 'android:name': 'android.intent.action.MAIN' } }],
        category: [
          { $: { 'android:name': 'android.intent.category.HOME' } },
          { $: { 'android:name': 'android.intent.category.DEFAULT' } },
        ],
      });
    }
    // Second app icon, "Aura Home", that opens straight into the launcher.
    const app = AndroidConfig.Manifest.getMainApplicationOrThrow(cfg.modResults);
    const aliases = (app['activity-alias'] = app['activity-alias'] || []);
    if (!aliases.some((a) => a.$['android:name'] === '.AuraHomeAlias')) {
      aliases.push({
        $: {
          'android:name': '.AuraHomeAlias',
          'android:targetActivity': '.MainActivity',
          'android:label': 'Aura Home',
          'android:icon': '@mipmap/ic_launcher',
          'android:roundIcon': '@mipmap/ic_launcher_round',
          'android:exported': 'true',
        },
        'intent-filter': [
          {
            action: [{ $: { 'android:name': 'android.intent.action.MAIN' } }],
            category: [{ $: { 'android:name': 'android.intent.category.LAUNCHER' } }],
          },
        ],
      });
    }
    return cfg;
  });
};
