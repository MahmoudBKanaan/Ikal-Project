# Manual accessibility test record

Record one copy per release candidate and supported language, direction, browser, and
viewport combination. Automated checks are necessary but do not replace this review.

## Test context

- Release/artifact:
- Date:
- Tester:
- Browser and version:
- Operating system:
- Viewport and zoom:
- Language/direction:
- Screen reader and version:
- Route/workflow:

## Required checks

- [ ] All functionality is operable by keyboard alone.
- [ ] Focus order is logical and visible; focus is restored after dialogs.
- [ ] Landmarks, headings, labels, names, roles, and states are announced correctly.
- [ ] Validation errors identify the field, explain recovery, and are announced.
- [ ] Status changes and async results are announced without unexpected focus movement.
- [ ] Content reflows at 400% zoom without loss of essential information.
- [ ] Text and non-text contrast meet the approved WCAG target.
- [ ] Arabic RTL and English LTR reading order and directional controls are correct.
- [ ] An approved Arabic-capable screen reader pronounces Arabic labels and mixed
      Arabic/Latin identifiers intelligibly; record browser, OS, voice, and versions.
- [ ] An approved English-capable screen reader announces English labels and switches
      language appropriately for embedded Arabic content.
- [ ] Order IDs, request IDs, telephone numbers, prices, and dates have an intelligible
      reading order in both directions.
- [ ] Touch targets and spacing are usable at the supported mobile viewport.
- [ ] Motion respects reduced-motion preferences.

## Findings

| ID  | Severity | Step | Expected | Actual | Evidence | Owner | Status |
| --- | -------- | ---- | -------- | ------ | -------- | ----- | ------ |

## Sign-off

- Result: `PASS` / `FAIL`
- Reviewer:
- Linked exceptions and expiry:
