const { withAndroidManifest, withDangerousMod } = require('expo/config-plugins');
const fs = require('fs');
const path = require('path');

function configuredHttpHost(config) {
  const raw = process.env.EXPO_PUBLIC_API_URL || config.extra?.apiUrl;
  if (!raw) return null;
  try {
    const url = new URL(raw);
    if (url.protocol !== 'http:' || !/^[a-z0-9.-]+$/i.test(url.hostname)) return null;
    return url.hostname;
  } catch {
    return null;
  }
}

function networkSecurityConfig(config) {
  const hosts = new Set(['10.0.2.2', '127.0.0.1']);
  const configuredHost = configuredHttpHost(config);
  if (configuredHost) hosts.add(configuredHost);
  const domains = [...hosts]
    .map(host => `    <domain includeSubdomains="false">${host}</domain>`)
    .join('\n');
  return `<?xml version="1.0" encoding="utf-8"?>
<!-- LOCAL TESTING ONLY: permit loopback/emulator aliases and the explicitly configured local API host. -->
<network-security-config>
  <base-config cleartextTrafficPermitted="false" />
  <domain-config cleartextTrafficPermitted="true">
${domains}
  </domain-config>
</network-security-config>
`;
}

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
      await fs.promises.writeFile(
        path.join(xmlDirectory, 'network_security_config.xml'),
        networkSecurityConfig(currentConfig),
        'utf8',
      );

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

module.exports.configuredHttpHost = configuredHttpHost;
module.exports.networkSecurityConfig = networkSecurityConfig;
