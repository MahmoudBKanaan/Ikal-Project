import react from "@vitejs/plugin-react";
import { defineConfig, type Plugin, type ViteDevServer } from "vite";
import tsconfigPaths from "vite-tsconfig-paths";

const e2eMeta = {
  requestId: "e2e-request",
  timestamp: "2030-01-01T00:00:00Z",
  locale: "en",
  direction: "LTR",
};

const e2eSuccess = (data: unknown) => ({
  success: true,
  data,
  error: null,
  meta: e2eMeta,
});

const e2eFailure = (status: number) => ({
  status,
  body: {
    success: false,
    data: null,
    error: {
      code: "SAFE_FAILURE",
      message: "Safe failure",
      messageAr: null,
      details: [],
      fieldErrors: [],
    },
    meta: e2eMeta,
  },
});

function e2eApiPlugin(): Plugin {
  return {
    name: "ikal-e2e-api",
    configureServer(server: ViteDevServer) {
      server.middlewares.use((request, response, next) => {
        if (!request.url?.startsWith("/api/v1/auth/")) {
          next();
          return;
        }
        void (async () => {
          let raw = "";
          for await (const chunk of request) raw += String(chunk);
          const body =
            raw.length === 0
              ? {}
              : (JSON.parse(raw) as Record<string, unknown>);
          let status = 200;
          let data: unknown;
          if (request.url === "/api/v1/auth/login") {
            const failures: Record<string, number> = {
              "denied@example.invalid": 403,
              "expired@example.invalid": 401,
              "failure@example.invalid": 500,
            };
            status = failures[String(body.email)] ?? 200;
            data = {
              userId: "synthetic-user",
              ikalCompanyId: "synthetic-company",
              userType: "INTERNAL",
              mfaRequired: false,
              passwordResetRequired: false,
            };
          } else if (request.url === "/api/v1/auth/session") {
            data = {
              userId: "synthetic-user",
              ikalCompanyId: "synthetic-company",
              userType: "INTERNAL",
              status: "ACTIVE",
              mfaEnabled: true,
              effectivePermissions: [],
              resolvedScopes: [],
            };
          } else if (request.url === "/api/v1/auth/password-reset/request") {
            const failures: Record<string, number> = {
              "denied-reset@example.invalid": 403,
              "expired-reset@example.invalid": 401,
              "failure-reset@example.invalid": 500,
            };
            status = failures[String(body.email)] ?? 200;
            data = { accepted: true };
          } else if (request.url === "/api/v1/auth/password-reset/confirm") {
            data = { confirmed: true };
          } else if (request.url === "/api/v1/auth/otp/whatsapp/request") {
            const failures: Record<string, number> = {
              "+966500000001": 403,
              "+966500000002": 401,
              "+966500000003": 500,
            };
            status = failures[String(body.phone)] ?? 200;
            data = {
              verificationId: "00000000-0000-4000-8000-000000000003",
              expiresAt: "2030-01-01T12:00:00Z",
            };
          } else if (request.url === "/api/v1/auth/otp/whatsapp/verify") {
            data = {
              userId: "customer-user",
              customerId: "customer",
              ikalCompanyId: "company",
              passwordResetRequired: false,
            };
          } else {
            next();
            return;
          }
          response.statusCode = status;
          response.setHeader("Content-Type", "application/json");
          response.end(
            JSON.stringify(
              status === 200 ? e2eSuccess(data) : e2eFailure(status).body,
            ),
          );
        })().catch(next);
      });
    },
  };
}

export default defineConfig(({ mode }) => ({
  define:
    mode === "e2e"
      ? {
          "import.meta.env.VITE_APP_ENV": JSON.stringify("local"),
          "import.meta.env.VITE_API_BASE_URL": JSON.stringify(
            "http://127.0.0.1:6002",
          ),
          "import.meta.env.VITE_AUTH_MODE": JSON.stringify("disabled"),
          "import.meta.env.VITE_DATA_SOURCE": JSON.stringify("backend"),
          "import.meta.env.VITE_RELEASE_ID": JSON.stringify("e2e"),
        }
      : {},
  plugins: [
    react(),
    tsconfigPaths(),
    ...(mode === "e2e" ? [e2eApiPlugin()] : []),
  ],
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
