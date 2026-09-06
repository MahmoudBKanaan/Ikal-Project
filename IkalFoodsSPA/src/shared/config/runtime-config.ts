import { z } from 'zod';

const publicUrl = z
  .string()
  .trim()
  .refine((value) => {
    if (value.startsWith('/')) return true;
    try {
      const url = new URL(value);
      return ['http:', 'https:'].includes(url.protocol) && !url.username && !url.password;
    } catch {
      return false;
    }
  }, 'must be a public HTTP(S) URL or a root-relative path');

const optionalPublicOrigin = z
  .string()
  .trim()
  .refine(
    (value) => value === '' || publicUrl.safeParse(value).success,
    'must be empty or a public URL',
  )
  .transform((value) => (value === '' ? undefined : value.replace(/\/$/, '')));

const optionalPublicValue = z
  .string()
  .trim()
  .transform((value) => (value === '' ? undefined : value));

const environmentSchema = z.object({
  VITE_API_DIAGNOSTICS_ENABLED: z.enum(['true', 'false']).default('false'),
  VITE_API_BASE_URL: publicUrl.default('/'),
  VITE_APP_ENV: z.enum(['local', 'development', 'demo', 'test', 'staging', 'production']).default('local'),
  VITE_CAPTCHA_SITE_KEY: optionalPublicValue.default(''),
  VITE_COOKIE_CONSENT_ENABLED: z.enum(['true', 'false']).default('false'),
  VITE_DATA_SOURCE: z.literal('backend'),
  VITE_PUBLIC_ASSET_ORIGIN: optionalPublicOrigin.default(''),
});

export type RuntimeConfig = Readonly<{
  apiBaseUrl: string;
  apiDiagnosticsEnabled: boolean;
  appEnvironment: z.infer<typeof environmentSchema>['VITE_APP_ENV'];
  captchaSiteKey: string | undefined;
  cookieConsentEnabled: boolean;
  dataSource: 'backend';
  isDevelopment: boolean;
  publicAssetOrigin: string | undefined;
}>;

export function parseRuntimeConfig(source: Record<string, unknown>): RuntimeConfig {
  const result = environmentSchema.safeParse(source);
  if (!result.success) {
    const fields = [...new Set(result.error.issues.map((issue) => issue.path.join('.')))].join(
      ', ',
    );
    throw new Error(`Invalid public runtime configuration fields: ${fields}`);
  }

  const environment = result.data;
  return Object.freeze({
    apiBaseUrl:
      environment.VITE_API_BASE_URL === '/' ? '' : environment.VITE_API_BASE_URL.replace(/\/$/, ''),
    apiDiagnosticsEnabled:
      environment.VITE_API_DIAGNOSTICS_ENABLED === 'true' &&
      environment.VITE_APP_ENV !== 'production',
    appEnvironment: environment.VITE_APP_ENV,
    captchaSiteKey: environment.VITE_CAPTCHA_SITE_KEY || undefined,
    cookieConsentEnabled: environment.VITE_COOKIE_CONSENT_ENABLED === 'true',
    dataSource: environment.VITE_DATA_SOURCE,
    isDevelopment: ['local', 'development', 'test'].includes(environment.VITE_APP_ENV),
    publicAssetOrigin: environment.VITE_PUBLIC_ASSET_ORIGIN || undefined,
  });
}

export const runtimeConfig = parseRuntimeConfig(import.meta.env);
