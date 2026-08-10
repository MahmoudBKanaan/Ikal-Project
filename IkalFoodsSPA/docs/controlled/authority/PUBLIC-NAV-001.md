# PUBLIC-NAV-001: Canonical Public Navigation Inventory

- Status: Adopted / Frozen
- Action: A-004
- Recorded date: 2026-08-01
- Authority: Public SPA Knowledge Base section 3.2
- Change control: Any destination, ordering, shell-assignment, active-state, or visibility change requires an approved ADR.

## Standard browsing header

The compact sticky header contains:

1. Approved Ikal mark or wordmark.
2. Visible Arabic/English control.
3. Restrained More/menu action.
4. Optional contextual title or back action when the route requires it.

The surface is ivory or lightly translucent with a one-pixel muted-gold lower keyline.

## Fixed mobile bottom navigation

The canonical order is:

1. Home
2. Brands
3. Careers
4. Contact
5. More

The active destination must not rely on color alone; use an icon, label, weight, shape, or a suitable combination.

## More inventory

More contains:

1. About
2. Services
3. FAQ
4. Privacy
5. Terms
6. Cookie preferences, only when consent functionality is enabled

## Context mapping

| Route/screen | Active navigation context |
|---|---|
| Home | Home |
| Brands | Brands |
| Brand Detail | Brands |
| Careers List | Careers |
| Job Detail | Careers |
| Contact | Contact |
| About / Services | More |
| FAQ / legal routes | More or visually neutral, subject only to the final visual treatment |

## Focused application shell

Job Application uses a focused header with back action, job/application title, language switch, and step indicator. It does not render the public bottom navigation. A sticky primary action is permitted only when safe-area and keyboard handling do not obscure fields.

