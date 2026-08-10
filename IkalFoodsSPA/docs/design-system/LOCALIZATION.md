# Arabic-first Localization Foundation

Status: adopted for J-001–J-006.

## Locale ownership

The only supported interface locales are `ar` and `en`. Arabic is the deterministic default and
English is the alternate. Regional backend tags such as `ar-SA` and `en-US` normalize to their
supported primary language. Unsupported or malformed values are rejected rather than written into
the DOM.

`LocaleDocumentSync` is the single document owner. It updates `<html lang>` and `<html dir>` from
the active validated locale: Arabic is RTL and English is LTR. Backend metadata never directly
changes document direction.

## Public API language

`public-client.ts` is the sole low-level public transport adapter over the generated OpenAPI client
(without editing generated files). On configure it applies the public API origin from
`VITE_API_BASE_URL` (empty base for same-origin Vite proxy mode). Its request interceptor sets
`Accept-Language`, `X-Request-Id`, and `X-Correlation-Id` on every public request and overwrites
stale locale headers. Its response interceptor reads a cloned JSON response, validates `meta.locale`
and `meta.direction`, and stores only a safe normalized projection. Contradictory direction
metadata is replaced by the direction derived from the normalized locale. Malformed metadata and
non-JSON responses fall back to the requested locale without interrupting rendering.

Routes and features must use `runPublicOperation` / `interpretPublicClientResult` (or generated SDK
calls that pass through the same configured `publicApiClient` singleton). Envelope normalization and
stable error-code mapping live beside the adapter; unexpected 401/403 clear accidental private
client state and never introduce applicant login.

## Cache separation

Every server-state query key starts with `localizedQueryKey(locale, ...)`, producing
`['locale', locale, ...routeAndOperationParts]`. Arabic and English responses therefore cannot
occupy the same React Query cache entry. The language switch cancels in-flight queries before the
locale changes; future route queries use the new locale-prefixed key while the other locale remains
separately cached.

## Language switch

`LanguageSwitch` is a visible tonal action labelled in the destination language. It changes i18next
state only. It does not call router navigation, mutate history, or reconstruct URLs, so the current
safe pathname, search parameters, and hash remain byte-for-byte unchanged.

After the locale changes, the switch invalidates the destination locale partition and explicitly
refetches its active queries. This refreshes backend-owned business content while interface chrome
continues to come from local translation resources. Reads for the previous locale remain isolated
under their own keys.

## Directional behavior

The typed icon registry marks only `back`, `chevron`, and `forward` as directional. `Icon` adds the
directional data attribute itself, and the RTL stylesheet mirrors only those glyphs. Business icons
such as business, storefront, work, language, policy, location, and external-link remain unchanged.

Navigation bars and bottom-sheet headers inherit document direction, so flex order and logical
alignment reverse without changing DOM order. Linear progress starts from `inset-inline-start` and
timelines use `border-inline-start`; both therefore mirror automatically. All layout implementation
uses logical inline properties rather than left/right values.

## Bidirectional isolation

`BidiText` is mandatory for backend brand names, emails, phone numbers, URLs, filenames, and mixed
Arabic/English values. It renders semantic `<bdi>` isolation. Emails, phone numbers, and URLs use
LTR internal direction; brands, filenames, and mixed content use `dir="auto"` so their first strong
character determines internal direction without changing the surrounding page.

## Backend instants

`formatBackendInstant` accepts only explicit ISO instants containing `Z` or a numeric offset. It
formats with the Gregorian calendar in `Asia/Riyadh`, a 24-hour clock, seconds, and an explicit
GMT+3 offset. Arabic uses Arabic digits; English uses English digits. Ambiguous local timestamps and
invalid values return the localized `dateTime.invalid` fallback. Render valid values through
`LocalizedInstant` so the original instant remains in the semantic `<time datetime>` attribute.

## Localized operational copy

Both catalogs contain matching keys for public chrome, validation fallback, network loading/offline/
retry/stale/unavailable/error states, accessibility announcements, and date fallbacks. Unknown
backend validation codes map to neutral `validation.fallback` copy and never expose raw server text
as interface chrome. `SkipLink` provides localized keyboard access to the current route's main
content.

Long Arabic, long English, Arabic diacritics, mixed-direction text, and mixed filenames are retained
as deterministic acceptance fixtures and rendered on `/__design-system`. The 390×844 browser test
checks every fixture for horizontal clipping (W-013 also re-checks after ~150% root text size).

## Parity evidence

Run `npm run i18n:parity:local` against the ready backend. The gate compares Arabic and English
responses from the same seeded records: stable shape, content-block identity/order, brand codes,
job IDs, timestamps, and legal versions must match while localized display strings may differ. The
latest result is recorded in
[`LOCALIZATION-PARITY-2026-08-02.md`](../controlled/evidence/tests/LOCALIZATION-PARITY-2026-08-02.md).
