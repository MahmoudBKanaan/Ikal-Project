import { defineConfig, devices } from "@playwright/test";

export default defineConfig({
  testDir: "./e2e-real",
  fullyParallel: false,
  workers: 1,
  retries: 0,
  reporter: [
    ["list"],
    ["html", { open: "never", outputFolder: "playwright-report-real" }],
    ["json", { outputFile: "reports/ifm-real-backend-e2e.json" }],
  ],
  metadata: {
    suite: "real-backend",
    countsAsClientDod: true,
    syntheticRoutesAllowed: false,
    requiredServices: [
      "backend",
      "postgresql",
      "redis",
      "keycloak",
      "minio",
      "clamav",
      "message",
      "payment",
      "captcha",
    ],
  },
  timeout: 45_000,
  expect: { timeout: 15_000 },
  use: {
    baseURL: process.env.IKAL_IFM_BASE_URL ?? "http://localhost:6002",
    trace: "retain-on-failure",
    screenshot: "only-on-failure",
  },
  projects: [
    {
      name: "real-backend-chromium",
      use: { ...devices["Desktop Chrome"] },
    },
  ],
  webServer: {
    command: "pnpm dev:local --host 127.0.0.1 --port 6002 --strictPort",
    url: "http://localhost:6002",
    reuseExistingServer: true,
    timeout: 120_000,
    env: {
      VITE_API_BASE_URL:
        process.env.IKAL_BACKEND_BASE_URL ?? "http://localhost:8080",
      VITE_APP_ENV: "local",
      VITE_AUTH_MODE: "oidc",
      VITE_DATA_SOURCE: "backend",
      VITE_RELEASE_ID: "real-backend-e2e",
    },
  },
});
