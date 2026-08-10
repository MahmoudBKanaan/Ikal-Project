const { withAndroidManifest, withDangerousMod } = require('expo/config-plugins');
const fs = require('fs');
const path = require('path');

const NETWORK_SECURITY_CONFIG = `<?xml version="1.0" encoding="utf-8"?>
<!-- LOCAL TESTING ONLY: permit emulator and USB-reversed loopback; all other cleartext HTTP remains blocked. -->
<network-security-config>
  <base-config cleartextTrafficPermitted="false" />
  <domain-config cleartextTrafficPermitted="true">
    <domain includeSubdomains="false">10.0.2.2</domain>
    <domain includeSubdomains="false">127.0.0.1</domain>
  </domain-config>
</network-security-config>
`;

const DEBUG_NETWORK_SECURITY_CONFIG = `<?xml version="1.0" encoding="utf-8"?>
<!-- LOCAL TESTING ONLY: debug builds may reach a host backend through adb reverse or a development LAN. -->
<network-security-config>
  <base-config cleartextTrafficPermitted="true" />
</network-security-config>
`;

module.exports = function withLocalAndroidHttp(config) {
  config = withAndroidManifest(config, currentConfig => {
    const application = currentConfig.modResults.manifest.application?.[0];
    if (!application) throw new Error('Android application manifest entry was not generated.');

    application.$['android:usesCleartextTraffic'] = 'true';
    application.$['android:networkSecurityConfig'] = '@xml/network_security_config';
    return currentConfig;
  });

  return withDangerousMod(config, [
    'android',
    async currentConfig => {
      const xmlDirectory = path.join(currentConfig.modRequest.projectRoot, 'android', 'app', 'src', 'main', 'res', 'xml');
      await fs.promises.mkdir(xmlDirectory, { recursive: true });
      await fs.promises.writeFile(path.join(xmlDirectory, 'network_security_config.xml'), NETWORK_SECURITY_CONFIG, 'utf8');

      for (const variant of ['debug', 'debugOptimized']) {
        const debugXmlDirectory = path.join(
          currentConfig.modRequest.projectRoot,
          'android',
          'app',
          'src',
          variant,
          'res',
          'xml',
        );
        await fs.promises.mkdir(debugXmlDirectory, { recursive: true });
        await fs.promises.writeFile(
          path.join(debugXmlDirectory, 'network_security_config.xml'),
          DEBUG_NETWORK_SECURITY_CONFIG,
          'utf8',
        );
      }
      return currentConfig;
    },
  ]);
};
