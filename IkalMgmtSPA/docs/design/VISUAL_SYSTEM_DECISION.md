# P0D-001: Production Visual-system Approval

**Priority:** P0  
**Status:** BLOCKED — product selection required  
**Owner:** UNASSIGNED  
**Reviewer:** UNASSIGNED

## Context

The authoritative knowledge base presents three coherent visual alternatives but does
not select one for production:

1. **Ikal Heritage Premium** — warm ivory, deep olive, muted gold, sand, and charcoal;
   refined typography, restrained shadows, and subtle Saudi/Najdi geometry.
2. **Fresh Social Kitchen** — white, soft mint, emerald, coral, sunflower, and
   graphite; friendly typography and lively rounded forms.
3. **Midnight Culinary Tech** — midnight navy, deep teal, amber, cream, and slate;
   precise high-contrast typography, thin-line icons, and restrained luminous detail.

The Illustrator file does not provide a usable rendered design baseline in its
PDF-compatible preview. No theme is therefore inferred from it.

## Approval required

The Ikal product owner must select one production direction or approve a separately
documented hybrid through an ADR. Approval must include:

- named accountable owner and reviewer;
- Arabic and English typography families and licensing;
- semantic color roles with accessible light/dark and interaction states;
- spacing, sizing, radius, border, elevation, motion, iconography, and chart tokens;
- density rules for desktop operations plus responsive tablet/mobile behavior;
- component-state examples for default, hover, focus, active, selected, disabled,
  loading, empty, warning, error, destructive, and success states;
- RTL/LTR mirroring rules and mixed-direction content behavior;
- visual and accessibility validation evidence.

## Gate

Implementation may build unbranded structural foundations that do not lock in a visual
alternative, but production UI styling and DONE-004 visual baselines remain blocked
until this decision is approved. Do not merge the alternatives or select colors,
typography, imagery, or motifs by inference.
