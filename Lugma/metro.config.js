const { getDefaultConfig } = require('expo/metro-config');

const config = getDefaultConfig(__dirname);
// Demo is shipped as a bundled release, not a running Metro service. Limit the
// one-time bundling worker pool as well as Gradle's workers on small demo laptops.
if (process.env.EXPO_PUBLIC_APP_ENV === 'demo') config.maxWorkers = 2;

module.exports = config;
