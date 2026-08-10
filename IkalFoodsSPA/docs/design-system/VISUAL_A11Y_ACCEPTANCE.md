# Mobile visual and keyboard accessibility acceptance (W-001–W-016)

- Record ID: VISUAL-A11Y-001
- Status: Local acceptance baseline
- Scope: Public SPA local development; fake/resettable content only
- Authority: Material 3 hybrid foundations (`FOUNDATIONS.md`, `COMPONENTS.md`, `CONTRAST_REVIEW.md`), Playwright mobile projects, `/__design-system`

## Viewport matrix

| Ticket | Viewport (CSS px) | Role |
|---|---:|---|
| **W-001** | **390 × 844** | **Primary** local visual acceptance baseline |
| **W-002** | 360 × 800 | Nearby **small** mobile |
| **W-002** | 430 × 932 | Nearby **large** mobile |

Desktop / tablet widths are out of scope for this gate unless a later decision expands the matrix. Playwright’s default project is `mobile-chromium` at **390×844**.

### Manual check (DevTools)

```text
Chrome DevTools → Toggle device toolbar → Responsive
  390 × 844  (primary)
  360 × 800  (small)
  430 × 932  (large)
```

Confirm on Home, Brands, Careers, Contact, FAQ, Job Application, and `/__design-system`:

- No horizontal page scroll (`documentElement.scrollWidth ≤ viewport width`).
- Bottom navigation does not cover primary content (shell padding clears the bar).
- Brand grids / cards stack or reflow without clipping bilingual stress strings.

### Automated

```powershell
Set-Location .\IkalFoodsSPA
npm run e2e -- e2e/visual-a11y.spec.ts
# or full a11y pack
npm run accessibility
```

---

## W-001 — Primary baseline 390×844

| Check | Pass criteria |
|---|---|
| Default Playwright project | `playwright.config.ts` → `viewport: { width: 390, height: 844 }` |
| Reference gallery | `/__design-system` renders without horizontal overflow |
| Public shells | Standard shell + focused application shell usable at 390×844 |
| Existing coverage | `e2e/design-system.spec.ts` localization stress ≤ 390 scroll width |

---

## W-002 — Nearby small and large mobile widths

| Viewport | Extra checks |
|---|---|
| 360×800 | Single-column brand/job cards; nav destinations remain tappable; no overflow |
| 430×932 | Same layout rules; no reliance on width-only desktop patterns |

Automated tests in `e2e/visual-a11y.spec.ts` re-run the no-overflow + touch-target sample at both sizes via `page.setViewportSize`.

---

## W-003 — Interactive targets ≥ 44×44 CSS pixels

| Authority | Detail |
|---|---|
| Token | `--ikal-density-touch-target: 2.75rem` (44px at default root) |
| CSS | Buttons, icon buttons, nav destinations, fields use `min-height` / `min-width` from the token |
| Policy | `FOUNDATIONS.md` — targets never fall below 44px; standard controls 48px; fields 56px; mobile nav 80px |

### What counts

Visible, operable controls: links, buttons, nav destinations, switches, checkboxes, select/file **visible** triggers, menu items, sheet close controls.

### What does not fail the gate

- Visually hidden `input[type=file]` when a labelled 44px+ control opens it.
- Off-screen skip link until focused (focused state must still be operable).
- Purely decorative non-interactive icons.

### Automated

`e2e/visual-a11y.spec.ts` measures bounding boxes of visible interactive elements on Home and `/__design-system`.

### Manual spot-check

Tab through bottom nav, language switch, primary CTAs, Contact submit, FAQ triggers, CV select/remove — each hit area is at least 44×44.

---

## W-004 — Keyboard focus visible without decorative borders

Surfaces use **tonal elevation**, not resting borders (`FOUNDATIONS.md`). Focus must still be obvious:

| Mechanism | Implementation |
|---|---|
| Global ring | `:focus-visible { outline: var(--ikal-focus-ring-width) solid …; outline-offset: … }` |
| Buttons / state layers | Elevation + state-layer opacity on `:focus-visible` **in addition to** outline |
| Fields | `.m3-field__control:focus-visible` uses the global ring, not a permanent border |

### Pass criteria

1. Tab to a filled button, tonal button, text button, icon button, nav item, and field.
2. Each shows a **visible** focus indicator (outline and/or elevated focus state).
3. Unfocused resting controls still have **no** decorative border chrome.

### Automated

`e2e/visual-a11y.spec.ts` focuses sample controls and asserts non-`none` outline (or non-zero outline width) on `:focus-visible`.

---

## W-005 — Focus order follows logical DOM order (RTL and LTR)

| Direction | Document | Expectation |
|---|---|---|
| Arabic (default) | `html[dir=rtl]` | Tab order follows DOM source order; visual mirroring does **not** reverse Tab sequence |
| English | `html[dir=ltr]` | Same DOM order; mirrored layout only |

### Logical order (standard shell)

1. Skip link (when revealed)
2. Header chrome (language, optional actions)
3. Main landmark content
4. Footer (if present)
5. Bottom navigation destinations

Focused application shell (Job Application): focused header → stepper/main form → no public bottom nav.

### Pass criteria

- Consecutive Tab stops do not jump irrationally relative to DOM order.
- Changing `dir` does not invent a reverse Tab order for mirrored rows (Tab is document order, not “right-to-left reading order”).
- After language switch, focus remains usable; new partition loads without trapping.

### Automated

`e2e/visual-a11y.spec.ts` collects a short Tab sequence on Home for RTL and LTR and asserts the same control **identity order** (by `data-destination` / role), not reversed by direction.

---

## W-006 — No keyboard traps (sheets, menus, dialogs, accordions, upload)

| Pattern | Required keyboard behavior |
|---|---|
| **Bottom sheet** (More, filters) | Focus moves into dialog; Tab cycles **inside** until Escape/close; focus restored to opener |
| **Dialog** | Same as sheet (`aria-modal`, Escape, restore focus) |
| **Menu** | Arrow/Tab among items; Escape closes; focus returns |
| **FAQ accordion** | Trigger is a button; expanding does **not** trap; Tab moves to next trigger/content and off the accordion |
| **CV upload** | Select / remove / retry are reachable; file input not a permanent trap; no focus lock on progress |

### Pass criteria

- User can always leave the overlay with **Escape** or an explicit close control.
- User can reach content **after** an expanded FAQ item without needing a mouse.
- Upload controls never leave keyboard users stuck on a zero-size control.

### Automated

- `e2e/routes-shells.spec.ts` — More sheet Escape + focus return (existing).
- `e2e/visual-a11y.spec.ts` — Tab cycle inside More sheet; Escape; FAQ multi-Tab; design-system dialog if exposed.
- Component tests: `m3-forms-shell` Dialog Escape; design patterns sheet/menu.

---

## W-007 — Intentional focus moves and announcements

| Event | Expected focus / announcement |
|---|---|
| **Route change** | Destination page `h1` receives focus (`RouteFocusManager`; `tabIndex=-1` if needed) |
| **Form errors** | `FormErrorSummary` (`role="alert"`, `tabIndex=-1`) auto-focuses when errors appear |
| **Success / error panels** | `StatePanel` uses `role="status"` or `role="alert"` (not silent color-only) |
| **Step change** | Application stepper / progressbar exposes `aria-valuenow` / label; route focus still on page title when navigating into apply |

### Pass criteria

- After in-app navigation, focus is on the new `h1` (or main content), not left on a removed control.
- Failed Contact/application submit moves focus to the error summary; field errors remain associated.
- Success/error/offline panels are exposed as status/alert regions with text.

### Automated

`e2e/visual-a11y.spec.ts` (W-007); `e2e/routes-shells.spec.ts` (heading focus after nav); component tests for FormErrorSummary.

---

## W-008 — Landmarks, one h1, ordered headings, links and buttons

| Rule | Detail |
|---|---|
| Landmarks | `main#main-content` (skip target), `nav` for bottom navigation / header examples, banners where applicable |
| One `h1` | Each **public route** has exactly one `h1`. Nested demos use lower levels (`LegalDocumentReader` `titleHeadingLevel="h2"` on `/__design-system`) |
| Heading order | No level skips (e.g. h1 → h3) on public route content |
| Links vs buttons | Navigation uses links; actions that do not change URL use `button` |

### Automated

W-008 checks on `/__design-system` and public shell when available; axe `@a11y` on shells.

---

## W-009 — Programmatic associations (fields, help, errors, consent, status, progress)

| Control | Association |
|---|---|
| Filled field | `<label htmlFor>` + optional `aria-describedby` helper/error (`FieldShell`) |
| Invalid field | `aria-invalid="true"` + error `id` in `aria-describedby`; error may use `role="alert"` |
| Consent switch | `aria-labelledby` / description ids (`Switch`, `ConsentCategory`) |
| Progress | `role="progressbar"` + `aria-label` + `aria-valuenow` / min / max when determinate |
| Status badge | Text label + icon; optional `aria-live="polite"` when `live` |

### Automated

Design-system filled fields, FormErrorSummary links (`href` to field id), progressbar attributes, consent sample.

---

## W-010 — Success / information / warning / error use text and icons (not color alone)

| Surface | Requirement |
|---|---|
| `.state-message[data-state]` | Semantic container colors + visible text |
| `StatePanel` / `Badge` / job status | Icon (decorative) + text label always |
| Never | Color-only chips or dots as the only status cue |

### Automated

Design-system semantic state samples include icon + text; badge tones render label + icon for non-neutral tones.

---

## W-011 — M3 tonal surfaces and elevation without persistent borders

| Surface `data-surface` | Hierarchy cue |
|---|---|
| card / navigation / sticky / menu / sheet / dialog | Tonal background + elevation token |
| Resting controls | No gold keylines or 1px decorative borders |
| Borders allowed | Focus ring, validation indicator, intentional dividers only |

### Automated

Computed style on gallery surfaces: `border-width` ≈ 0; non-none `box-shadow` for elevated surfaces; token suite maps elevations.

---

## W-012 — Contrast on ivory, sand, olive, gold, and semantic surfaces

| Authority | Detail |
|---|---|
| Method | WCAG relative luminance; **4.5:1** normal text; **3:1** non-text (focus/error) |
| Evidence | `CONTRAST_REVIEW.md` + `scripts/design-system/design-tokens.test.mjs` |
| Heritage refs | Ivory, sand, olive, gold, charcoal remain the source palette |
| Roles | All `on-*` / container pairs for primary (olive family), secondary (gold family), surfaces, and success/info/warning/error |

### Automated

```powershell
npm run unit -- --run scripts/design-system/design-tokens.test.mjs
# or full unit suite includes the same file via vitest config
```

---

## W-013 — Zoom, text size, diacritics, and mixed-direction strings must not clip

| Check | Pass criteria |
|---|---|
| Browser zoom ~150% | At **390×844**, content reflows; `documentElement.scrollWidth` ≤ layout viewport (+1px) |
| Increased text size | Legal `TextSizeControls` (and root rem scaling) keep fixtures within boxes |
| Arabic diacritics | Stress fixture remains fully visible (no mid-glyph clip) |
| Long AR / EN / mixed bidi | `localizationStressCases` on `/__design-system`: `scrollWidth ≤ clientWidth` per item |

Fixtures live in `src/shared/i18n/localization-stress.ts` and the design-system **Localization stress** section.

### Automated

`e2e/visual-a11y.spec.ts` W-013; existing design-system 390 stress test.

### Manual

Chrome zoom 150% and 200% on Home, Contact, Careers, FAQ, Job Application.

---

## W-014 — Fixed navigation and sticky actions must not cover content or the keyboard

| Surface | Rule |
|---|---|
| Public bottom nav | `position: fixed`; shell `padding-block-end` ≥ nav height + safe-area |
| Sticky public header | Does not hide the focused route `h1` under the bar after navigation |
| Focused application shell | No public bottom nav; route padding clears sticky focused header |
| Sticky primary actions | Never sit under the software keyboard: prefer in-flow actions; if sticky, pad with `env(safe-area-inset-bottom)` and leave field scroll room |
| Cookie banner | Sits above bottom nav clearance |

### Automated

- Shell padding ≥ bottom-nav height (existing routes-shells + W-014).
- Last main content box is not covered by the fixed nav (geometry).
- Shortened viewport height (keyboard simulation) keeps focused fields and sticky chrome from fully obscuring each other.

### Manual

iOS/Android: open Contact and Job Application fields; confirm keyboard does not hide the focused field or sticky actions permanently (scroll into view works).

---

## W-015 — Arabic and English screen-reader smoke (principal routes and forms)

### Principal surfaces

| Locale | Routes / forms |
|---|---|
| **ar** (default) | `/`, `/about`, `/brands`, `/services`, `/contact`, `/careers`, job detail, job apply, `/privacy`, `/terms`, `/faq`, `/__design-system` |
| **en** | Same set after language switch |

### Smoke expectations (automated + assistive tech)

| Check | Automated proxy | Manual SR (NVDA / VoiceOver / TalkBack) |
|---|---|---|
| Page name / h1 announced | Axe + focused h1 after nav | Confirm title/h1 on entry |
| Landmarks | Axe landmark rules | Rotor/landmarks list shows main + nav |
| Forms | Axe label/name rules | Contact + apply: labels, errors, submit |
| Live regions | Structure tests (W-007) | Error summary / success panel announced |
| Locale | Switch language; axe in both | Language of UI strings matches `html[lang]` |

### Automated

```powershell
npm run e2e -- e2e/sr-smoke.spec.ts
# or
npm run accessibility
```

`e2e/sr-smoke.spec.ts` runs axe on each principal route in **ar** and **en**, failing on **critical** or **serious** impacts (W-016).

### Manual evidence

Record tool, OS, and pass/fail notes under `docs/controlled/evidence/accessibility/` (template in that folder).

---

## W-016 — Zero critical/serious a11y or visual hierarchy defects for local completion

### Gate

Local Dev Operational **cannot** be claimed while any of the following remain open:

| Severity | Source | Action |
|---|---|---|
| **Critical / serious** | axe-core (Playwright `@a11y` / `sr-smoke`) | Must fix before completion |
| **Critical / serious** | Manual SR or visual hierarchy review | Must fix or document explicit deferral with owner (not preferred for local gate) |
| Moderate / minor | Same sources | Track; do not block local gate unless product owner elevates |

### Required clean runs

```powershell
npm run e2e -- e2e/visual-a11y.spec.ts
npm run e2e -- e2e/sr-smoke.spec.ts
npm run e2e -- e2e/design-system.spec.ts
npm run unit -- --run scripts/design-system/design-tokens
```

All critical/serious axe findings must be **0**. Visual hierarchy defects (clipping under sticky chrome, missing elevation hierarchy, color-only status) found under W-001–W-015 must be resolved or explicitly deferred in the evidence register.

### Defect log

Use `docs/controlled/evidence/accessibility/A11Y_DEFECT_LOG.md` for open items. Empty “open critical/serious” section is required for the local gate.

---

## Commands summary

```powershell
Set-Location .\IkalFoodsSPA

# Primary baseline + visual/a11y (W-001–W-014)
npm run e2e -- e2e/visual-a11y.spec.ts
npm run e2e -- e2e/design-system.spec.ts
npm run e2e -- e2e/routes-shells.spec.ts

# Screen-reader smoke AR/EN principal routes (W-015) + severity gate (W-016)
npm run e2e -- e2e/sr-smoke.spec.ts

# All tests tagged @a11y
npm run accessibility

# Contrast + elevation tokens (W-011 / W-012)
npm run unit -- --run scripts/design-system/design-tokens

# Component-level focus/overlay/forms
npm run component -- --run src/shared/ui/m3-forms-shell
npm run component -- --run src/shared/ui/design-patterns
npm run component -- --run src/shared/ui/feature-components
```

## Evidence

Record pass/fail under `docs/controlled/evidence/accessibility/` when claiming Local Dev Operational. Attach:

- Viewport matrix results (390 / 360 / 430)
- Touch-target sample notes or CI log
- Keyboard focus ring screenshots optional
- Overlay Escape/Tab notes for More + one dialog + FAQ
- Focus / landmark / association notes (W-007–W-009)
- Contrast unit-test log (W-012)
- Zoom / text-size / diacritic clip notes (W-013)
- Sticky/keyboard clearance notes (W-014)
- AR + EN SR smoke log (W-015)
- Empty critical/serious defect list (W-016)

## Related

| Doc | Role |
|---|---|
| `FOUNDATIONS.md` | Density, focus, elevation, no decorative borders |
| `COMPONENTS.md` | Keyboard patterns catalog |
| `CONTRAST_REVIEW.md` | Pair ratios (W-012) |
| `HOME_ACCEPTANCE.md` | Route-level 390 + nearby mobile checks |
| `LOCALIZATION.md` | RTL/LTR + 390 stress fixtures |
| `../controlled/evidence/accessibility/A11Y_DEFECT_LOG.md` | W-016 defect gate |
| Playwright `playwright.config.ts` | Default 390×844 project |
