# Localization boundary

Owns Arabic/English messages, locale selection, direction, formatting, and
`Asia/Riyadh` presentation. Backend response metadata remains authoritative where
specified by contract.

`messages.ts` is the centralized catalog. Keys are stable and namespace-prefixed;
shared application chrome owns `app.*` and `navigation.*`, while each activated
feature owns its feature-prefixed keys. Both locales must define the same keys.

Use `BidiText` for user-authored or identifier-bearing mixed-direction content.
Language changes update the document root immediately; validated backend
`meta.locale` and `meta.direction` may authoritatively update it after a response.
