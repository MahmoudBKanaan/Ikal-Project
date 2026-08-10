# Public SPA component catalog (M-020)

Local development reference for shared UI behavior. Live gallery: open the SPA with
`npm run dev` and visit **`/__design-system`** (development builds only).

## Principles

- **Ikal Heritage Premium × Material 3** — tonal surfaces, state layers, no heavy borders.
- **Arabic-first RTL** with fully mirrored English LTR; use logical CSS (`inset-inline`, etc.).
- **Backend owns business content**; chrome strings use i18n.
- **Never color alone** for status — pair icon + text (+ shape/weight).
- **Minimum 44×44 px** targets; visible `:focus-visible` rings.
- **No applicant login UI** and no invented API fields.

## Keyboard and focus

| Pattern | Behavior |
|---|---|
| Buttons / chips / switches | Activate with Enter/Space; focus-visible ring |
| Bottom sheet / dialog | Focus trap; Escape closes; restores prior focus |
| Menu | Arrow keys move; Escape/outside click closes |
| FormErrorSummary | Receives focus after failed submit; links jump to fields |
| FAQ accordion | Button disclosure; `aria-expanded`; panel is a region |
| Legal TOC | In-page anchors; focus moves to heading targets when used |
| Skip link | First focusable chrome → `#main-content` |

Acceptance gates **W-001–W-016** (viewports through SR smoke and zero critical/serious defects): `VISUAL_A11Y_ACCEPTANCE.md`, `e2e/visual-a11y.spec.ts`, and `e2e/sr-smoke.spec.ts`.

## RTL / LTR

- Document `dir` comes from `LocaleDocumentSync` (`ar` → `rtl`, `en` → `ltr`).
- Directional icons (`back`, `chevron`, `forward`) flip in RTL via `[data-directional-icon]`.
- Progress bars grow from `inset-inline-start`.
- FAQ chevrons and steppers mirror automatically with logical layout.
- Use `BidiText` for brand names, emails, phones, URLs, and filenames.

## Component groups

### Foundations (M-001–M-006)

`Button`, `IconButton`, `Card`, `Surface` / `SurfaceContainer`, `Chip`, `Badge` / `StatusLabel`.

**States:** default, hover (where applicable), focus-visible, pressed, selected, disabled, loading (Button).

### Forms and consent (M-007–M-008, M-018)

`FilledField`, `FilledTextArea`, `Select`, `TopicPicker`, `Checkbox`, `Switch`, `ConsentCategory`,
`FormErrorSummary`, `CaptchaField`, `SubmitButton`.

| Control | Notes |
|---|---|
| Filled fields | No persistent outline; bottom indicator; explicit labels |
| TopicPicker | Radio group; values from contract/content only |
| ConsentCategory | Essential locked on; optional off by default |
| CaptchaField | Provider-neutral host; public site key only; unavailable state |
| SubmitButton | `type="submit"`; disabled + loading while `submitting`; click lock |

### Overlays and feedback (M-009)

`BottomSheet`, `Dialog`, `Menu`, `Snackbar`, `ProgressIndicator`, `Skeleton`.

Skeletons use `aria-hidden` and must not be announced as real content.

### Shell (M-010)

`PublicHeader`, `PublicBottomNav`, `FocusedTaskHeader`, `MoreSheet`, `PageContainer`, `PublicFooter`.

Job Application uses **FocusedTaskHeader** (no bottom nav). More includes legal links; cookies only when consent is enabled.

### Content (M-011–M-015)

`PublishedPageRenderer`, `SafeHtml` / `sanitizePublishedHtml`, `HeroSection`, `BrandCard`,
`ServiceCard`, `Timeline`, `ValueCard`, `CTASection`, `StatePanel`.

Rich text always goes through the sanitizer allowlist. Hero media uses a contrast scrim.

### Careers (M-016)

`JobSearchField`, `JobFilterSheet`, `JobCard`, `JobStatusBadge`.

Filters must be allowlisted. Job status badge always shows text + icon + tone.

### Recruitment (M-017)

`ApplicationStepper`, `CVUploadField`, `ApplicationReview`.

CV phases: `idle` → `selected` → `uploading` → `scan-pending` → `clean` | `rejected` | `error`.
Never display signed URLs or completion tokens.

### Legal and FAQ (M-019)

`LegalDocumentReader`, `TextSizeControls`, `FAQSearch`, `FAQAccordion`.

Legal body is sanitized HTML. Text size levels 0–3 reflow without clipping. FAQ answers remain in the DOM for crawlability when expanded panels are shown; collapsed panels use `hidden`.

## State matrix (shared)

| State | Where | UX |
|---|---|---|
| Loading | StatePanel, skeletons, SubmitButton | Spinner/progress; not color-only |
| Empty | StatePanel, lists | Neutral copy + optional CTA |
| Unavailable | StatePanel, GenericUnavailable | Generic; no cause leakage |
| Error / offline / rate-limit | StatePanel | Retry when safe; honor Retry-After at API layer |
| Validation | Field error + FormErrorSummary | Focus summary; preserve safe draft |
| Success | StatePanel / route confirmation | Clear private form state after writes |

## Local gallery

1. `npm run dev`
2. Open `http://127.0.0.1:6001/__design-system`
3. Review tokens, actions, surfaces, and the **Feature component gallery** section for careers, recruitment, legal, and FAQ samples.

Production builds omit `/__design-system`.

## Testing

- Component tests: `npm run component`
- Unit tests for pure helpers (sanitizer, registry, etc.): `npm run unit`
