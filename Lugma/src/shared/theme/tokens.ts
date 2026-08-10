export const tokens = Object.freeze({
  color: {
    primary: '#653B22', onPrimary: '#FFFFFF', primaryContainer: '#F2D7C3', onPrimaryContainer: '#2B1609',
    secondary: '#486547', onSecondary: '#FFFFFF', background: '#FFF8F0', surface: '#FFF8F0', surfaceVariant: '#F0E3D7',
    onSurface: '#211A16', onSurfaceVariant: '#55443B', error: '#BA1A1A', success: '#2E6B3E', warning: '#8A5A00', outline: '#89746A',
  },
  spacing: { xxs: 4, xs: 8, sm: 12, md: 16, lg: 24, xl: 32, xxl: 48 },
  radius: { sm: 8, md: 12, lg: 20, pill: 999 },
  typography: { body: 16, label: 14, title: 22, headline: 32, minimumReadable: 12 },
  touchTarget: 48,
} as const);
