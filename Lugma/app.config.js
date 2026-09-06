module.exports = ({ config }) => {
  const googleMapsApiKey = process.env.GOOGLE_MAPS_API_KEY?.trim();
  const apiUrl = process.env.EXPO_PUBLIC_API_URL?.trim();
  const allowLocalHttp = process.env.IKAL_ALLOW_LOCAL_HTTP === 'true';
  const demo = process.env.EXPO_PUBLIC_APP_ENV === 'demo';
  return {
    ...config,
    ...(demo ? { name: 'Luqma Demo', scheme: 'luqma-demo' } : {}),
    extra: {
      ...config.extra,
      environment: demo ? 'demo' : 'default',
      ...(apiUrl ? { apiUrl } : {}),
      googleMapsEnabled: Boolean(googleMapsApiKey),
    },
    ios: {
      ...config.ios,
      ...(demo ? { bundleIdentifier: `${config.ios.bundleIdentifier}.demo` } : {}),
      infoPlist: {
        ...config.ios?.infoPlist,
        NSLocalNetworkUsageDescription:
          'Luqma connects to the development server and API on your local network.',
        ...(allowLocalHttp
          ? {
              NSAppTransportSecurity: {
                ...config.ios?.infoPlist?.NSAppTransportSecurity,
                NSAllowsArbitraryLoads: true,
              },
            }
          : {}),
      },
    },
    android: {
      ...config.android,
      ...(demo ? { package: `${config.android.package}.demo` } : {}),
      ...(googleMapsApiKey
        ? {
            config: {
              ...config.android?.config,
              googleMaps: { apiKey: googleMapsApiKey },
            },
          }
        : {}),
    },
  };
};
