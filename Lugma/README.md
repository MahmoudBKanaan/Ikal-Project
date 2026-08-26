# Luqma Mobile App

Expo/React Native app for Luqma customer ordering. The approved entry, authentication, location, catalog, expanded filters, item customization, ratings, cart, checkout, payment-result, order-detail, profile, settings/support, order-history, rewards, and legal designs through design screen 25 are implemented.

## Start

```powershell
Copy-Item .env.example .env.local
npm install
npm run api:generate
npm run start:debug
```

With Metro running in that terminal, build or launch Android from a second terminal:

```powershell
npm run android
```

The entry flow loads the Luqma brand from the real backend, handles offline/server failures with retry, persists Arabic/English choice, supports RTL/LTR, and records onboarding completion. Run its live-backend contract check with `npm run integration:entry:local` while the backend is available.

The authentication screens call the implemented backend routes for customer registration, email/password login, WhatsApp OTP login, and enumeration-safe email password reset. Run `npm run integration:auth:local` against the local backend. The current backend returns customer identity data but does not yet issue the mobile access/refresh credential pair required for authenticated customer APIs. Google and Apple buttons therefore report missing provider configuration instead of simulating authentication; native provider client IDs, token acquisition, and a backend mobile-session exchange must be supplied before those paths can establish a customer session.

The home and menu screens read the live public menu and each item-detail price record. Run `npm run integration:catalog:local` to verify that integration. The current backend does not publish the KB-defined public outlet list, outlet coordinates, nearest-outlet/serviceability operation, or a composed home projection. Until those contracts are exposed, the location screen can request the device location and let the customer select only outlet IDs proven by active server price records, but it deliberately does not invent branch names, distances, or delivery eligibility.

Item customization uses only specifications and modifiers returned by item detail. Cart persistence contains selections and quantities, never trusted prices or totals. Checkout reads authenticated customer addresses/profile, obtains authoritative totals from `POST /api/v1/customer/quotes`, and submits only order inputs with one stable idempotency key. Delivery orders reference an owned active address, and the backend snapshots that address onto the order. Customer profile, saved-address creation, order history/detail, payment status, and cancellation use the implemented authenticated customer endpoints. Run `npm run integration:commerce:local` for the live boundary check. The current backend does not expose the KB-defined public ratings feed, coupon operation, serviceability response, hosted customer Mada payment-attempt/retry operation, reorder quote, or detailed tracking projection. Those portions show explicit unavailable states; the app does not fabricate reviews, discounts, delivery fees, final totals, payment success, tracking events, or reorder prices. Raw card data is neither retained nor submitted by the app.

Settings persists the app language, submits authenticated complaints, logs out through the backend when a refresh token exists, and reads published legal-document versions. Loyalty balances and currently published Luqma offers are loaded from their running backend contracts. Customer notification preferences, secure biometric unlock, tokenized saved cards, and account-deletion requests remain disabled or unavailable until their running backend/native contracts exist. Design-only points, discounts, and card numbers are never treated as customer data.

Android emulators automatically map a configured localhost backend to `10.0.2.2`.
Physical devices require a backend address reachable from the device; the USB workflow
below makes the default loopback URL reachable through ADB reverse.

For a USB-connected physical Android device, keep the default loopback URL and run the
self-contained USB launcher:

```powershell
npm run android:usb
```

Run `npm run android:usb` again after reconnecting the cable or restarting the ADB
server. It health-checks and starts the local backend when necessary, starts Metro
automatically when port 8081 is offline, waits for cold initialization, verifies both
application routes plus the private object-storage upload route on port 10000, and only
then launches the app. Startup failures include the relevant log
paths instead of leaving the app on its startup screen.
The npm Metro commands use Expo's LAN mode to create a Windows dual-stack listener
(`0.0.0.0:8081` and `[::]:8081`). This is deliberate: depending on the local ADB/Node
state, `adb reverse` may reach the host through either address family, while Expo's
localhost mode can bind only to `::1`. The USB launcher clears stale device-side
debug-host overrides, launches the app, and confirms from Android logs that React Native
loaded its Metro bundle through ADB reverse. The phone does not depend on the current
Wi-Fi address.

### Local release APK networking

> **Local testing only:** the Android release APK permits cleartext HTTP solely to `10.0.2.2`, `127.0.0.1`, and the host from `EXPO_PUBLIC_API_URL`. Every other cleartext HTTP destination remains blocked by `network_security_config.xml`.

This exception exists only so locally built APKs can reach the development backend and its signed object-storage URLs through the emulator, USB reverse, or the configured LAN host. It must be removed before any production or externally distributed build; production API and object-storage traffic must use HTTPS. The restriction is generated by `plugins/with-local-android-http.js`, so it survives Expo prebuild regeneration.

## Invariants

- The backend owns price, totals, eligibility, payment and order state.
- The app persists cart inputs only; every checkout uses a current server quote.
- Tokens use Keychain/Keystore-backed secure storage. Logout or failed refresh clears private caches.
- Every request sends `Accept-Language`; Arabic is the default and the full layout is RTL.
- Runtime business mocks and fallback datasets are prohibited.
- Mutations are never automatically retried and carry idempotency keys.

## Structure

- `app/`: Expo Router screens for the entry, authentication, catalog, checkout, payment result, order detail/status, and profile flows.
- `src/application/navigation/contracts.ts`: canonical MOB-01–MOB-23 route/API/access map.
- `src/shared/api/generated/`: generated current public OpenAPI client; never hand-edit.
- `src/shared/api/`: transport, stable errors, query isolation and endpoint adapters.
- `src/shared/auth/`: secure session persistence.
- `src/features/cart/`: outlet-aware persisted cart-input draft.
- `src/features/catalog/`: server-driven location, home, menu, favorites and quantity controls.
- `src/features/commerce/`: item customization, ratings, cart, checkout/payment boundaries, order detail/history/cancellation, profile, and address adapters.
- `src/shared/i18n/`: Arabic/English locale and direction policy.
- `src/shared/theme/`: initial Ikal Heritage Premium semantic tokens for screen work.

## Validation

```powershell
npx expo install --check
npm run api:generate
npm run validate
npm run integration:complaint:local
```

The checked-in public OpenAPI currently exposes only public brand/menu routes. Customer auth, checkout, payments, tracking, rewards, profile and support endpoints exist in the canonical knowledge base but are not present in that captured contract. The generic endpoint adapters preserve route ownership without duplicating backend DTOs; replace their generic type parameters with generated operations when the backend publishes the complete customer OpenAPI group.
