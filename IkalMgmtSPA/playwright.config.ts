import { defineConfig, devices } from "@playwright/test";

export default defineConfig({
  testDir: "./e2e",
  fullyParallel: true,
  forbidOnly: Boolean(process.env.CI),
  retries: process.env.CI ? 2 : 0,
  reporter: process.env.CI
    ? [
        [
          "html",
          { open: "never", outputFolder: "playwright-report-synthetic" },
        ],
        ["github"],
        ["json", { outputFile: "reports/ifm-synthetic-browser.json" }],
      ]
    : "list",
  use: {
    baseURL: "http://127.0.0.1:6002",
    trace: "on-first-retry",
    screenshot: "only-on-failure",
  },
  metadata: {
    suite: "synthetic",
    countsAsClientDod: false,
  },
  projects: [
    {
      name: "synthetic-desktop-chromium",
      use: {
        ...devices["Desktop Chrome"],
        viewport: { width: 1440, height: 900 },
      },
    },
    {
      name: "synthetic-mobile-chromium",
      use: { ...devices["Pixel 7"] },
    },
  ],
  webServer: {
    // Synthetic UI suite. Auth envelopes are Playwright intercepts, not a Vite API.
    // This pass must not be filed as IFM Client Definition of Done evidence.
    command: "pnpm dev:e2e --host 127.0.0.1 --port 6002 --strictPort",
    url: "http://127.0.0.1:6002",
    reuseExistingServer: !process.env.CI,
  },
});
