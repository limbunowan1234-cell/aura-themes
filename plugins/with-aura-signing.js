/**
 * Signs release builds with Aura's own private key when the build provides one
 * (GitHub secrets AURA_KEYSTORE_BASE64 + AURA_KEYSTORE_PASSWORD, see
 * .github/workflows/android-apk.yml). Without them, the template's debug key is used.
 *
 * The keystore and its password are never committed: this repo is public.
 */
const { withAppBuildGradle } = require('expo/config-plugins');

const MARK = '// aura-signing';

const BLOCK = `
${MARK}: own release key when the build passes -PAURA_STORE_FILE=… (CI secrets)
if (project.hasProperty('AURA_STORE_FILE')) {
    android {
        signingConfigs {
            auraRelease {
                storeFile file(project.property('AURA_STORE_FILE'))
                storePassword project.property('AURA_STORE_PASSWORD')
                keyAlias project.property('AURA_KEY_ALIAS')
                keyPassword project.property('AURA_STORE_PASSWORD')
            }
        }
        buildTypes.release.signingConfig signingConfigs.auraRelease
    }
}
`;

module.exports = function withAuraSigning(config) {
  return withAppBuildGradle(config, (cfg) => {
    if (cfg.modResults.language === 'groovy' && !cfg.modResults.contents.includes(MARK)) {
      cfg.modResults.contents += BLOCK;
    }
    return cfg;
  });
};
