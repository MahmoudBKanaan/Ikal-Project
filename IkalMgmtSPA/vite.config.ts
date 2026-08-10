import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";
import tsconfigPaths from "vite-tsconfig-paths";

export default defineConfig(({ mode }) => ({
  define:
    mode === "e2e"
      ? {
          "import.meta.env.VITE_APP_ENV": JSON.stringify("local"),
          "import.meta.env.VITE_API_BASE_URL": JSON.stringify(
            "http://localhost:8080",
          ),
          "import.meta.env.VITE_AUTH_MODE": JSON.stringify("local-cookie"),
          "import.meta.env.VITE_DATA_SOURCE": JSON.stringify("backend"),
          "import.meta.env.VITE_RELEASE_ID": JSON.stringify("e2e"),
        }
      : {},
  plugins: [react(), tsconfigPaths()],
  preview: {
    host: "127.0.0.1",
    port: 6002,
    strictPort: true,
  },
  server: {
    host: "127.0.0.1",
    port: 6002,
    strictPort: true,
  },
  build: {
    // Production source maps require an access-controlled, explicitly approved
    // error-monitoring upload path. Do not publish them with static assets.
    sourcemap: mode !== "production",
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (!id.includes("node_modules")) return undefined;
          if (id.includes("react-dom") || id.includes("/react/")) {
            return "vendor-react";
          }
          if (id.includes("@tanstack")) return "vendor-query";
          if (id.includes("zustand")) return "vendor-state";
          return "vendor";
        },
      },
    },
  },
}));
