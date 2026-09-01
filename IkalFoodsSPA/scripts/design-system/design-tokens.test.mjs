import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import process from 'node:process';

import { describe, expect, it } from 'vitest';

const tokensCss = readFileSync(resolve(process.cwd(), 'src/styles/tokens.css'), 'utf8');
const globalsCss = readFileSync(resolve(process.cwd(), 'src/styles/globals.css'), 'utf8');
const bidiCss = readFileSync(resolve(process.cwd(), 'src/styles/bidi.css'), 'utf8');
const tokenPattern = /(--[\w-]+):\s*(#[0-9a-f]{6});/gi;
const tokens = new Map(
  [...tokensCss.matchAll(tokenPattern)].map(([, token, value]) => [token, value.toLowerCase()]),
);

function relativeLuminance(hex) {
  const [red, green, blue] = [1, 3, 5].map((index) => {
    const value = Number.parseInt(hex.slice(index, index + 2), 16) / 255;
    return value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4;
  });
  return 0.2126 * red + 0.7152 * green + 0.0722 * blue;
}

function contrast(foregroundToken, backgroundToken) {
  const foreground = tokens.get(foregroundToken);
  const background = tokens.get(backgroundToken);
  if (!foreground || !background) throw new Error(`Missing color role: ${foregroundToken}`);
  const lighter = Math.max(relativeLuminance(foreground), relativeLuminance(background));
  const darker = Math.min(relativeLuminance(foreground), relativeLuminance(background));
  return (lighter + 0.05) / (darker + 0.05);
}

const accessiblePairs = [
  ['--md-sys-color-on-primary', '--md-sys-color-primary'],
  ['--md-sys-color-on-primary-container', '--md-sys-color-primary-container'],
  ['--md-sys-color-on-secondary', '--md-sys-color-secondary'],
  ['--md-sys-color-on-secondary-container', '--md-sys-color-secondary-container'],
  ['--md-sys-color-on-tertiary', '--md-sys-color-tertiary'],
  ['--md-sys-color-on-tertiary-container', '--md-sys-color-tertiary-container'],
  ['--md-sys-color-on-surface', '--md-sys-color-surface'],
  ['--md-sys-color-on-surface-variant', '--md-sys-color-surface-container'],
  ['--md-sys-color-inverse-on-surface', '--md-sys-color-inverse-surface'],
  ['--md-sys-color-on-success', '--md-sys-color-success'],
  ['--md-sys-color-on-success-container', '--md-sys-color-success-container'],
  ['--md-sys-color-on-information', '--md-sys-color-information'],
  ['--md-sys-color-on-information-container', '--md-sys-color-information-container'],
  ['--md-sys-color-on-warning', '--md-sys-color-warning'],
  ['--md-sys-color-on-warning-container', '--md-sys-color-warning-container'],
  ['--md-sys-color-on-error', '--md-sys-color-error'],
  ['--md-sys-color-on-error-container', '--md-sys-color-error-container'],
  ['--md-sys-color-primary', '--md-sys-color-surface'],
  ['--md-sys-color-error', '--md-sys-color-surface-container-highest'],
];

/** W-012: logo source surfaces (ivory / sand) with charcoal text; green/gold via M3 roles. */
const heritageSourcePairs = [
  ['--ikal-ref-charcoal', '--ikal-ref-ivory'],
  ['--ikal-ref-charcoal', '--ikal-ref-sand'],
  ['--md-sys-color-on-primary', '--md-sys-color-primary'], // olive-family strong
  ['--md-sys-color-on-secondary', '--md-sys-color-secondary'], // gold-family strong
  ['--md-sys-color-on-surface', '--md-sys-color-surface'], // ivory-derived surface
];

describe('Ikal Material 3 color roles', () => {
  it('retains the approved logo-derived source palette', () => {
    expect(Object.fromEntries(tokens)).toMatchObject({
      '--ikal-ref-charcoal': '#303030',
      '--ikal-ref-gold': '#b09048',
      '--ikal-ref-ivory': '#f7f2e7',
      '--ikal-ref-olive': '#154c39',
      '--ikal-ref-sand': '#dfcfae',
    });
  });

  it('matches the reference warm-ivory and sage backgrounds across the public SPA', () => {
    expect(Object.fromEntries(tokens)).toMatchObject({
      '--md-sys-color-primary-container': '#e2eae0',
      '--md-sys-color-secondary-container': '#e9eade',
      '--md-sys-color-tertiary-container': '#eef1e8',
      '--md-sys-color-surface': '#fbf9f4',
      '--md-sys-color-surface-container-low': '#fdfbf6',
      '--md-sys-color-surface-container-highest': '#e9eae0',
    });
    expect(globalsCss).not.toContain('var(--ikal-ref-gold)');
  });

  it('strengthens every shared elevation opacity by approximately twenty percent', () => {
    for (const [level, opacity] of [
      [1, 12],
      [2, 17],
      [3, 19],
      [4, 22],
      [5, 24],
    ]) {
      expect(tokensCss).toContain(`--md-sys-elevation-level-${String(level)}: 0 `);
      expect(tokensCss).toMatch(
        new RegExp(
          `--md-sys-elevation-level-${String(level)}:[^;]*rgb\\(10 80 86 / ${String(opacity)}%\\)`,
        ),
      );
    }
  });

  it.each(accessiblePairs)('%s has WCAG AA text contrast on %s', (foreground, background) => {
    expect(contrast(foreground, background)).toBeGreaterThanOrEqual(4.5);
  });

  it.each(heritageSourcePairs)(
    'W-012 %s meets 4.5:1 on heritage/role surface %s',
    (foreground, background) => {
      expect(contrast(foreground, background)).toBeGreaterThanOrEqual(4.5);
    },
  );

  it('W-012 non-text focus and error indicators meet 3:1 on surfaces', () => {
    expect(contrast('--md-sys-color-primary', '--md-sys-color-surface')).toBeGreaterThanOrEqual(3);
    expect(
      contrast('--md-sys-color-error', '--md-sys-color-surface-container-highest'),
    ).toBeGreaterThanOrEqual(3);
  });

  it('defines reduced-motion behavior for all shared durations', () => {
    expect(tokensCss).toContain('@media (prefers-reduced-motion: reduce)');
    expect(tokensCss).toContain('--md-sys-motion-duration-medium: 0ms');
  });

  it('maps every required surface and interaction elevation', () => {
    const expectedMappings = {
      dragged: 4,
      focused: 2,
      hovered: 2,
      menu: 2,
      resting: 1,
      dialog: 5,
      sheet: 3,
      sticky: 2,
    };

    for (const [name, level] of Object.entries(expectedMappings)) {
      expect(tokensCss).toContain(
        `--ikal-elevation-${name}: var(--md-sys-elevation-level-${String(level)})`,
      );
    }
  });

  it('defines hover, focus, pressed, selected, dragged and disabled state layers', () => {
    for (const state of ['hover', 'focus', 'pressed', 'selected', 'dragged', 'disabled']) {
      expect(tokensCss).toMatch(new RegExp(`--md-sys-state-${state}-opacity: 0\\.\\d+`));
      expect(globalsCss).toContain(`var(--md-sys-state-${state}-opacity)`);
    }
  });

  it('maps rounded shapes and preserves state-only outlines', () => {
    for (const shape of ['card', 'menu', 'sheet', 'dialog', 'control']) {
      expect(tokensCss).toContain(`--ikal-shape-${shape}:`);
    }
    expect(globalsCss).toContain(':focus-visible {');
    expect(globalsCss).toContain("[aria-invalid='true']");
    expect(globalsCss).not.toMatch(/border[^:]*:\s*[^0][^;]*gold/i);
  });

  it('Z-009 / Z-010: M3 hybrid surfaces use tonal fill + elevation, not decorative borders', () => {
    expect(globalsCss).toMatch(/\.m3-surface[\s\S]*?border:\s*0;/);
    expect(globalsCss).toMatch(/\.m3-state-layer[\s\S]*?border:\s*0;/);
    expect(globalsCss).toContain('--ikal-elevation-resting');
    expect(globalsCss).toContain('var(--ikal-elevation-resting)');
    expect(globalsCss).toContain('var(--md-sys-state-hover-opacity)');
    expect(globalsCss).toContain('var(--md-sys-color-primary)');
    // Positive semantic tokens present for success/error (business UI, not rainbow decoration).
    expect(tokensCss).toMatch(/--md-sys-color-(error|primary|secondary|tertiary)/);
    expect(tokensCss).toContain('--md-sys-color-error:');
  });

  it('keeps public and focused application surfaces borderless and elevated', () => {
    expect(globalsCss).toContain('Borderless elevated Material 3 contract');
    expect(globalsCss).toMatch(
      /:where\(\.public-shell, \.application-shell\)[\s\S]*?border:\s*0;[\s\S]*?box-shadow:\s*var\(--md-sys-elevation-level-1\);/,
    );
    expect(globalsCss).not.toMatch(/border:\s*1px\s+solid/);
  });

  it('defines complete bilingual M3 typography roles', () => {
    expect(tokensCss).toContain("font-family: 'Sada Regular'");
    expect(tokensCss).toContain("url('../assets/fonts/Sada-Regular.otf')");
    expect(tokensCss).toContain("--ikal-typeface-arabic: 'Sada Regular'");
    expect(tokensCss).toContain("--md-ref-typeface-brand: 'Noto Kufi Arabic'");
    expect(tokensCss).toContain("--md-ref-typeface-plain: 'Noto Sans Arabic'");
    expect(bidiCss).toContain("html[lang='ar']");
    expect(bidiCss).toContain('font-family: var(--ikal-typeface-arabic)');
    for (const family of ['display', 'headline', 'title', 'body', 'label']) {
      for (const size of ['large', 'medium', 'small']) {
        expect(tokensCss).toContain(`--md-sys-typescale-${family}-${size}-size:`);
        expect(tokensCss).toContain(`--md-sys-typescale-${family}-${size}-line-height:`);
        expect(globalsCss).toContain(`.type-${family}-${size}`);
      }
    }
  });

  it('defines bounded premium spacing and density', () => {
    for (const token of [
      'touch-target',
      'control',
      'field',
      'navigation',
      'inline-gap',
      'content-gap',
      'section-gap',
      'page-gutter',
    ]) {
      expect(tokensCss).toMatch(new RegExp(`--ikal-(?:density|layout)-${token}:`));
    }
    expect(tokensCss).toContain('--ikal-density-touch-target: 2.75rem');
  });

  it('provides borderless filled fields with accessible states', () => {
    expect(globalsCss).toMatch(/\.m3-field__control\s*{[^}]*border:\s*0;/s);
    expect(globalsCss).toContain('.m3-field__control:focus-visible');
    expect(globalsCss).toContain('.m3-field__error');
    expect(globalsCss).toContain('.m3-field__control:disabled');
    expect(globalsCss).toContain("[aria-invalid='true']");
  });

  it('uses a full-width elevated Material 3 search bar on Careers', () => {
    expect(globalsCss).toMatch(
      /\.careers-route > \.job-search\s*{[^}]*width:\s*100%;[^}]*justify-self:\s*stretch;/s,
    );
    expect(globalsCss).toMatch(
      /\.careers-route > \.job-search \.job-search__control\s*{[^}]*border:\s*0;[^}]*border-radius:\s*var\(--md-sys-shape-corner-full\);[^}]*box-shadow:\s*var\(--md-sys-elevation-level-2\);/s,
    );
    expect(globalsCss).toMatch(
      /\.careers-route > \.job-search \.job-search__icon\s*{[^}]*font-size:\s*1\.75rem;/s,
    );
  });

  it('keeps selectable application-question legends inside their cards', () => {
    expect(globalsCss).toMatch(
      /\.job-application-route__question-card legend\s*\{[^}]*float:\s*inline-start;[^}]*inline-size:\s*100%;[^}]*max-inline-size:\s*100%;/s,
    );
    expect(globalsCss).toMatch(
      /\.job-application-route__question-prompt\s*\{[^}]*max-inline-size:\s*100%;[^}]*overflow-wrap:\s*anywhere;/s,
    );
  });

  it('aligns each service icon with its card title in a shared header row', () => {
    expect(globalsCss).toMatch(
      /\.service-card__header\s*{[^}]*display:\s*flex;[^}]*align-items:\s*center;/s,
    );
    expect(globalsCss).toMatch(/\.service-card__body\s*{[^}]*padding:\s*0;/s);
  });

  it('keeps homepage social and contact actions in one equal-size pill row', () => {
    expect(globalsCss).toMatch(
      /\.contact-social-cta \.cta-section__actions\s*{[^}]*grid-template-columns:\s*repeat\(5, minmax\(9rem, 1fr\)\);[^}]*overflow-x:\s*auto;/s,
    );
    expect(globalsCss).toMatch(
      /\.contact-social-cta \.cta-section__action\s*{[^}]*aspect-ratio:\s*4 \/ 1;[^}]*border-radius:\s*var\(--md-sys-shape-corner-full\);/s,
    );
  });

  it('gives the homepage hero a thirty-percent larger radius and high elevation', () => {
    expect(globalsCss).toMatch(
      /\.home-route__hero\s*{[^}]*border-radius:\s*2\.6rem;[^}]*box-shadow:\s*var\(--ikal-elevation-hero-high\);/s,
    );
  });

  it('gives the homepage contact card a darker ivory surface, larger radius and medium elevation', () => {
    expect(globalsCss).toMatch(
      /\.public-shell \.home-route__contact\s*{[^}]*border-radius:\s*1\.625rem;[^}]*background:\s*var\(--md-sys-color-surface-container\);[^}]*box-shadow:\s*var\(--md-sys-elevation-level-3\);/s,
    );
  });

  it('defines action hierarchy and semantic active navigation', () => {
    for (const variant of ['filled', 'elevated', 'tonal', 'text']) {
      expect(globalsCss).toContain(`.m3-button--${variant}`);
    }
    expect(globalsCss).toContain('.m3-navigation-bar');
    expect(globalsCss).toContain(".m3-navigation-destination[aria-current='page']");
    expect(globalsCss).toContain('var(--md-sys-color-primary-container)');
  });

  it('defines bottom-sheet, snackbar and local reference surfaces', () => {
    expect(globalsCss).toContain('.m3-bottom-sheet__scrim');
    expect(globalsCss).toContain('.m3-bottom-sheet');
    expect(globalsCss).toContain('.m3-snackbar');
    expect(globalsCss).toContain('.design-reference__token');
    expect(tokensCss).toContain('--ikal-bottom-sheet-max-width:');
    expect(tokensCss).toContain('--ikal-snackbar-max-width:');
  });

  it('uses logical direction for icons, progress, timelines, navigation and sheets', () => {
    expect(bidiCss).toContain("[dir='rtl'] [data-directional-icon='true']");
    expect(bidiCss).toContain('.m3-linear-progress__indicator');
    expect(bidiCss).toContain('inset-inline-start: 0');
    expect(bidiCss).toContain('border-inline-start:');
    expect(bidiCss).toContain('.m3-navigation-bar');
    expect(bidiCss).toContain('.m3-bottom-sheet');
    expect(bidiCss).toContain('unicode-bidi: isolate');
  });
});
