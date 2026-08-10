# Public SPA backend connectivity

## Default development mode

The browser uses the Vite origin `http://127.0.0.1:6001`. `VITE_API_BASE_URL=/`
represents same-origin transport, and Vite proxies `/api/**` and `/actuator/**` to the
Dev backend at `http://127.0.0.1:8080`. The browser-visible API path remains the real
`/api/v1/public/**` path; no prefix is rewritten or hidden.

The proxy target is server-only and is not bundled. A workstation may override it for
one command without creating a client variable:

```powershell
$env:DEV_BACKEND_ORIGIN='http://127.0.0.1:18080'
npm run dev
```

## Direct-origin diagnostic mode

Direct backend origins are not the normal Dev path. If temporarily selected through a
workstation-only `VITE_API_BASE_URL`, verify both intended local SPA origins first:

```powershell
npm run cors:verify:local
```

The backend Dev environment records `http://localhost:6001` and
`http://127.0.0.1:6001` in `CORS_ALLOWED_ORIGINS`. The verification script proves the
running backend behavior rather than relying only on that configuration text.

## Environment-file rule

`.env.example` contains only non-secret, browser-public configuration. `.env.local` is
the workstation override and is excluded by the workspace `.gitignore` rules. Never put
provider verification secrets, backend credentials, storage credentials, management
tokens, scanner credentials, or private keys in either SPA environment file.

## Management SPA (IFM) — only when publishing (U-001–U-002)

The Management SPA is optional for Public SPA route development. Start it on port **6002**
only to exercise content/brand/job publication. Use IFM `VITE_AUTH_MODE=local-cookie` and
backend `LOCAL_PASSWORD` (`admin@ikal.test`); do not copy those credentials into Public SPA
config or weaken anonymous public access. Full procedure:
`IFM_PUBLIC_SPA_PUBLISH_OPERATIONS.md`.

After publish, confirm anonymous public GETs with:

```powershell
npm run ifm:verify:public-reads:local
```

After legal/FAQ publish (U-007) and draft isolation checks (U-008):

```powershell
npm run ifm:verify:legal-faq:local
npm run ifm:verify:draft-isolation:local -- -DraftMarker "DRAFT-ONLY-U008"
```
