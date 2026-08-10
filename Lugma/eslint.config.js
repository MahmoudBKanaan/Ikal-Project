const { defineConfig } = require('eslint/config');
const expo = require('eslint-config-expo/flat');

module.exports = defineConfig([
  ...expo,
  { ignores: ['src/shared/api/generated/**', 'node_modules/**', '.expo/**', '.build-tools/**', 'android/**', 'dist*/**', '*.ai'] },
]);
