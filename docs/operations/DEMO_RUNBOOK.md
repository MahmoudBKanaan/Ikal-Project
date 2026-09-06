# Low-memory demonstration profile

The `demo` profile uses the real backend, permissions, business services and database.
It is a separate, synthetic-data environment, not a production deployment. Never put
real customer, employee, financial or credential data into it. Do not publish its ports
to the Internet: its documented credentials and local token key are intentionally public.

## Start and sign in

Prerequisites: Docker Desktop running Linux containers, JDK 21, Node.js >=22.12,
and pnpm for the management app. Initial builds need Internet access for dependencies
and images. Runtime does not require Keycloak, Metro, Vite, Maven or a simulator.

From the repository root in PowerShell:

```powershell
# Set JAVA_HOME to your installed JDK 21, if necessary.
.\scripts\demo\Start-IkalDemo.ps1

# Subsequent starts with the existing built images:
.\scripts\demo\Start-IkalDemo.ps1 -SkipBuild
```

| Surface | Address | Login | Password |
| --- | --- | --- | --- |
| Management SPA | http://127.0.0.1:6102 | manager@demo.ikal.test | IkalDemo!2026 |
| Public website | http://127.0.0.1:6101 | Not required | — |
| Luqma customer API | http://127.0.0.1:8180 | customer@demo.ikal.test | LuqmaDemo!2026 |

The management account uses the existing local password endpoint and a real HttpOnly
server session, with CSRF protection for writes. It has explicit operational permissions
and scopes, but no simulator permission. Luqma uses the existing signed `Local` mobile
access/refresh-token mechanism, with normal customer ownership checks. No browser
token is synthesized or stored in localStorage. OIDC Bearer tokens are rejected in demo.

Startup builds separate `target-demo` / `dist-demo` artifacts, starts only the `ikal-demo`
Compose project, waits for health, seeds data once, and runs a smoke test. Normal restarts
preserve edits, changed passwords and new orders. Other local/dev containers are neither
started nor stopped. They will still consume RAM if you leave them running separately.
After changing the supplied passwords, add `-SkipSmokeTest` on startup; the default
smoke test intentionally checks the initial documented credentials.

## Runtime footprint

| Container | Purpose | Memory ceiling |
| --- | --- | --- |
| Backend | All existing domain services, local authentication | 1,024 MiB; Java heap 512 MiB |
| PostgreSQL | Durable domain data | 256 MiB |
| Redis | Required login throttling/rate limits and cache | 64 MiB; data 32 MiB |
| MinIO | Real private uploads/downloads and generated exports | 256 MiB |
| Nginx | Both prebuilt SPAs and same-origin API proxy | 48 MiB |

There are **five** runtime containers: no Keycloak, simulator containers, SMTP catcher,
dev web servers or monitoring stack. Database and Redis ports are not published;
the MinIO console is not published. All published ports bind to loopback by default.
The backend has six database connections, two active processors and a small thread pool.

An initial idle run measured about **855 MiB** across the five containers. This excludes
Docker Desktop/WSL overhead, the browser and the Android app. Memory varies with use;
the combined container ceilings are approximately 1.61 GiB. Compilation requires more
memory than runtime. Measure your own run with `docker stats --no-stream`.
This is sized for a small presenter-led demo, not concurrency/load testing. The demo
APK builder targets the application only and limits Gradle and Metro to two workers.

## Demonstration walkthrough and data

Data reuses the repository's current portfolio and real Luqma catalogue, then adds
demo-only identities and operational aggregates. It is guarded to `ikal_ops_demo`;
it never uses a Flyway migration to insert demo users into another environment.

- Public: bilingual portfolio pages, four active brands, published menus, brand heroes,
  legal content, hiring posts and form examples.
- Luqma: 73 published catalogue items with images/configuration, ten offers, an active
  outlet and kitchen routing, existing customer order history, saved addresses,
  750 opening reward points, SAR 100 opening wallet credit and an in-app notification.
  Open Home/Menu, configure an item, request a quote and place a **cash pickup** order.
- Management: scoped dashboards, customers and order boards; twelve customer records,
  eleven employees including three couriers, applications, complaints and HR records.
- HR/payroll: salary profiles, a current-month draft payroll run, a day shift,
  completed previous-day attendance records and two draft onboarding cases.
- Stock/purchasing: product-backed inventory, an outlet store with opening stock,
  a supplier and an editable purchase order with a priced line.
- Accounting: an open period, four accounts and a balanced posted sample sales journal.
- Files: the sample employment attachment is actual trusted text in private storage,
  downloadable through the ordinary permission-checked, audited signed-URL flow.

The initial order history includes base operational fixtures as well as Luqma-specific
orders in several states. Business dates are anchored to first seeding; they are not
rewritten on every launch. The demo manager can edit real records, so counts will change.

## Luqma Android demo

Build a release APK with its JavaScript bundled; no Metro process is needed. It uses
the separate package `com.ikal.luqma.demo`, URL scheme `luqma-demo`, and output
`Lugma/Luqma-Demo.apk`, leaving the usual `Luqma.apk` untouched. Android SDK/build
tools are required, as in the existing APK build script. iOS configuration also has a
separate demo bundle identifier; building iOS requires macOS/Xcode.

For a USB-connected Android phone:

```powershell
.\scripts\demo\Build-LuqmaDemo.ps1 -ApiUrl http://127.0.0.1:8180 -SkipInstall
adb reverse tcp:8180 tcp:8180
adb reverse tcp:10100 tcp:10100
adb install -r .\Lugma\Luqma-Demo.apk
```

`-SkipInstall` skips **npm dependency installation**, not APK installation. Omit it
on the first build if dependencies are missing. The wrapper never installs onto a phone
automatically. Open **Luqma Demo** on the device and use the customer account above.
Reapply `adb reverse` after reconnecting the phone. The second reversal supports
private storage URLs; ordinary catalogue images come through the backend API.

For Wi-Fi, use the computer's private LAN IPv4 address, for example:

```powershell
.\scripts\demo\Start-IkalDemo.ps1 -SkipBuild -LanAddress 192.168.1.20
.\scripts\demo\Build-LuqmaDemo.ps1 -ApiUrl http://192.168.1.20:8180 -SkipInstall
```

Use your actual address, not the example. Phone and computer must share a trusted LAN;
permit the selected ports in your firewall only on that private network. The start script
also changes allowed origins and signed-storage URLs. Use the same LAN option on later
starts; the frontend API URL is same-origin and does not require rebuilding the web apps.
The APK embeds its API URL, so rebuild it when that address changes.

## Deliberate boundaries

- No real card payment, email, SMS, push delivery, external tax submission or delivery
  platform simulator. Demonstrate cash pickup and in-app records; external operations
  must not be described as successfully delivered. The tax simulator UI is not enabled.
- No pretend malware scanner: arbitrary uploaded files remain pending/unusable without
  a scanner. The bundled trusted attachment and backend-generated artifacts work;
  new profile-photo/CV/hero publication needs the normal scanning dependency.
- Password-reset delivery, OTP delivery and management-account provisioning are not
  demo entry flows. Use the supplied credentials. Public CAPTCHA is disabled only here.
- Payroll maker/checker rules remain intact. The single manager cannot approve a run
  they prepared; demo does not grant a self-approval bypass.
- Existing customer order creation does not deduplicate repeated requests by
  `externalOrderId` or an `Idempotency-Key` header. After an ambiguous purchase result,
  inspect order history instead of blindly resubmitting. This pre-existing limitation
  is not changed by the demo profile.

These are deliberate demonstration limits, not claims of full provider integration or
production readiness. Development and production authentication defaults remain OIDC.
The Spring `demo` profile must run alone, never combined with `dev`, `local` or production.

## Stop, inspect, test and reset

```powershell
.\scripts\demo\Test-IkalDemo.ps1
$env:DEMO_BROWSER_CHANNEL = 'msedge' # or use an installed Playwright Chromium
node .\scripts\demo\verify-demo.mjs
.\scripts\demo\Stop-IkalDemo.ps1
docker compose -p ikal-demo -f compose.demo.yml logs --tail 100 backend
```

The extended test verifies English/Arabic browser login/reload, operational API reads,
private download, CSRF rejection, logout, customer authorization isolation, quote and
cash order creation. It creates one real synthetic order each time.

Stopping preserves both demo volumes. To **permanently discard all demo edits** and
return to the initial dataset, explicitly run the following from this repository only:

```powershell
docker compose -p ikal-demo -f compose.demo.yml down --volumes
.\scripts\demo\Start-IkalDemo.ps1 -SkipBuild
```

Only the `ikal-demo` database/object volumes are removed. There is no backup or automatic
undo; the supplied fixture data can be regenerated, but your added demo records cannot.
Do not run dev seeding scripts manually against a completed demo; use this explicit reset.

## Verification record — 2026-09-06

- Fresh database: all 261 Flyway migrations and all demo seed stages completed.
- Both local logins, management English/Arabic login/reload/logout, operational reads,
  private attachment download, CSRF rejection, customer permission isolation,
  Local-token refresh, server quote and cash order creation passed against Docker.
- A normal restart preserved all 26 orders present at that check. A later browser test
  created another synthetic order. All eleven employees resolve to an active legal entity.
- Management and public demo builds/type checks passed; mobile type checking passed.
  Targeted tests passed: 21 management, 8 mobile and 6 backend authentication tests.
  The corrected login test was rerun (7 tests passed). This is not a full repository test run.
- The management generated API boundary was regenerated and its verification passed.
- Android release APK built successfully (38.38 MiB, arm64-v8a), with package
  `com.ikal.luqma.demo`, embedded `demo` environment and API `http://127.0.0.1:8180`.
  Its JavaScript bundle is present. APK SHA-256:
  `0eea9a10b18942e262b186113f386ee09ba766019785501862c9df67409d73b1`.
  Device installation/UI testing and an iOS build were not performed.
