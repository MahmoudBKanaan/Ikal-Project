# ADR-001: Desktop-first, Mobile-friendly IFM

## Status

Accepted

## Date

2026-07-29

## Decision owner

Ikal product owner

## Related decision

[DEC-001](DECISIONS.md#dec-001-desktop-first-mobile-friendly-product-direction)

## Context

The project knowledge base records the supplied web UI prompts as mobile-first
390×844 designs and identifies desktop/tablet behavior as an open product decision.
IFM is an internal operations product whose dense tables, boards, forms, filters,
comparisons, and administrative workflows benefit from a desktop productivity surface.
The product directive resolves the open decision by requiring a desktop-first,
mobile-friendly IFM.

## Decision

Design and implement IFM desktop-first.

- Desktop is the primary layout and productivity target.
- Supported workflows remain usable on mobile through responsive reflow rather than a
  scaled-down desktop canvas.
- Navigation, tables, boards, forms, dialogs, charts, and action groups must adapt to
  available space without hiding an authorized workflow solely because of viewport
  size.
- Arabic RTL and English LTR behavior must be verified at desktop and mobile sizes.
- Responsive behavior must preserve accessible focus order, keyboard operation,
  readable content, touch-safe controls, and clear destructive-action confirmation.
- The supplied mobile visual prompts remain design input, but they do not prohibit or
  define the desktop information architecture.
- Backend permissions, scope, validation, and workflow rules remain identical across
  viewport sizes.

Exact breakpoint values belong to the implementation design system and may evolve
without changing this product decision, provided these obligations continue to hold.

## Consequences

Positive:

- Operationally dense workflows can use available desktop space.
- The same application remains usable for urgent or lightweight work on mobile.
- The prior desktop/tablet product blocker is resolved for IFM.

Tradeoffs:

- Both RTL and LTR layouts require verification across multiple viewport classes.
- Dense components need explicit responsive alternatives such as stacked records,
  overflow-safe tables, or focused detail views.
- Mobile friendliness adds acceptance criteria even though desktop remains primary.
