/// <reference types="vitest/config" />

import { fileURLToPath, URL } from 'node:url';

import react from '@vitejs/plugin-react';
import { defineConfig, loadEnv } from 'vite';

const sourceAlias = (path: string) => fileURLToPath(new URL(path, import.meta.url));

export default defineConfig(({ mode }) => {
  const serverEnvironment = loadEnv(mode, '.', ['DEV_BACKEND_ORIGIN']);
  const backendOrigin = serverEnvironment.DEV_BACKEND_ORIGIN || 'http://127.0.0.1:8080';
  const parsedBackendOrigin = new URL(backendOrigin);
  if (!['http:', 'https:'].includes(parsedBackendOrigin.protocol)) {
    throw new Error('DEV_BACKEND_ORIGIN must use HTTP or HTTPS.');
  }

  return {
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
    preview: {
      host: '127.0.0.1',
      port: 6001,
      strictPort: true,
    },
    server: {
      host: '127.0.0.1',
      port: 6001,
      strictPort: true,
      proxy: {
        '/actuator': { target: parsedBackendOrigin.origin },
        '/api': { target: parsedBackendOrigin.origin },
      },
    },
    test: {
      environment: 'jsdom',
      env: {
        VITE_API_DIAGNOSTICS_ENABLED: 'true',
        VITE_APP_ENV: 'test',
      },
      globals: true,
      setupFiles: ['./src/test/setup.ts'],
      exclude: ['e2e/**', 'node_modules/**', 'dist/**'],
      coverage: {
        provider: 'v8',
        reporter: ['text', 'html', 'json-summary'],
      },
    },
  };
});
