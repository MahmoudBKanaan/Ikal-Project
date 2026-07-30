# IFM Component Catalog

All components are neutral structural foundations until P0D-001 and P0D-002 are
approved. Storybook contains rendered English/Arabic examples and automated
accessibility checks.

| Family                  | Components and states                                                                          | Accessibility and RTL                                                                  | Usage restrictions                                                                                           |
| ----------------------- | ---------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------ |
| Responsive data         | Desktop table, mobile cards, empty state                                                       | Captioned table, header scopes, logical alignment; cards retain field labels           | Rows must already be permission/scope filtered; never merge scope caches                                     |
| Status/feedback         | Badge, scope chip, permission tag, alert, toast, banner, progress, skeleton, empty             | Live regions only for meaningful changes; progress has label/value                     | Do not infer backend state from colors or labels                                                             |
| Overlays                | Modal, confirmation, drawer, bottom sheet, popover, tooltip, menu, tabs, accordion, disclosure | Native dialog/details semantics, labelled regions, keyboard buttons, tab relationships | Sensitive dialogs close on logout/scope change; destructive actions require server authorization             |
| Collections             | Pagination, sort, filter, saved-filter placeholder, search, date range, export                 | Labelled native controls and pagination navigation                                     | Use bounded zero-based adapter and allowlists; export requires policy, permission, audit and secure delivery |
| Analytics/audit         | KPI, chart with metric table, timeline, audit detail, masked JSON summary                      | Charts require text description and equivalent table; logical timeline border          | Values are server-provided; JSON must be pre-masked and must not contain credentials/PII                     |
| Bilingual/content/files | Bilingual fields, RTL preview, rich-text wrapper, asset picker, upload progress, scan state    | Explicit `lang`/`dir`, labelled inputs and progress                                    | Never render raw HTML; server sanitizes content; files remain unusable until completion and clean scan       |

## Required states

Each consuming feature documents default, hover/focus, disabled, loading, empty,
validation, permission-limited, offline, conflict, error and success behavior. Arabic
and English stories must verify mirrored directional controls and mixed-direction
content. Touch targets, focus visibility, reduced motion and screen-reader names are
mandatory.

## Restrictions

Frontend components never authorize access, calculate authoritative financial totals,
invent workflow state, expose concealed resources, trust upload MIME/type, or treat an
export download as safe merely because a button is visible. Server 403/404/409/422/429
responses remain authoritative.
