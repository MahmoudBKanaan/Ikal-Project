# Content feature

Owns two application-specific content workspaces. Ikal Public SPA publication,
legal-document version state, and sanitization are isolated from the Luqma app
hero carousel, whose limits come exclusively from the backend.

`/content/ikal`, `/content/luqma`, and the nested Ikal routes are private and
lazy. The legacy `/content` and former nested URLs redirect to their canonical
workspace. `publicContentEditor` is enabled for local-dev. Page, banner, FAQ,
legal, and contact DTOs are adapted into strict frontend models. Permissions
for content, preview, publish, legal publish, contact messages, brands, and
files remain independent. Reads reserve
`["content",companyId,legalEntityId,brandId,outletId,kitchenId]`.

Arabic/English labels, bidi-isolated slugs, and `Asia/Riyadh` publication times
are implemented. Currency is not applicable because verified content DTOs contain
no money fields. Loading, empty, filtered-empty, permission-limited, validation,
conflict, rate-limit, integration-error, offline, disabled, submitting,
concealed-not-found, and success states are accessible.

Draft content, contact messages, signed URLs, and real user data are prohibited
from URLs, persistent storage, logs, analytics, screenshots, fixtures, and stale
caches.

## Routes

- `/content/ikal` — Ikal Public SPA page list and section navigation
- `/content/ikal/pages/new` and `/content/ikal/pages/:pageId/edit` — page editor with
  bilingual fields, sanitized rich-text blocks, assets, drafts, and optimistic
  versioning
- `/content/ikal/pages/:pageId` — detail, protected preview, and
  permission-separated publish/unpublish
- `/content/ikal/banners`, `/content/ikal/faqs`, `/content/ikal/legal` — dedicated editors
- `/content/ikal/contact-messages` and `/content/ikal/contact-messages/:messageId` —
  PII-safe queue and on-demand detail/resolve
- `/content/luqma` — canonical Luqma-brand app hero carousel (1–10 images,
  4970:2297 ±1%)

## API inventory

Generated operations cover page list/create/update/publish/unpublish/preview,
block create/update/reorder, banner/FAQ/legal create/update/publish, contact
search/detail/resolve, and hero list/create/reorder/remove through the shared
upload/scan lifecycle (`BANNER_IMAGE`, `file.manage`). Public and mobile hero
lists use `Cache-Control: public, max-age=30, must-revalidate`.
