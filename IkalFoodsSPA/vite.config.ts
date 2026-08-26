/// <reference types="vitest/config" />

import { fileURLToPath, URL } from 'node:url';

import react from '@vitejs/plugin-react';
import { defineConfig, loadEnv } from 'vite';

const sourceAlias = (path: string) => fileURLToPath(new URL(path, import.meta.url));

export default defineConfig(({ mode }) => {
  const publicEnvironment = loadEnv(mode, '.', ['VITE_']);
  const configured = publicEnvironment.VITE_DATA_SOURCE;
  const dataSource = configured === '' ? 'backend' : configured;
  if (dataSource !== 'backend') {
    throw new Error(
      `VITE_DATA_SOURCE must be backend for Vite mode "${mode}"; MSW and Vite synthetic business APIs are prohibited outside isolated tests.`,
    );
  }

  const serverEnvironment = loadEnv(mode, '.', ['DEV_BACKEND_ORIGIN']);
  const backendOrigin = serverEnvironment.DEV_BACKEND_ORIGIN || 'http://127.0.0.1:8080';
  const parsedBackendOrigin = new URL(backendOrigin);
  if (!['http:', 'https:'].includes(parsedBackendOrigin.protocol)) {
    throw new Error('DEV_BACKEND_ORIGIN must use HTTP or HTTPS.');
  }

  return {
    define: {
      'import.meta.env.VITE_DATA_SOURCE': JSON.stringify(dataSource),
    },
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
      // Pre-transform lazy route entry points to avoid the first-navigation dev waterfall.
      warmup: {
        clientFiles: [
          './src/main.tsx',
          './src/app/router.tsx',
          './src/routes/home/FoundationRoute.tsx',
          './src/routes/about/AboutRoute.tsx',
          './src/routes/brands/BrandsRoute.tsx',
          './src/routes/brands/BrandDetailRoute.tsx',
          './src/routes/services/ServicesRoute.tsx',
          './src/routes/contact/ContactRoute.tsx',
          './src/routes/careers/CareersRoute.tsx',
          './src/routes/careers/JobDetailRoute.tsx',
          './src/routes/careers/JobApplicationRoute.tsx',
          './src/routes/legal/LegalRoutes.tsx',
          './src/routes/faq/FaqRoute.tsx',
        ],
      },
      proxy: {
        '/actuator': { target: parsedBackendOrigin.origin },
        '/api': { target: parsedBackendOrigin.origin },
        '/catalog': { target: parsedBackendOrigin.origin },
      },
    },
    test: {
      environment: 'jsdom',
      env: {
        VITE_API_DIAGNOSTICS_ENABLED: 'true',
        VITE_APP_ENV: 'test',
        VITE_DATA_SOURCE: 'backend',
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
