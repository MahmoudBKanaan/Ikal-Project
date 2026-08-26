# Content feature

Owns public content management presentation. Publication, legal-document version
state, sanitization, and hero-carousel limits come exclusively from the backend.

`/content` and its nested routes are private and lazy. `publicContentEditor` is
enabled for local-dev. Page, banner, FAQ, legal, and contact DTOs are adapted
into strict frontend models. Permissions for content, preview, publish, legal
publish, contact messages, and files remain independent. Reads reserve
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

- `/content` — page list and section navigation
- `/content/pages/new` and `/content/pages/:pageId/edit` — page editor with
  bilingual fields, sanitized rich-text blocks, assets, drafts, and optimistic
  versioning
- `/content/pages/:pageId` — detail, protected preview, and
  permission-separated publish/unpublish
- `/content/banners`, `/content/faqs`, `/content/legal` — dedicated editors
- `/content/contact-messages` and `/content/contact-messages/:messageId` —
  PII-safe queue and on-demand detail/resolve
- `/content/hero` — brand-scoped hero carousel (1–10 images, 4970:2297 ±1%)

## API inventory

Generated operations cover page list/create/update/publish/unpublish/preview,
block create/update/reorder, banner/FAQ/legal create/update/publish, contact
search/detail/resolve, and hero list/create/reorder/remove through the shared
upload/scan lifecycle (`BANNER_IMAGE`, `file.manage`). Public and mobile hero
lists use `Cache-Control: public, max-age=30, must-revalidate`.
