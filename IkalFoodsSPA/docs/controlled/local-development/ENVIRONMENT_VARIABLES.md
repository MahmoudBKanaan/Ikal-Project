# Environment variable inventory (Y-002)

- Record ID: OPS-Y-002
- Status: Documented
- Scope: Local / development configuration for Public SPA + supporting backend/IFM
- Rule: **Public SPA browser env must never hold secrets.** Backend `.env.dev` holds **fake development-only** credentials that are still treated as non-production and never committed with real production values.

## Classification legend

| Class | Meaning | May ship in browser bundle? | Commit? |
|---|---|---|---|
| **Public** | Safe if observed by end users; product/config only | Yes (Vite `VITE_*`) | Templates only (`.env.example`) |
| **Development-only** | Fake/local stack config; not for production hosts | No (server/process) | Example templates only; real `.env.dev` ignored |
| **Secret** | Authenticates or decrypts; production credentials, private keys, real provider tokens | **Never** | **Never** |

Development-only passwords in `.env.dev.example` are **conspicuously fake** for local Compose. They are not “public,” but they are also not production secrets. Do not reuse them outside the local stack.

---

## 1. Public SPA (`IkalFoodsSPA`)

**Files:** `.env.example` (committed) → copy to `.env.local` (ignored).  
**Loader:** Vite `import.meta.env` → `src/shared/config/runtime-config.ts`.

| Variable | Class | Required | Default / example | Purpose |
|---|---|---|---|---|
| `VITE_APP_ENV` | Public | Yes | `local` | Environment label: `local` \| `development` \| `test` \| `staging` \| `production` |
| `VITE_API_BASE_URL` | Public | Yes | `/` | API base; `/` = same-origin + Vite proxy (recommended local) |
| `VITE_DATA_SOURCE` | Public | Yes | `backend` | Mandatory. Must be `backend`. MSW/Vite synthetic business APIs are prohibited outside isolated tests. |
| `VITE_PUBLIC_ASSET_ORIGIN` | Public | No | empty | Optional CDN/public asset origin |
| `VITE_API_DIAGNOSTICS_ENABLED` | Public | No | `true` in example | Local diagnostics panel; forced off when `VITE_APP_ENV=production` |
| `VITE_COOKIE_CONSENT_ENABLED` | Public | No | `false` | Enables cookie route/banner when true |
| `VITE_CAPTCHA_SITE_KEY` | Public* | No | empty | Browser site key only (not secret). Empty + local env → **DEV CAPTCHA** mode |

\*Site keys are designed to be public in the page; **verification secrets never belong in the SPA.**

### Server-only (not bundled — Vite config)

| Variable | Class | Required | Purpose |
|---|---|---|---|
| `DEV_BACKEND_ORIGIN` | Development-only | No | Proxy target for `/api` and `/actuator` (default `http://127.0.0.1:8080`). Set in shell when starting Vite; not a `VITE_` key. |

```powershell
$env:DEV_BACKEND_ORIGIN = 'http://127.0.0.1:8080'
npm run dev
```

### Forbidden in Public SPA env

| Must not appear | Why |
|---|---|
| DB passwords, Redis passwords | Backend-only |
| `OBJECT_STORAGE_*` keys | Backend/signing only |
| `LOCAL_PASSWORD`, session cookies, JWT private material | IFM/backend auth |
| CAPTCHA **secret** keys, Turnstile secret | Server verification only |
| Management API tokens | Public SPA is anonymous |

---

## 2. Backend host-run + Compose (`backend/.env.dev`)

**Files:** `.env.dev.example` → `.env.dev` (ignored). Loaded by `Start-PublicSpaDevBackend.ps1` and Compose `--env-file`.

### Core process

| Variable | Class | Purpose |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Development-only | Must be `dev` for Public SPA local stack |
| `SERVER_PORT` | Development-only | Default `8080` |

### Database

| Variable | Class | Purpose |
|---|---|---|
| `DB_HOST` | Development-only | Default `localhost` |
| `DB_PORT` | Development-only | Default `5433` (host map) |
| `DB_NAME` | Development-only | `ikal_ops_dev` |
| `DB_USER` | Development-only | Fake local user |
| `DB_PASSWORD` | Development-only\* | Fake local password in example |

### Redis

| Variable | Class | Purpose |
|---|---|---|
| `REDIS_HOST` | Development-only | Default `localhost` |
| `REDIS_PORT` | Development-only | Default `6380` |

### CORS / SPA origins

| Variable | Class | Purpose |
|---|---|---|
| `CORS_ALLOWED_ORIGINS` | Development-only | Must include Public SPA and IFM origins (`6001`, `6002`, localhost + 127.0.0.1) |

### OIDC (dev profile placeholders)

| Variable | Class | Purpose |
|---|---|---|
| `OIDC_ISSUER_URI` | Development-only | Dev issuer placeholder; local IFM often uses cookie auth instead |
| `OIDC_JWK_SET_URI` | Development-only | Dev JWKS placeholder |
| `OIDC_AUDIENCE` | Development-only | Dev audience |
| `MFA_EXEMPT_EMAILS` | Development-only | e.g. `admin@ikal.test` for local drills |

### Object storage (MinIO)

| Variable | Class | Purpose |
|---|---|---|
| `OBJECT_STORAGE_ENABLED` | Development-only | Enable adapter |
| `OBJECT_STORAGE_DIRECT_UPLOAD_ENABLED` | Development-only | Browser PUT grants |
| `OBJECT_STORAGE_ENDPOINT` | Development-only | Browser-facing signing origin (`http://localhost:10000`) |
| `OBJECT_STORAGE_INTERNAL_ENDPOINT` | Development-only | Backend metadata path |
| `OBJECT_STORAGE_REGION` | Development-only | `local` |
| `OBJECT_STORAGE_BUCKET` | Development-only | `ikal-dev` |
| `OBJECT_STORAGE_ACCESS_KEY` | Development-only\* | Fake MinIO access key |
| `OBJECT_STORAGE_SECRET_KEY` | Development-only\* | Fake MinIO secret |
| `OBJECT_STORAGE_API_PORT` / `CONSOLE_PORT` | Development-only | Compose host ports |
| `OBJECT_STORAGE_CORS_ALLOWED_ORIGINS` | Development-only | SPA origins for PUT |
| `OBJECT_STORAGE_SIGNED_UPLOAD_TTL` | Development-only | e.g. `PT5M` |
| `OBJECT_STORAGE_SIGNED_DOWNLOAD_TTL` | Development-only | e.g. `PT2M` |

### Scanner / CAPTCHA / rate limits

| Variable | Class | Purpose |
|---|---|---|
| `DEV_SCANNER_ENABLED` | Development-only | In-process scanner (no external secret) |
| `DEV_SCANNER_DEFAULT_OUTCOME` | Development-only | `AUTO` \| `CLEAN` \| `PENDING` \| `REJECTED` \| `FAILURE` |
| `PUBLIC_FORM_CAPTCHA_ENABLED` | Development-only | Default `false`; `true` without provider → fail closed (V-005) |
| `CONTACT_FORM_RATE_LIMIT_*` | Development-only | Optional V-006 drills |
| `JOB_APPLICATION_RATE_LIMIT_*` | Development-only | Optional V-006 drills |
| `APPLICANT_CV_UPLOAD_RATE_LIMIT_*` | Development-only | Optional V-006 drills |

\*Treat development-only keys as **non-production secrets**: do not paste into Public SPA, chats, or production systems; rotate only if leaked beyond the local machine if policy requires.

### Containerized backend variant

See `backend/.env.dev.container.example` — same classes; hostnames become Compose DNS (`postgres`, `redis`, `object-storage`) while browser signed URLs use `localhost:10000`.

---

## 3. Management SPA / IFM (`IkalMgmtSPA`)

**Files:** `.env.example`, `.env.devlocal`, profile-specific env files. All browser keys are `VITE_*` (**public**).

| Variable | Class | Purpose |
|---|---|---|
| `VITE_APP_ENV` | Public | `local` / `development` / … |
| `VITE_API_BASE_URL` | Public | Usually `http://localhost:8080` (direct to backend) |
| `VITE_AUTH_MODE` | Public | Local: `local-cookie` |
| `VITE_DATA_SOURCE` | Public | `backend` |
| `VITE_RELEASE_ID` | Public | Label for builds |

**Not in IFM env files (secret / server):**

| Value | Class | Where it lives |
|---|---|---|
| Seeded admin password / `LOCAL_PASSWORD` identity | Development-only secret | Backend seed + operator docs; typed at login UI only |
| Session cookies | Secret (session) | Browser cookie jar after login — never in Public SPA |

---

## 4. Quick safety checklist

| Check | Pass |
|---|---|
| Public SPA `.env.local` has only `VITE_*` (+ no passwords) | ✓ |
| Backend `.env.dev` is gitignored | ✓ |
| No production connection strings | ✓ |
| CAPTCHA **secret** not in any SPA repo file | ✓ |
| MinIO keys only in backend env / Compose | ✓ |
| IFM credentials not copied into `IkalFoodsSPA` | ✓ |

---

## 5. Related

- Templates: `IkalFoodsSPA/.env.example`, `backend/.env.dev.example`, `IkalMgmtSPA/.env.example`
- Connectivity: `SPA_BACKEND_CONNECTIVITY.md`
- Setup: `LOCAL_SETUP_GUIDE.md` (Y-001)
