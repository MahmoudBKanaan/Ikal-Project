import { expect, test, type Page } from '@playwright/test';

/** W-001 primary baseline; W-002 nearby mobile widths. */
const VIEWPORTS = {
  primary: { width: 390, height: 844 },
  small: { width: 360, height: 800 },
  large: { width: 430, height: 932 },
} as const;

const MIN_TARGET_PX = 44;

async function assertNoHorizontalOverflow(page: Page, maxWidth: number): Promise<void> {
  const scrollWidth = await page.evaluate(() => document.documentElement.scrollWidth);
  expect(scrollWidth).toBeLessThanOrEqual(maxWidth + 1);
}

async function isPublicShellReady(page: Page): Promise<boolean> {
  return page
    .locator('[data-shell="public"]')
    .isVisible()
    .catch(() => false);
}

/** Design-system gallery only — not the generic route error boundary h1. */
async function gotoDesignSystem(page: Page): Promise<void> {
  await page.goto('/__design-system');
  // Gallery also embeds a sample legal h1; match the page title explicitly.
  await expect(page.getByRole('heading', { name: /Ikal Heritage Premium/i })).toBeVisible({
    timeout: 15_000,
  });
  await expect(page.getByRole('heading', { name: /Live token inventory/i })).toBeVisible();
}

/**
 * Measures visible interactive targets. Skips zero-size, aria-hidden, and
 * visually hidden file inputs that are operated via a labelled control.
 */
async function collectUndersizedTargets(
  page: Page,
): Promise<readonly { label: string; width: number; height: number }[]> {
  return page.evaluate((minSize) => {
    const selector = [
      'a[href]',
      'button:not([disabled])',
      '[role="button"]:not([aria-disabled="true"])',
      '[role="menuitem"]',
      '[role="switch"]',
      '[role="checkbox"]',
      'select:not([disabled])',
      'textarea:not([disabled])',
      'input:not([disabled]):not([type="hidden"])',
      '.m3-navigation-destination',
    ].join(', ');

    const isHidden = (element: Element): boolean => {
      if (element.closest('[aria-hidden="true"]')) return true;
      const style = getComputedStyle(element);
      if (style.display === 'none' || style.visibility === 'hidden' || style.opacity === '0') {
        return true;
      }
      if (element instanceof HTMLInputElement && element.type === 'file') {
        const rect = element.getBoundingClientRect();
        if (rect.width < 8 || rect.height < 8) return true;
      }
      return false;
    };

    const undersized: { label: string; width: number; height: number }[] = [];
    for (const element of document.querySelectorAll(selector)) {
      if (isHidden(element)) continue;
      const rect = element.getBoundingClientRect();
      if (rect.width <= 0 || rect.height <= 0) continue;
      if (rect.bottom < -40) continue;

      const width = Math.round(rect.width * 10) / 10;
      const height = Math.round(rect.height * 10) / 10;
      if (width + 0.5 < minSize || height + 0.5 < minSize) {
        const label =
          element.getAttribute('aria-label') ||
          element.getAttribute('data-destination') ||
          element.textContent?.trim().slice(0, 48) ||
          element.tagName;
        undersized.push({ label, width, height });
      }
    }
    return undersized;
  }, MIN_TARGET_PX);
}

/**
 * Keyboard focus so :focus-visible matches (programmatic focus often does not).
 */
async function focusVisibleOutline(
  page: Page,
  locator: ReturnType<Page['locator']>,
): Promise<{ outlineStyle: string; outlineWidth: string }> {
  await locator.scrollIntoViewIfNeeded();
  await locator.focus();
  // Re-enter via keyboard so UA applies :focus-visible.
  await page.keyboard.press('Shift+Tab');
  await page.keyboard.press('Tab');
  await expect(locator).toBeFocused();
  return locator.evaluate((element) => {
    const style = getComputedStyle(element);
    return {
      outlineStyle: style.outlineStyle,
      outlineWidth: style.outlineWidth,
    };
  });
}

test.describe('W-001 primary visual baseline 390×844', () => {
  test.use({ viewport: VIEWPORTS.primary });

  test('@a11y design-system gallery is the primary visual baseline surface', async ({ page }) => {
    await gotoDesignSystem(page);
    await assertNoHorizontalOverflow(page, VIEWPORTS.primary.width);
    expect(page.viewportSize()).toEqual(VIEWPORTS.primary);
  });

  test('@a11y public home has no horizontal overflow when the public shell mounts', async ({
    page,
  }) => {
    await page.goto('/');
    if (!(await isPublicShellReady(page))) {
      test.skip(
        true,
        'Public shell not available (local API/runtime error) — design-system baseline still covers W-001 layout.',
      );
      return;
    }
    await assertNoHorizontalOverflow(page, VIEWPORTS.primary.width);
  });
});

test.describe('W-002 nearby small and large mobile widths', () => {
  for (const [name, viewport] of [
    ['small-360', VIEWPORTS.small],
    ['large-430', VIEWPORTS.large],
  ] as const) {
    test(`@a11y design-system fits ${name} (${viewport.width}×${viewport.height})`, async ({
      page,
    }) => {
      await page.setViewportSize(viewport);
      await gotoDesignSystem(page);
      await assertNoHorizontalOverflow(page, viewport.width);
      const undersized = await collectUndersizedTargets(page);
      expect(undersized, `undersized targets on design-system @ ${name}`).toEqual([]);
    });
  }
});

test.describe('W-003 touch targets ≥ 44×44', () => {
  test.use({ viewport: VIEWPORTS.primary });

  test('@a11y interactive targets on design-system meet 44 CSS px minimum', async ({ page }) => {
    await gotoDesignSystem(page);
    const undersized = await collectUndersizedTargets(page);
    expect(undersized).toEqual([]);
  });
});

test.describe('W-004 visible keyboard focus without decorative borders', () => {
  test.use({ viewport: VIEWPORTS.primary });

  test('@a11y focus-visible outline is present on gallery actions and fields', async ({ page }) => {
    await gotoDesignSystem(page);

    const filledButton = page.getByRole('button', { name: 'filled', exact: true });
    await filledButton.scrollIntoViewIfNeeded();
    await expect(filledButton).toBeVisible();
    const buttonFocus = await focusVisibleOutline(page, filledButton);
    expect(buttonFocus.outlineStyle).not.toBe('none');
    expect(Number.parseFloat(buttonFocus.outlineWidth)).toBeGreaterThan(0);

    const field = page.locator('.m3-field__control').first();
    await field.scrollIntoViewIfNeeded();
    await expect(field).toBeVisible();
    const fieldFocus = await focusVisibleOutline(page, field);
    expect(fieldFocus.outlineStyle).not.toBe('none');
    expect(Number.parseFloat(fieldFocus.outlineWidth)).toBeGreaterThan(0);

    const borderWidth = await filledButton.evaluate(
      (element) => getComputedStyle(element).borderWidth,
    );
    const borderStyle = await filledButton.evaluate(
      (element) => getComputedStyle(element).borderStyle,
    );
    expect(
      borderStyle === 'none' || borderWidth === '0px' || Number.parseFloat(borderWidth) <= 1,
    ).toBe(true);
  });
});

test.describe('W-005 focus order RTL and LTR', () => {
  test.use({ viewport: VIEWPORTS.primary });

  test('@a11y navigation example DOM order is stable; layout mirrors with dir', async ({
    page,
  }) => {
    await gotoDesignSystem(page);
    const navigation = page.getByRole('navigation', { name: 'Navigation example' });
    await navigation.scrollIntoViewIfNeeded();
    await expect(navigation).toBeVisible();

    const labels = await navigation
      .locator('.m3-navigation-destination')
      .evaluateAll((elements) => elements.map((element) => element.textContent?.trim() ?? ''));
    expect(labels.length).toBeGreaterThanOrEqual(3);
    const rtlDomOrder = [...labels];

    const rtlXs = await navigation
      .locator('.m3-navigation-destination')
      .evaluateAll((elements) => elements.map((element) => element.getBoundingClientRect().x));
    expect(rtlXs[0]).toBeGreaterThan(rtlXs[rtlXs.length - 1] ?? Number.NEGATIVE_INFINITY);

    await page.evaluate(() => {
      document.documentElement.dir = 'ltr';
    });

    const ltrLabels = await navigation
      .locator('.m3-navigation-destination')
      .evaluateAll((elements) => elements.map((element) => element.textContent?.trim() ?? ''));
    expect(ltrLabels).toEqual(rtlDomOrder);

    const ltrXs = await navigation
      .locator('.m3-navigation-destination')
      .evaluateAll((elements) => elements.map((element) => element.getBoundingClientRect().x));
    expect(ltrXs[0]).toBeLessThan(ltrXs[ltrXs.length - 1] ?? Number.POSITIVE_INFINITY);
  });
});

test.describe('W-006 no keyboard traps on overlays and disclosures', () => {
  test.use({ viewport: VIEWPORTS.primary });

  test('@a11y design-system bottom sheet Tab-cycles and Escape dismisses', async ({ page }) => {
    await gotoDesignSystem(page);
    const openSheet = page.getByRole('button', { name: 'mobile-actions', exact: true });
    await openSheet.scrollIntoViewIfNeeded();
    await expect(openSheet).toBeVisible();
    await openSheet.click();

    const sheet = page.getByRole('dialog', { name: /mobile-actions sheet/i });
    await expect(sheet).toBeVisible();

    const focusedInside: boolean[] = [];
    for (let step = 0; step < 6; step += 1) {
      await page.keyboard.press('Tab');
      focusedInside.push(
        await page.evaluate(() => {
          const dialog = document.querySelector('[role="dialog"]');
          return Boolean(
            dialog && document.activeElement && dialog.contains(document.activeElement),
          );
        }),
      );
    }
    expect(focusedInside.every(Boolean)).toBe(true);

    await page.keyboard.press('Escape');
    await expect(page.getByRole('dialog')).toHaveCount(0);
  });

  test('@a11y FAQ accordion on design-system does not trap keyboard', async ({ page }) => {
    await gotoDesignSystem(page);
    const triggers = page.locator('.faq-accordion__trigger');
    await expect(triggers.first()).toBeVisible({ timeout: 10_000 });
    await triggers.first().scrollIntoViewIfNeeded();
    await triggers.first().focus();
    await page.keyboard.press('Enter');
    await expect(triggers.first()).toHaveAttribute('aria-expanded', 'true');

    await page.keyboard.press('Tab');
    const stillOnFirst = await triggers
      .first()
      .evaluate((element) => document.activeElement === element);
    expect(stillOnFirst).toBe(false);
  });

  test('@a11y public More sheet Escape restore when public shell is available', async ({
    page,
  }) => {
    await page.goto('/');
    if (!(await isPublicShellReady(page))) {
      test.skip(true, 'Public shell not available — design-system sheet covers W-006 trap/Escape.');
      return;
    }

    const moreButton = page
      .getByRole('navigation', { name: /التنقل الرئيسي|Main navigation/i })
      .getByRole('button', { name: /المزيد|More/i });
    await moreButton.focus();
    await moreButton.press('Enter');
    await expect(page.getByRole('dialog').first()).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(page.getByRole('dialog')).toHaveCount(0);
    await expect(moreButton).toBeFocused();
  });
});

test.describe('W-007 intentional focus and announcements', () => {
  test.use({ viewport: VIEWPORTS.primary });

  test('@a11y form error summary is focusable alert and state panels announce', async ({
    page,
  }) => {
    await gotoDesignSystem(page);

    const summary = page.locator('.form-error-summary').first();
    await summary.scrollIntoViewIfNeeded();
    await expect(summary).toHaveAttribute('role', 'alert');
    await expect(summary).toHaveAttribute('tabindex', '-1');
    // Auto-focus after mount when errors exist (M-018 / W-007).
    await expect(summary).toBeFocused();

    const errorLink = summary.locator('a.form-error-summary__link').first();
    await expect(errorLink).toHaveAttribute('href', /^#/u);

    for (const state of ['success', 'information', 'warning', 'error'] as const) {
      const message = page.locator(`.state-message[data-state="${state}"]`).first();
      await message.scrollIntoViewIfNeeded();
      await expect(message).toBeVisible();
      // Text content required (color alone is insufficient — W-010 also covers icon pairing).
      await expect(message).not.toHaveText(/^\s*$/u);
    }
  });

  test('@a11y route navigation focuses the destination h1 when public shell is available', async ({
    page,
  }) => {
    await page.goto('/');
    if (!(await isPublicShellReady(page))) {
      test.skip(
        true,
        'Public shell not available — RouteFocusManager covered by routes-shells when API is up.',
      );
      return;
    }

    await page
      .getByRole('navigation', { name: /التنقل الرئيسي|Main navigation/i })
      .getByRole('link', { name: /العلامات|Brands/i })
      .click();
    const heading = page.getByRole('heading', { level: 1 }).first();
    await expect(heading).toBeVisible();
    await expect(heading).toBeFocused();
  });
});

test.describe('W-008 landmarks, headings, links and buttons', () => {
  test.use({ viewport: VIEWPORTS.primary });

  test('@a11y design-system has one page h1 and ordered section headings', async ({ page }) => {
    await gotoDesignSystem(page);

    const h1Count = await page.locator('h1').count();
    expect(h1Count).toBe(1);
    await expect(page.getByRole('heading', { level: 1 })).toContainText(/Ikal Heritage Premium/i);

    // Nested legal sample must not introduce a second h1 (titleHeadingLevel=h2).
    await expect(page.locator('#legal-document-title')).toHaveJSProperty('tagName', 'H2');

    const levels = await page.evaluate(() =>
      [...document.querySelectorAll('h1, h2, h3, h4, h5, h6')].map((node) =>
        Number(node.tagName.slice(1)),
      ),
    );
    expect(levels[0]).toBe(1);
    for (let index = 1; index < levels.length; index += 1) {
      const previous = levels[index - 1] ?? 1;
      const current = levels[index] ?? 1;
      // Allow same level or step down/up by 1; forbid jumps greater than +1 from previous.
      expect(current - previous).toBeLessThanOrEqual(1);
    }
  });

  test('@a11y public shell exposes main landmark and nav when available', async ({ page }) => {
    await page.goto('/');
    if (!(await isPublicShellReady(page))) {
      test.skip(true, 'Public shell not available');
      return;
    }

    await expect(page.locator('main#main-content, #main-content').first()).toBeVisible();
    await expect(
      page.getByRole('navigation', { name: /التنقل الرئيسي|Main navigation/i }),
    ).toBeVisible();
    const pageHeading = page.locator('h1');
    await expect(pageHeading).toHaveCount(1);
    await expect(pageHeading).toBeVisible();
  });
});

test.describe('W-009 programmatic associations', () => {
  test.use({ viewport: VIEWPORTS.primary });

  test('@a11y fields, errors, progress, and consent associations on design-system', async ({
    page,
  }) => {
    await gotoDesignSystem(page);

    // Gallery filled-fields sample (explicit error association — W-009).
    const errorText = page.locator('#reference-error');
    await errorText.scrollIntoViewIfNeeded();
    await expect(errorText).toBeVisible();
    await expect(errorText).toContainText(/error|خطأ|Explicit/i);

    const invalidControl = page.locator('[aria-describedby="reference-error"]');
    await expect(invalidControl).toHaveAttribute('aria-invalid', 'true');
    await expect(invalidControl).toHaveClass(/m3-field__control/);

    // Gallery wraps the control in a label.m3-field (htmlFor-style association via nesting).
    await expect(page.locator('label.m3-field').first()).toBeVisible();

    // Form error summary links jump to field ids.
    const summaryLink = page.locator('.form-error-summary__link').first();
    await expect(summaryLink).toHaveAttribute('href', '#sample-field');

    const progress = page.getByRole('progressbar', { name: '65 percent' });
    await expect(progress).toHaveAttribute('aria-valuenow', '65');
    await expect(progress).toHaveAttribute('aria-valuemin', '0');
    await expect(progress).toHaveAttribute('aria-valuemax', '100');

    const stepProgress = page.getByRole('progressbar', { name: /Step 2 of 3/i });
    await expect(stepProgress).toHaveAttribute('aria-valuenow', '2');
    await expect(stepProgress).toHaveAttribute('aria-valuemax', '3');
  });
});

test.describe('W-010 status uses text and icons beyond color', () => {
  test.use({ viewport: VIEWPORTS.primary });

  test('@a11y semantic state messages and badges include icon plus text', async ({ page }) => {
    await gotoDesignSystem(page);

    for (const state of ['success', 'information', 'warning', 'error'] as const) {
      const message = page.locator(`.state-message[data-state="${state}"]`).first();
      await message.scrollIntoViewIfNeeded();
      await expect(
        message.locator('.material-symbols-rounded, .ikal-icon, [class*="icon"]').first(),
      ).toBeVisible();
      const text = (await message.innerText()).trim();
      expect(text.length).toBeGreaterThan(0);
      expect(text.toLowerCase()).toContain(state);
    }

    // Non-neutral badges pair default tone icons with labels.
    const badges = page.locator(
      '.m3-badge[data-tone="success"], .m3-status-label[data-tone="success"]',
    );
    if ((await badges.count()) > 0) {
      const badge = badges.first();
      await expect(badge.locator('.m3-badge__label, .m3-status-label')).toBeVisible();
      await expect(badge.locator('.material-symbols-rounded').first()).toBeVisible();
    }
  });
});

test.describe('W-011 tonal surfaces and elevation without persistent borders', () => {
  test.use({ viewport: VIEWPORTS.primary });

  test('@a11y gallery surfaces use elevation tokens and zero decorative borders', async ({
    page,
  }) => {
    await gotoDesignSystem(page);

    const surfaces = page.locator('.m3-surface[data-surface]');
    const count = await surfaces.count();
    expect(count).toBeGreaterThanOrEqual(4);

    for (let index = 0; index < count; index += 1) {
      const surface = surfaces.nth(index);
      const kind = await surface.getAttribute('data-surface');
      const styles = await surface.evaluate((element) => {
        const computed = getComputedStyle(element);
        return {
          borderTopWidth: computed.borderTopWidth,
          borderStyle: computed.borderTopStyle,
          boxShadow: computed.boxShadow,
          backgroundImage: computed.backgroundImage,
        };
      });
      expect(
        styles.borderStyle === 'none' || styles.borderTopWidth === '0px',
        `surface ${kind} must not use a persistent decorative border`,
      ).toBe(true);
      if (
        kind === 'card' ||
        kind === 'sheet' ||
        kind === 'dialog' ||
        kind === 'menu' ||
        kind === 'sticky' ||
        kind === 'navigation'
      ) {
        expect(styles.boxShadow === 'none' ? '' : styles.boxShadow).not.toBe('');
      }
    }
  });
});

test.describe('W-012 contrast requirements (token suite is authoritative)', () => {
  test.use({ viewport: VIEWPORTS.primary });

  test('@a11y design-system semantic surfaces expose readable on-container colors', async ({
    page,
  }) => {
    await gotoDesignSystem(page);
    // Runtime smoke: on-container text tokens resolve to non-transparent colors on state samples.
    for (const state of ['success', 'information', 'warning', 'error'] as const) {
      const message = page.locator(`.state-message[data-state="${state}"]`).first();
      const colors = await message.evaluate((element) => {
        const computed = getComputedStyle(element);
        return { color: computed.color, background: computed.backgroundColor };
      });
      expect(colors.color).not.toMatch(/rgba?\(\s*0,\s*0,\s*0,\s*0\s*\)/u);
      expect(colors.background).not.toMatch(/rgba?\(\s*0,\s*0,\s*0,\s*0\s*\)/u);
    }
  });
});

test.describe('W-013 zoom, text size, diacritics, mixed-direction no clip', () => {
  test.use({ viewport: VIEWPORTS.primary });

  test('@a11y localization stress fixtures do not clip at baseline and 150% zoom', async ({
    page,
  }) => {
    await gotoDesignSystem(page);
    const stressItems = page.locator('.localization-stress > *');
    await expect(stressItems).toHaveCount(5);

    const assertFixturesNoClip = async () => {
      const clipping = await stressItems.evaluateAll((elements) =>
        elements.map((element) => ({
          clientWidth: element.clientWidth,
          scrollWidth: element.scrollWidth,
          clientHeight: element.clientHeight,
          scrollHeight: element.scrollHeight,
        })),
      );
      for (const item of clipping) {
        expect(item.scrollWidth).toBeLessThanOrEqual(item.clientWidth + 1);
        // Diacritics may grow line boxes slightly; allow 2px vertical slack.
        expect(item.scrollHeight).toBeLessThanOrEqual(item.clientHeight + 2);
      }
    };

    await assertFixturesNoClip();
    await assertNoHorizontalOverflow(page, VIEWPORTS.primary.width);

    // Text-size increase (~150% root) approximates browser text zoom (W-013).
    // Fixtures must still not clip; page may reflow vertically and grow in height.
    await page.evaluate(() => {
      document.documentElement.style.fontSize = '150%';
    });
    await assertFixturesNoClip();
    // Prefer client-relative overflow (layout boxes) over a fixed 390 CSS width after rem scale.
    const fixtureOverflow = await page.evaluate(() => {
      const root = document.querySelector('.localization-stress');
      if (!root) return 0;
      return Math.max(0, root.scrollWidth - root.clientWidth);
    });
    expect(fixtureOverflow).toBeLessThanOrEqual(1);
    await page.evaluate(() => {
      document.documentElement.style.fontSize = '';
    });
  });

  test('@a11y legal text-size controls keep sample body readable without page overflow', async ({
    page,
  }) => {
    await gotoDesignSystem(page);
    const larger = page.getByRole('button', { name: /Larger|أكبر|increase/i }).first();
    if ((await larger.count()) === 0) {
      test.skip(true, 'Text size controls not found on gallery');
      return;
    }
    await larger.scrollIntoViewIfNeeded();
    await larger.click();
    await larger.click();
    await assertNoHorizontalOverflow(page, VIEWPORTS.primary.width);
    const reader = page.getByTestId('legal-document-reader');
    await expect(reader).toBeVisible();
    const overflow = await reader.evaluate((element) => element.scrollWidth - element.clientWidth);
    expect(overflow).toBeLessThanOrEqual(1);
  });
});

test.describe('W-014 fixed navigation and sticky clearance', () => {
  test.use({ viewport: VIEWPORTS.primary });

  test('@a11y public shell padding clears fixed bottom navigation', async ({ page }) => {
    await page.goto('/');
    if (!(await isPublicShellReady(page))) {
      test.skip(true, 'Public shell not available');
      return;
    }

    const metrics = await page.evaluate(() => {
      const shell = document.querySelector<HTMLElement>('.public-shell');
      const navigation = document.querySelector<HTMLElement>('.public-bottom-nav');
      const main = document.querySelector<HTMLElement>('#main-content, main');
      if (!shell || !navigation) return null;
      const navBox = navigation.getBoundingClientRect();
      const paddingBottom = Number.parseFloat(getComputedStyle(shell).paddingBottom) || 0;
      const mainBox = main?.getBoundingClientRect();
      return {
        navHeight: navBox.height,
        paddingBottom,
        mainBottom: mainBox?.bottom ?? 0,
        navTop: navBox.top,
        viewportHeight: window.innerHeight,
      };
    });

    expect(metrics).not.toBeNull();
    if (!metrics) return;
    expect(metrics.paddingBottom + 0.5).toBeGreaterThanOrEqual(metrics.navHeight);
    // Main content bottom edge should sit above the fixed nav top (with padding slack).
    expect(metrics.mainBottom).toBeLessThanOrEqual(metrics.navTop + 1);
  });

  test('@a11y shortened viewport (keyboard simulation) keeps bottom nav from covering main padding', async ({
    page,
  }) => {
    await page.goto('/');
    if (!(await isPublicShellReady(page))) {
      test.skip(true, 'Public shell not available');
      return;
    }

    // Simulate software keyboard reducing visual viewport height.
    await page.setViewportSize({ width: 390, height: 480 });
    const clearance = await page.evaluate(() => {
      const shell = document.querySelector<HTMLElement>('.public-shell');
      const navigation = document.querySelector<HTMLElement>('.public-bottom-nav');
      if (!shell || !navigation) return null;
      return {
        navHeight: navigation.getBoundingClientRect().height,
        paddingBottom: Number.parseFloat(getComputedStyle(shell).paddingBottom) || 0,
      };
    });
    expect(clearance).not.toBeNull();
    if (!clearance) return;
    expect(clearance.paddingBottom + 0.5).toBeGreaterThanOrEqual(clearance.navHeight);
  });

  test('@a11y application shell has no public bottom nav and padded route region', async ({
    page,
  }) => {
    await page.goto('/careers/55931763-22d3-28ff-7388-f7893b99a244/apply');
    const application = page.locator('[data-shell="application"]');
    if (!(await application.isVisible().catch(() => false))) {
      test.skip(true, 'Application shell not available without published job');
      return;
    }
    await expect(page.locator('.public-bottom-nav')).toHaveCount(0);
    const padding = await page.locator('.application-shell__route').evaluate((element) => {
      const style = getComputedStyle(element);
      return Number.parseFloat(style.paddingBottom) || 0;
    });
    expect(padding).toBeGreaterThanOrEqual(16);
  });
});

test.describe('W-016 severity gate (design-system baseline)', () => {
  test.use({ viewport: VIEWPORTS.primary });

  test('@a11y design-system has zero critical/serious axe violations', async ({ page }) => {
    const AxeBuilder = (await import('@axe-core/playwright')).default;
    await gotoDesignSystem(page);
    const results = await new AxeBuilder({ page }).analyze();
    const blocking = results.violations.filter(
      (violation) => violation.impact === 'critical' || violation.impact === 'serious',
    );
    expect(blocking, JSON.stringify(blocking.map((item) => item.id))).toEqual([]);
  });
});
