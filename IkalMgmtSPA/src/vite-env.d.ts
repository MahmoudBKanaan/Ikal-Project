/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_API_BASE_URL: string;
  readonly VITE_APP_ENV: "local" | "development" | "staging" | "production";
  readonly VITE_RELEASE_ID: string;
  readonly VITE_ENABLE_API_MOCKS?: "true" | "false";
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
