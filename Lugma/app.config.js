module.exports = ({ config }) => {
  const googleMapsApiKey = process.env.GOOGLE_MAPS_API_KEY?.trim();
  const apiUrl = process.env.EXPO_PUBLIC_API_URL?.trim();
  const allowLocalHttp = process.env.IKAL_ALLOW_LOCAL_HTTP === 'true';
  return {
    ...config,
    extra: {
      ...config.extra,
      ...(apiUrl ? { apiUrl } : {}),
      googleMapsEnabled: Boolean(googleMapsApiKey),
    },
    ios: {
      ...config.ios,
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
