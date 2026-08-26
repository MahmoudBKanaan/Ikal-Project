import { fileURLToPath, URL } from 'node:url';

import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

const sourceAlias = (path: string) => fileURLToPath(new URL(path, import.meta.url));

export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: {
      '@app': sourceAlias('./src/app'),
      '@assets': sourceAlias('./src/assets'),
      '@entities': sourceAlias('./src/entities'),
      '@features': sourceAlias('./src/features'),
      '@routes': sourceAlias('./src/routes'),
      '@shared': sourceAlias('./src/shared'),
      '@styles': sourceAlias('./src/styles'),
    },
  },
  test: {
    environment: 'jsdom',
    env: {
      VITE_DATA_SOURCE: 'backend',
    },
    globals: true,
    include: ['src/**/*.component.test.{ts,tsx}'],
    setupFiles: ['./src/test/setup.ts'],
  },
});
