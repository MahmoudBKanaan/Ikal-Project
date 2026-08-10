# Ikal Heritage Premium — Material 3 Foundations

Status: frontend baseline for I-001–I-022.

## Design direction

The Public SPA uses Material 3 methods for semantic color roles, interaction states, shape,
typography, motion, elevation, and component hierarchy. Its visual identity remains Ikal Heritage
Premium: calm, hospitable, business-oriented, and grounded in the approved warm ivory, deep olive,
muted gold, sand, and charcoal source palette.

Source colors are reference inputs, not component colors. UI implementations consume
`--md-sys-*` roles from `src/styles/tokens.css`. This keeps foreground/background relationships
intentional and permits future theme adjustments without rewriting components.

## Color roles

| Family    | Container or background             | Foreground                              | Intended use                                  |
| --------- | ----------------------------------- | --------------------------------------- | --------------------------------------------- |
| Primary   | `primary`, `primary-container`      | `on-primary`, `on-primary-container`    | Main actions, selected states, brand emphasis |
| Secondary | `secondary`, `secondary-container`  | paired `on-*` roles                     | Muted-gold supporting emphasis                |
| Tertiary  | `tertiary`, `tertiary-container`    | paired `on-*` roles                     | Warm supporting accents                       |
| Surface   | `surface` and five container levels | `on-surface`, `on-surface-variant`      | Pages, cards, sheets, navigation and panels   |
| Inverse   | `inverse-surface`                   | `inverse-on-surface`, `inverse-primary` | Temporary overlays and diagnostics            |

All documented foreground/background pairs are automatically checked at a minimum 4.5:1 ratio.
Large display text may qualify at 3:1 under WCAG, but no token pair depends on that exception.

## Semantic state policy

Success, information, warning, and error each have a strong role, an `on-*` role, a container, and
an `on-*-container` role. They may communicate only a verified application state and must be paired
with explicit text (and an icon where appropriate). They must never imply that a restaurant,
service, job, application, upload, or business claim is successful, available, safe, approved, or
open unless authoritative backend state proves it.

Use the `.state-message[data-state]` variants for labelled status messages. Do not use semantic
colors as decorative accents.

## Surfaces and borders

Cards, panels, navigation, sheets, dialogs, and content containers are separated by tonal surface
roles and elevation—not persistent borders, gold keylines, or one-pixel outlines. Borders remain
permitted only when they communicate an interaction or accessibility state, including visible
keyboard focus and form validation errors.

## Interaction, shape, typography, and motion

- Interactive controls use a minimum 44px height, full-rounded primary buttons, elevation changes,
  and visible keyboard focus.
- Hover, focus, pressed, dragged, and disabled opacity tokens follow Material 3 state-layer values.
- The shared rounded shape scale ranges from extra-small to full and preserves the Ikal character.
- The responsive type scale covers display, headline, title, body, and label roles and provides
  Arabic-friendly line height.
- Motion uses short, medium, and long durations with standard/emphasized easing. All shared motion
  durations become zero when the user requests reduced motion.

### Elevation mappings

| State or surface         | Semantic elevation                                 | M3 level |
| ------------------------ | -------------------------------------------------- | -------- |
| Resting card/control     | `ikal-elevation-resting`                           | 1        |
| Hovered or focused       | `ikal-elevation-hovered`, `ikal-elevation-focused` | 2        |
| Sticky navigation/action | `ikal-elevation-sticky`                            | 2        |
| Menu                     | `ikal-elevation-menu`                              | 2        |
| Sheet                    | `ikal-elevation-sheet`                             | 3        |
| Dragged                  | `ikal-elevation-dragged`                           | 4        |
| Dialog                   | `ikal-elevation-dialog`                            | 5        |

Use `.m3-surface` with `data-surface="card|navigation|sticky|menu|sheet|dialog"`. Each variant
combines a tonal surface, its semantic elevation, and the approved shape. Sticky actions use the
`sticky` mapping rather than inventing a shadow.

### State layers and accessibility indicators

Interactive surfaces use `.m3-state-layer`. Hover, focus, pressed, selected, dragged, and disabled
states are represented by a current-color overlay at the corresponding opacity token. Use
`aria-selected`, `aria-disabled`, and `data-dragged` where applicable; semantic ARIA state must not
be replaced with styling-only data attributes.

Visible focus rings and error indicators are required accessibility state, not decoration. The
global `:focus-visible` rule uses the dedicated focus width and offset tokens. Fields expose
`aria-invalid="true"`; custom error surfaces may use `.m3-error-indicator`. Never remove these
indicators to satisfy the no-decorative-border rule.

### Shape mappings

The M3-compatible scale is `none`, `extra-small`, `small`, `medium`, `large`, `extra-large`, and
`full`. Ikal component mappings keep cards large, menus small, sheets and dialogs extra-large, and
pill controls full. Components use the `--ikal-shape-*` mappings so the rounded Ikal character
remains consistent.

## Bilingual typography

Arabic is the typographic baseline. The brand stack prefers Noto Kufi Arabic for display, headline,
and title roles; the plain stack prefers Noto Sans Arabic for body and label roles. Both fall back
through Tahoma and Arial so English remains compatible when Arabic web fonts are unavailable.

Every display, headline, title, body, and label family has large, medium, and small roles. Arabic
line heights are intentionally more generous than compact Latin defaults to protect diacritics and
mixed-script content. Shared classes are named `.type-{family}-{size}`. Letter spacing remains
normal in both directions; do not apply Latin tracking to Arabic text.

## Spacing and density

The spacing scale follows a four-pixel rhythm from `space-1` through `space-16`. Use:

- `layout-inline-gap` for compact icon/label and inline groups;
- `layout-content-gap` between related content blocks;
- `layout-section-gap` between major page sections;
- `layout-page-gutter` for responsive page edges; and
- `layout-content-max` to prevent excessively wide layouts.

Interactive targets never fall below 44px. Standard controls are 48px, filled fields are 56px, and
mobile navigation is 80px. These values preserve calm premium rhythm without turning short pages
into sparse screens. Do not add one-off empty space where a documented gap token applies.

### Local visual and keyboard acceptance (W-001–W-006)

| Ticket | Gate |
|---|---|
| **W-001** | Primary viewport **390×844** (Playwright `mobile-chromium`) |
| **W-002** | Nearby **360×800** and **430×932** |
| **W-003** | Interactive targets ≥ **44×44** CSS px (`--ikal-density-touch-target`) |
| **W-004** | `:focus-visible` ring/elevation even without decorative borders |
| **W-005** | Focus/Tab order follows logical DOM order in RTL and LTR |
| **W-006** | Sheets, menus, dialogs, accordions, upload controls have no keyboard traps |
| **W-007** | Route / form-error / success / step focus moves and announcements are intentional |
| **W-008** | Landmarks, one `h1`, ordered headings, correct links vs buttons |
| **W-009** | Fields, help, errors, consent, status, progress are programmatically associated |
| **W-010** | Success / information / warning / error use text + icons, not color alone |
| **W-011** | M3 tonal surfaces + elevation hierarchy without persistent decorative borders |
| **W-012** | Text/icons meet contrast on ivory, sand, olive, gold, and semantic surfaces |
| **W-013** | Browser zoom, larger text, Arabic diacritics, mixed-direction strings do not clip |
| **W-014** | Fixed nav / sticky actions do not cover content or the mobile keyboard |
| **W-015** | Arabic + English screen-reader smoke on principal routes and forms |
| **W-016** | Zero open critical/serious a11y or visual hierarchy defects for local completion |

Full procedures and commands: `VISUAL_A11Y_ACCEPTANCE.md`.

## Fields, actions, and navigation

Filled fields use `.m3-field` with an explicitly associated label, `.m3-field__control`, and helper
or error text. Controls use a tonal filled surface with no resting outline. Focus uses the global
focus ring, errors require `aria-invalid="true"` plus programmatically associated
`.m3-field__error` text, and disabled state must be native `disabled` whenever supported. Helper
text space prevents disruptive layout shifts.

Action hierarchy is explicit:

- `.m3-button--filled` or `.m3-button--elevated` for the single primary action in a context;
- `.m3-button--tonal` for secondary contained actions; and
- `.m3-button--text` for low-emphasis or tertiary actions.

The navigation bar uses `.m3-navigation-bar`, a tonal elevated and sticky container. Each
`.m3-navigation-destination` meets the touch target, uses the shared state layer behavior, and marks
the active route with semantic `aria-current="page"`. The active destination receives a rounded
primary-container indicator with both color and increased label weight.

## Bottom sheets and snackbars

`BottomSheet` is the mobile modal pattern only for filters, More navigation, consent, and tightly
scoped mobile actions. Its `purpose` type permits only those four values. It provides a labelled
modal dialog, Escape dismissal, outside dismissal, focus containment/restoration, scroll locking,
safe maximum height, and reduced-motion-compatible entry. Do not use a sheet for long documents or
multi-step forms.

`Snackbar` is reserved for transient confirmation or information. It announces politely without
moving focus, remains visible for at least four seconds, supports one concise action, and clears its
timer on unmount. It must never replace a persistent form submission success panel, receipt,
application reference, or error summary.

## Icons and reference route

The licensed icon vocabulary and prohibited categories are controlled in [ICON_POLICY.md](./ICON_POLICY.md).
The completed contrast evidence is in [CONTRAST_REVIEW.md](./CONTRAST_REVIEW.md).

During local development, `/__design-system` renders every live CSS custom property plus all
typography, surface, action, field, state, bottom-sheet, snackbar, icon, and navigation variants.
The route is tree-shaken from production builds.

Arabic-first locale ownership, API headers, metadata validation, cache partitioning, and route-safe
language switching are defined in [LOCALIZATION.md](./LOCALIZATION.md).

## Implementation rule

New UI must use semantic roles, state tokens, shape tokens, elevation tokens, type roles, and motion
tokens. Adding a raw hexadecimal component color or a decorative border requires design-system and
accessibility review.
