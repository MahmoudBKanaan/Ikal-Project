/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_API_DIAGNOSTICS_ENABLED?: string;
  readonly VITE_API_BASE_URL?: string;
  readonly VITE_APP_ENV?: string;
  readonly VITE_CAPTCHA_SITE_KEY?: string;
  readonly VITE_COOKIE_CONSENT_ENABLED?: string;
  readonly VITE_DATA_SOURCE?: string;
  readonly VITE_PUBLIC_ASSET_ORIGIN?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
