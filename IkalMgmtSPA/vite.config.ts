import react from "@vitejs/plugin-react";
import { defineConfig, loadEnv, type Plugin } from "vite";
import tsconfigPaths from "vite-tsconfig-paths";

const forbiddenRuntimeMockPluginNames = new Set([
  "ikal-e2e-api",
  "msw",
  "vite-plugin-msw",
  "vite-plugin-mock",
]);

function readBackendDataSource(mode: string, envDir: string): "backend" {
  const env = loadEnv(mode, envDir, "VITE_");
  const configured = env.VITE_DATA_SOURCE;
  const dataSource =
    configured === undefined || configured === "" ? "backend" : configured;
  if (dataSource !== "backend") {
    throw new Error(
      `VITE_DATA_SOURCE must be backend for Vite mode "${mode}"; MSW and Vite synthetic business APIs are prohibited outside isolated tests.`,
    );
  }
  return "backend";
}

function rejectRuntimeMockApi(): Plugin {
  return {
    name: "ikal-reject-runtime-mock-api",
    configResolved(config) {
      for (const plugin of config.plugins) {
        const name = plugin.name;
        if (forbiddenRuntimeMockPluginNames.has(name)) {
          throw new Error(
            `Vite plugin "${name}" starts a synthetic business API and is prohibited in application startup paths.`,
          );
        }
      }
    },
  };
}

export function packageNameFromModuleId(id: string): string | undefined {
  const normalized = id.replaceAll("\\", "/");
  const marker = "/node_modules/";
  const markerIndex = normalized.lastIndexOf(marker);
  if (markerIndex < 0) return undefined;
  const packagePath = normalized.slice(markerIndex + marker.length);
  const [first, second] = packagePath.split("/");
  return first?.startsWith("@") ? `${first}/${second ?? ""}` : first;
}

export default defineConfig(({ mode }) => {
  const dataSource = readBackendDataSource(mode, process.cwd());

  return {
    define: {
      "import.meta.env.VITE_DATA_SOURCE": JSON.stringify(dataSource),
      ...(mode === "e2e"
        ? {
            "import.meta.env.VITE_APP_ENV": JSON.stringify("local"),
            "import.meta.env.VITE_API_BASE_URL": JSON.stringify(
              "http://127.0.0.1:8080",
            ),
            "import.meta.env.VITE_AUTH_MODE": JSON.stringify("test-adapter"),
            "import.meta.env.VITE_RELEASE_ID": JSON.stringify("e2e"),
          }
        : {}),
    },
    plugins: [react(), tsconfigPaths(), rejectRuntimeMockApi()],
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
      // The manifest is CI evidence that every route-level dynamic import stayed
      // split after Rollup optimization. scripts/check-bundle-size.mjs consumes it.
      manifest: true,
      // Production source maps require an access-controlled, explicitly approved
      // error-monitoring upload path. Do not publish them with static assets.
      sourcemap: mode !== "production",
      rollupOptions: {
        output: {
          onlyExplicitManualChunks: true,
          manualChunks(id) {
            const packageName = packageNameFromModuleId(id);
            if (packageName === undefined) return undefined;
            if (packageName === "react-dom" || packageName === "scheduler") {
              return "vendor-react-dom";
            }
            if (packageName === "react") return "vendor-react";
            if (packageName.startsWith("@tanstack/")) return "vendor-query";
            if (packageName === "zustand") return "vendor-state";
            return "vendor";
          },
        },
      },
    },
  };
});
