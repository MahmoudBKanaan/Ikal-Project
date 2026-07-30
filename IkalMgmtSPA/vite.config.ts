import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";
import tsconfigPaths from "vite-tsconfig-paths";

export default defineConfig(({ mode }) => ({
  // The MSW service worker is a local-development asset and is never copied to
  // staging or production builds.
  publicDir: mode === "devlocal" ? "public" : false,
  plugins: [react(), tsconfigPaths()],
  build: {
    sourcemap: true,
  },
}));
