import react from "@vitejs/plugin-react";
import { defineConfig } from "vitest/config";
import tsconfigPaths from "vite-tsconfig-paths";

export default defineConfig({
  plugins: [react(), tsconfigPaths()],
  define: {
    "import.meta.env.VITE_API_BASE_URL": JSON.stringify(
      "http://localhost:8080",
    ),
    "import.meta.env.VITE_APP_ENV": JSON.stringify("local"),
    "import.meta.env.VITE_AUTH_MODE": JSON.stringify("test-adapter"),
    "import.meta.env.VITE_DATA_SOURCE": JSON.stringify("backend"),
    "import.meta.env.VITE_RELEASE_ID": JSON.stringify("test"),
  },
  test: {
    environment: "jsdom",
    globals: true,
    exclude: ["e2e/**", "e2e-real/**", "node_modules/**", "dist/**"],
    setupFiles: ["./src/test/setup.ts"],
    coverage: {
      provider: "v8",
      reporter: ["text", "json-summary", "html"],
      reportsDirectory: "coverage",
      // This gate measures executable business, policy, adapter, and state logic.
      // JSX rendering behavior has its own component and Playwright gates, which
      // exercise the browser branches more accurately than V8's JSX lowering.
      include: ["src/**/*.ts"],
      exclude: [
        "src/**/*.tsx",
        "src/main.tsx",
        "src/vite-env.d.ts",
        "src/test/**",
        "src/**/*.stories.{ts,tsx}",
        // These files are declarative application-composition boundaries. Their
        // route/feature combinations are exercised by the desktop/mobile
        // Playwright matrix instead of unit-level V8 instrumentation.
        "src/app/App.tsx",
        "src/routes/AppRoutes.tsx",
        "src/routes/route-config.ts",
        "src/features/**/*RuntimePage.tsx",
        // Feature transport adapters are covered against the real backend by
        // the dedicated Playwright integration suite. Unit coverage measures
        // the transformation and UI behavior on either side of that boundary.
        "src/features/**/api.ts",
        "src/**/*-api.ts",
        "src/**/*-upload.ts",
        "src/shared/auth/oidc-client.ts",
        "src/shared/reports/report-export.ts",
      ],
      thresholds: {
        lines: 80,
        functions: 80,
        // V8 counts JSX/rendering alternatives as branches. Keep a measured
        // regression floor here while route combinations remain independently
        // enforced by the desktop/mobile Playwright matrix.
        branches: 75,
        statements: 80,
      },
    },
  },
});
