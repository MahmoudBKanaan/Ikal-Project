# Arabic Support

This document is the implementation contract for Arabic and English support in the
IKAL backend. It applies to public, customer, management, validation, search,
notification, file, and audit-facing code. It implements SKB v3 section 8 and must be
read together with the [API Standards](../api/API_STANDARDS.md).

## Core rules

- Treat all source, HTTP, JSON, PostgreSQL, logs, and object metadata as UTF-8.
- Accept Arabic-only, English-only, and mixed Arabic/English input where the business
  field permits free text.
- Never transliterate or silently replace an authored Arabic value.
- Keep display text separate from normalized search text.
- Count Unicode code points, not UTF-16 code units, when enforcing text length.
- Never infer authorization, scope, or data visibility from the requested locale.

## Persistence model

Translatable business content uses explicit Arabic and English columns. Java and API
names use the equivalent `Ar` and `En` suffixes.

| Content | Required representation |
| --- | --- |
| Brand, menu category, item, or modifier names | `name_ar`, `name_en` |
| Menu descriptions | `description_ar`, `description_en` |
| Public pages and legal documents | Arabic and English title/body columns |
| Job posts | Arabic and English title, description, and requirements |
| Notification templates and rendered notifications | Arabic and English title/message |
| Order item and modifier snapshots | Immutable Arabic and English names |
| User-authored notes, complaints, applications, and contact messages | One Unicode field when translation is not a business requirement |

Do not combine translated values into JSON or a language-keyed database field. A
user-authored free-text value is preserved as entered; it is not treated as an
incomplete translation. Single-line fields may undergo documented whitespace
collapse before storage, but that process must not change Arabic letters, diacritics,
tatweel, or numerals.

## Request locale and response shape

Clients request a locale with `Accept-Language: ar` or `Accept-Language: en`.
Regional forms such as `ar-SA` are supported. If the header is absent, blank,
unsupported, or a wildcard, English is the default. Clients should place their
preferred supported language first.

Every standard envelope reports the resolved locale and direction:

```json
{
  "meta": {
    "locale": "ar",
    "direction": "RTL"
  }
}
```

Arabic locales use `RTL`; English and the default use `LTR`. This metadata lets the
client select layout direction. The server must not insert bidirectional control
characters into business text.

Public and customer read models may expose a locale-resolved display field. Resolution
prefers Arabic for `ar`/`ar-*`, English otherwise, and falls back to the other stored
language when the preferred value is absent. Management read models return both
language fields so editors never lose either value. Search-normalized text must never
be returned as display text.

## Validation and content safety

Use the shared validation components rather than ASCII-only regular expressions:

- `@ArabicSafeText` and `ArabicSafeStringUtils` for Arabic/English plain text;
- `UnicodeCodePointLength` for length enforcement;
- `WhitespaceNormalization` for field-appropriate whitespace handling;
- `@NoControlCharacters` and `DangerousHtmlDetection` for unsafe plain text;
- `RichTextSanitizer` only for fields whose contract explicitly permits rich text.

Arabic letters and marks, Arabic punctuation (`،` `؛` `؟`), Arabic-Indic and Western
numerals, and mixed English text are valid where appropriate. Control characters,
header injection, and dangerous markup remain invalid regardless of language. Plain
text rejects dangerous markup; it must not sanitize and then accept it. Validation
messages come from `ValidationMessages.properties` and
`ValidationMessages_ar.properties`.

## Search normalization

Store or derive a separate normalized search value while retaining the original
display value. `ArabicSearchNormalizationService` and `ArabicSearchNormalizer` apply
the project algorithm:

1. remove tatweel;
2. remove Arabic combining diacritics from the search key only;
3. normalize supported alef variants to `ا`;
4. normalize alef maqsura `ى` to yeh `ي`;
5. normalize teh marbuta `ة` to heh `ه`;
6. lowercase ASCII English;
7. collapse Unicode whitespace.

Digit normalization is context-specific. Phone and order-token search maps
Arabic-Indic (`٠١٢٣٤٥٦٧٨٩`) and extended Arabic-Indic (`۰۱۲۳۴۵۶۷۸۹`) digits to
Western digits. `PhoneOrderNumberNormalizationService` then canonicalizes recognizable
Saudi mobile numbers to `9665...`; order tokens retain Western digits and uppercase
ASCII letters while separators are removed. Do not apply numeral or letter
normalization to display values.

Arabic-aware search is required where supported for menus, brands, public content,
jobs, customers, employees, customer names/phones on orders, and complaints. Queries
must still enforce publication, activity, permission, and company/brand/outlet/kitchen
scope predicates.

## Localized messages

Application messages live in `src/main/resources/i18n/messages_en.properties` and
`messages_ar.properties`; Bean Validation messages use the two
`ValidationMessages*.properties` bundles. Keep English and Arabic keys in parity.

`MessageService` resolves the requested locale. If an Arabic entry is absent, it falls
back to English; if English is also absent, the stable message code is the final safe
fallback. Error localization must never expose exception text, credentials, personal
data, or provider payloads. Where the API error contract includes `messageAr`, it
remains populated from the Arabic resolution path even for an English request.

## Filenames, logs, and integrations

Arabic filenames are supported as display metadata. File content, extension, MIME
type, size, and authorization are validated independently. Storage uses a generated
object key; the original filename is not a path and must be stripped of path/control
characters before use in headers. RFC-compliant response encoding is required.

Logs, audit metadata, events, and integration payload handling must remain Unicode
safe, but standard sensitive-data redaction still applies. Do not normalize signed
external payload bytes before signature verification.

## Implementation checklist

When adding or changing a user-facing field or endpoint:

1. Decide whether the field is translated business content or preserved user text.
2. Add explicit Arabic/English columns and DTO properties when it is translatable.
3. Apply Unicode-safe validation and the correct plain/rich-text security policy.
4. Resolve display fields only at the API/read-model boundary.
5. Add a separate normalized search value when the module is searchable.
6. Return `meta.locale` and `meta.direction` through the standard envelope.
7. Keep management responses bilingual and public responses publication/scope safe.
8. Add Arabic-only, English-only, mixed-text, punctuation, numeral, length, and unsafe
   content tests as applicable.
9. Test `ar`, `ar-SA`, `en`, missing-language fallback, and RTL/LTR metadata.
10. Test that normalization improves matching without changing stored or returned text.

The detailed envelope, error, normalization, and test contracts remain authoritative
in [API Standards](../api/API_STANDARDS.md); schema rules are documented in
[Database Schema](../database/DATABASE_SCHEMA.md).
