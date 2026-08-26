/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_API_BASE_URL: string;
  readonly VITE_APP_ENV: "local" | "development" | "staging" | "production";
  readonly VITE_AUTH_MODE: "oidc" | "test-adapter";
  readonly VITE_DATA_SOURCE: "backend";
  readonly VITE_RELEASE_ID: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
