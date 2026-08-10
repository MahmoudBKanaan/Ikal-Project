# Accessibility Evidence

Store keyboard, focus, screen-reader, contrast, scaling, touch-target, form-announcement, and approved-standard results by release.

Local mobile visual/keyboard baseline (**W-001–W-016**): primary **390×844**, nearby widths, targets, focus/traps, announcements, landmarks, associations, status text+icon, tonal hierarchy, contrast, zoom/text/diacritic clip, fixed-nav clearance, AR/EN screen-reader smoke, and **zero critical/serious** open defects. Procedures: `../../design-system/VISUAL_A11Y_ACCEPTANCE.md`. Defect gate: `A11Y_DEFECT_LOG.md`. Automated: `npm run e2e -- e2e/visual-a11y.spec.ts`, `npm run e2e -- e2e/sr-smoke.spec.ts`, `npm run accessibility`, design-token contrast tests.

