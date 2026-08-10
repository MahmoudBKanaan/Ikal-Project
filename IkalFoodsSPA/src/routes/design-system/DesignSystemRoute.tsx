import { BidiText } from '@shared/i18n/BidiText';
import { localizationStressCases } from '@shared/i18n/localization-stress';
import { LocalizedInstant } from '@shared/i18n/LocalizedInstant';
import {
  ApplicationStepper,
  CaptchaField,
  CVUploadField,
  FAQAccordion,
  FAQSearch,
  FormErrorSummary,
  JobCard,
  JobSearchField,
  JobStatusBadge,
  LegalDocumentReader,
  SubmitButton,
  TextSizeControls,
} from '@shared/ui';
import { BottomSheet } from '@shared/ui/BottomSheet/BottomSheet';
import { Icon } from '@shared/ui/Icon/Icon';
import { businessIconNames, iconRegistry } from '@shared/ui/Icon/icon-registry';
import { Snackbar } from '@shared/ui/Snackbar/Snackbar';
import { useCallback, useState } from 'react';

import type { BottomSheetPurpose } from '@shared/ui/BottomSheet/BottomSheet';
import type { IconName } from '@shared/ui/Icon/icon-registry';
import type { TextSizeLevel } from '@shared/ui/legal/TextSizeControls';

const surfaceVariants = ['card', 'navigation', 'sticky', 'menu', 'sheet', 'dialog'] as const;
const buttonVariants = ['filled', 'elevated', 'tonal', 'text'] as const;
const typographyFamilies = ['display', 'headline', 'title', 'body', 'label'] as const;
const typographySizes = ['large', 'medium', 'small'] as const;
const sheetPurposes: readonly BottomSheetPurpose[] = [
  'filters',
  'more-navigation',
  'consent',
  'mobile-actions',
];
const semanticStates = ['success', 'information', 'warning', 'error'] as const;
const semanticIcons = {
  error: 'error',
  information: 'information',
  success: 'success',
  warning: 'warning',
} as const satisfies Record<(typeof semanticStates)[number], IconName>;

type TokenEntry = { name: string; value: string };
type SnackbarPurpose = 'transient-confirmation' | 'transient-information';

function collectDesignTokens(): TokenEntry[] {
  const names = new Set<string>();
  const visit = (rules: CSSRuleList) => {
    for (const rule of rules) {
      if (rule instanceof CSSStyleRule) {
        for (const property of rule.style) {
          if (property.startsWith('--')) names.add(property);
        }
      }
      if ('cssRules' in rule) visit((rule as CSSRule & { cssRules: CSSRuleList }).cssRules);
    }
  };

  for (const sheet of document.styleSheets) {
    try {
      visit(sheet.cssRules);
    } catch {
      // The SPA bundles its design CSS locally; ignore unrelated inaccessible development sheets.
    }
  }

  const computed = getComputedStyle(document.documentElement);
  return [...names]
    .sort((left, right) => left.localeCompare(right))
    .map((name) => ({ name, value: computed.getPropertyValue(name).trim() }));
}

export function DesignSystemRoute() {
  const [tokens] = useState<TokenEntry[]>(() => collectDesignTokens());
  const [sheetPurpose, setSheetPurpose] = useState<BottomSheetPurpose | null>(null);
  const [snackbarPurpose, setSnackbarPurpose] = useState<SnackbarPurpose | null>(null);
  const [jobQuery, setJobQuery] = useState('');
  const [faqQuery, setFaqQuery] = useState('');
  const [textSize, setTextSize] = useState<TextSizeLevel>(0);
  const [cvPhase, setCvPhase] = useState<'idle' | 'selected' | 'clean'>('idle');
  const dismissSnackbar = useCallback(() => {
    setSnackbarPurpose(null);
  }, []);

  return (
    <main className="design-reference" id="main-content">
      <header className="design-reference__hero m3-surface" data-surface="card">
        <p className="type-label-large">Local development reference · مرجع التطوير المحلي</p>
        <h1 className="type-display-small">Ikal Heritage Premium × Material 3</h1>
        <p className="type-body-large">
          Live tokens and approved component variants. This route is excluded from production.
        </p>
      </header>

      <section aria-labelledby="type-heading" className="design-reference__section">
        <h2 className="type-headline-medium" id="type-heading">
          Typography · الخطوط
        </h2>
        <div className="design-reference__stack">
          {typographyFamilies.flatMap((family) =>
            typographySizes.map((size) => (
              <p className={`type-${family}-${size}`} key={`${family}-${size}`}>
                {family} {size} · إكال للأغذية · Ikal Foods
              </p>
            )),
          )}
        </div>
      </section>

      <section aria-labelledby="surface-heading" className="design-reference__section">
        <h2 className="type-headline-medium" id="surface-heading">
          Tonal surfaces and elevation
        </h2>
        <div className="design-reference__grid">
          {surfaceVariants.map((surface) => (
            <article
              className="design-reference__sample m3-surface"
              data-surface={surface}
              key={surface}
            >
              <h3 className="type-title-medium">{surface}</h3>
              <p className="type-body-medium">Semantic surface and elevation mapping</p>
            </article>
          ))}
        </div>
      </section>

      <section aria-labelledby="action-heading" className="design-reference__section">
        <h2 className="type-headline-medium" id="action-heading">
          Action hierarchy
        </h2>
        <div className="design-reference__row">
          {buttonVariants.map((variant) => (
            <button className={`m3-button--${variant}`} key={variant} type="button">
              {variant}
            </button>
          ))}
        </div>
      </section>

      <section aria-labelledby="field-heading" className="design-reference__section">
        <h2 className="type-headline-medium" id="field-heading">
          Filled fields
        </h2>
        <div className="design-reference__grid">
          <label className="m3-field">
            <span className="m3-field__label">Name · الاسم</span>
            <input className="m3-field__control" placeholder="Helper state" />
            <span className="m3-field__helper">Associated helper text</span>
          </label>
          <label className="m3-field">
            <span className="m3-field__label">Email · البريد الإلكتروني</span>
            <input
              aria-describedby="reference-error"
              aria-invalid="true"
              className="m3-field__control"
            />
            <span className="m3-field__error" id="reference-error">
              Explicit error indicator and text
            </span>
          </label>
          <label className="m3-field" data-disabled="true">
            <span className="m3-field__label">Disabled · معطل</span>
            <input className="m3-field__control" disabled value="Unavailable" readOnly />
            <span className="m3-field__helper">Disabled state</span>
          </label>
        </div>
      </section>

      <section aria-labelledby="state-heading" className="design-reference__section">
        <h2 className="type-headline-medium" id="state-heading">
          Semantic states
        </h2>
        <div className="design-reference__grid">
          {semanticStates.map((state) => (
            <div className="state-message" data-state={state} key={state}>
              <Icon decorative name={semanticIcons[state]} /> {state}
            </div>
          ))}
        </div>
      </section>

      <section aria-labelledby="sheet-heading" className="design-reference__section">
        <h2 className="type-headline-medium" id="sheet-heading">
          Bottom sheets and snackbar
        </h2>
        <div className="design-reference__row">
          {sheetPurposes.map((purpose) => (
            <button
              className="m3-button--tonal"
              key={purpose}
              onClick={() => {
                setSheetPurpose(purpose);
              }}
              type="button"
            >
              {purpose}
            </button>
          ))}
          {(['transient-confirmation', 'transient-information'] as const).map((purpose) => (
            <button
              className="m3-button--elevated"
              key={purpose}
              onClick={() => {
                setSnackbarPurpose(purpose);
              }}
              type="button"
            >
              {purpose}
            </button>
          ))}
        </div>
      </section>

      <section aria-labelledby="icon-heading" className="design-reference__section">
        <h2 className="type-headline-medium" id="icon-heading">
          Material Symbols Rounded — approved registry
        </h2>
        <p className="type-body-medium">
          Business set: {businessIconNames.join(', ')}. Utility and semantic symbols use the same
          licensed family.
        </p>
        <div className="design-reference__icon-grid">
          {(Object.keys(iconRegistry) as IconName[]).map((name) => (
            <figure key={name}>
              <Icon label={name} name={name} />
              <figcaption className="type-label-small">{name}</figcaption>
            </figure>
          ))}
        </div>
        <div className="design-reference__row design-reference__direction-demo">
          <span>
            <Icon decorative name="back" /> Back
          </span>
          <span>
            Continue <Icon decorative name="chevron" />
          </span>
          <span>
            <Icon decorative name="business" /> Nondirectional business icon
          </span>
        </div>
      </section>

      <section aria-labelledby="direction-heading" className="design-reference__section">
        <h2 className="type-headline-medium" id="direction-heading">
          Directional structures and isolated values
        </h2>
        <div
          aria-label="65 percent"
          aria-valuemax={100}
          aria-valuemin={0}
          aria-valuenow={65}
          className="m3-linear-progress"
          role="progressbar"
        >
          <span className="m3-linear-progress__indicator design-reference__progress" />
        </div>
        <ol className="m3-timeline">
          <li className="m3-timeline__item">Published · تم النشر</li>
          <li className="m3-timeline__item">Current step · الخطوة الحالية</li>
        </ol>
        <dl className="design-reference__bidi-values">
          <dt>Brand</dt>
          <dd>
            <BidiText kind="brand">إكال Ikal</BidiText>
          </dd>
          <dt>Email</dt>
          <dd>
            <BidiText kind="email">careers@example.test</BidiText>
          </dd>
          <dt>Phone</dt>
          <dd>
            <BidiText kind="phone">+966 50 123 4567</BidiText>
          </dd>
          <dt>URL</dt>
          <dd>
            <BidiText kind="url">https://example.test/en/careers</BidiText>
          </dd>
          <dt>Filename</dt>
          <dd>
            <BidiText kind="filename">سيرة-CV-2026.pdf</BidiText>
          </dd>
          <dt>Mixed</dt>
          <dd>
            <BidiText kind="mixed">فرع Abha HQ — مبنى B2</BidiText>
          </dd>
        </dl>
      </section>

      <section aria-labelledby="localization-stress-heading" className="design-reference__section">
        <h2 className="type-headline-medium" id="localization-stress-heading">
          Localization stress and Riyadh time
        </h2>
        <p>
          <LocalizedInstant value="2026-08-01T14:21:44Z" />
        </p>
        <div className="localization-stress">
          <p lang="ar">{localizationStressCases.longArabic}</p>
          <p lang="en">{localizationStressCases.longEnglish}</p>
          <p lang="ar">{localizationStressCases.arabicDiacritics}</p>
          <p>
            <BidiText kind="mixed">{localizationStressCases.mixedDirection}</BidiText>
          </p>
          <p>
            <BidiText kind="filename">{localizationStressCases.mixedFilename}</BidiText>
          </p>
        </div>
      </section>

      <section aria-labelledby="navigation-heading" className="design-reference__section">
        <h2 className="type-headline-medium" id="navigation-heading">
          Navigation bar
        </h2>
        <nav aria-label="Navigation example" className="m3-navigation-bar">
          <a aria-current="page" className="m3-navigation-destination" href="#navigation-heading">
            Home
          </a>
          <a className="m3-navigation-destination" href="#icon-heading">
            Brands
          </a>
          <a className="m3-navigation-destination" href="#sheet-heading">
            More
          </a>
        </nav>
      </section>

      <section aria-labelledby="feature-gallery-heading" className="design-reference__section">
        <h2 className="type-headline-medium" id="feature-gallery-heading">
          Feature component gallery · M-016–M-019
        </h2>
        <p className="type-body-medium">
          Local-only samples. See docs/design-system/COMPONENTS.md for keyboard, RTL, and state
          rules.
        </p>
        <div className="design-reference__stack">
          <JobSearchField
            clearLabel="Clear"
            label="Search jobs"
            onChange={setJobQuery}
            value={jobQuery}
          />
          <JobStatusBadge label="Open" status="OPEN" />
          <JobCard
            job={{
              id: '00000000-0000-4000-8000-000000000099',
              title: 'Kitchen team member',
              description: 'Sample published role for gallery only.',
              jobType: 'FULL_TIME',
              publishedAt: '2026-08-01T08:00:00Z',
            }}
            jobTypeLabel="Full time"
            status="OPEN"
            statusLabel="Open"
            viewLabel="View role"
          />
          <ApplicationStepper
            currentStep={2}
            progressLabel="Step 2 of 3"
            steps={[
              { id: 'personal', label: 'Personal' },
              { id: 'application', label: 'Application' },
              { id: 'review', label: 'Review' },
            ]}
          />
          <CVUploadField
            fileName={cvPhase === 'idle' ? null : 'sample-cv.pdf'}
            label="Curriculum vitae"
            onSelectFile={() => {
              setCvPhase('selected');
            }}
            phase={cvPhase === 'selected' ? 'clean' : cvPhase}
            removeLabel="Remove"
            retryLabel="Retry"
            selectLabel="Select file"
            statusLabel={cvPhase === 'idle' ? undefined : 'Ready'}
          />
          <FormErrorSummary
            errors={[{ id: 'e1', fieldId: 'sample-field', message: 'Name is required' }]}
            title="Fix the following"
          />
          <CaptchaField
            label="Verification"
            purposeText="Helps protect public forms from automated abuse."
            unavailableDescription="CAPTCHA is unavailable in this gallery sample."
            unavailableTitle="Verification unavailable"
          />
          <SubmitButton submitting={false}>Submit sample</SubmitButton>
          <TextSizeControls
            decreaseLabel="Smaller"
            increaseLabel="Larger"
            level={textSize}
            onChange={setTextSize}
            resetLabel="Reset text size"
          />
          <LegalDocumentReader
            decreaseLabel="Smaller"
            document={{
              type: 'PRIVACY_POLICY',
              version: '1.0',
              title: 'Privacy Policy (sample)',
              body: '<p>Sample published legal body for the local gallery.</p><h2 id="collect">Data collected</h2><p>Only approved text is rendered.</p>',
              publishedAt: '2026-08-01T00:00:00Z',
            }}
            increaseLabel="Larger"
            onTextSizeChange={setTextSize}
            resetLabel="Reset text size"
            textSizeLevel={textSize}
            titleHeadingLevel="h2"
            toc={[{ id: 'collect', label: 'Data collected' }]}
            tocLabel="On this page"
          />
          <FAQSearch
            clearLabel="Clear"
            label="Search FAQ"
            onChange={setFaqQuery}
            value={faqQuery}
          />
          <FAQAccordion
            items={[
              {
                id: 'faq-1',
                question: 'How do I contact Ikal?',
                answerHtml: '<p>Use the public Contact page. Do not invent phone numbers.</p>',
              },
              {
                id: 'faq-2',
                question: 'Where are careers listed?',
                answerHtml: '<p>Only active published jobs appear on Careers.</p>',
              },
            ].filter((item) =>
              faqQuery
                ? item.question.toLowerCase().includes(faqQuery.toLowerCase())
                : true,
            )}
          />
        </div>
      </section>

      <section aria-labelledby="token-heading" className="design-reference__section">
        <h2 className="type-headline-medium" id="token-heading">
          Live token inventory ({tokens.length})
        </h2>
        <div className="design-reference__token-list">
          {tokens.map(({ name, value }) => (
            <div className="design-reference__token" key={name}>
              {name.includes('color') || name.includes('-ref-') ? (
                <span
                  aria-hidden="true"
                  className="design-reference__swatch"
                  style={{ background: `var(${name})` }}
                />
              ) : null}
              <code>{name}</code>
              <output>{value}</output>
            </div>
          ))}
        </div>
      </section>

      <BottomSheet
        closeLabel="Close · إغلاق"
        onClose={() => {
          setSheetPurpose(null);
        }}
        open={sheetPurpose !== null}
        purpose={sheetPurpose ?? 'mobile-actions'}
        title={`${sheetPurpose ?? ''} sheet`}
      >
        <p>
          This modal surface traps focus, closes with Escape, restores focus, and locks background
          scrolling.
        </p>
        <button
          className="m3-button--filled"
          onClick={() => {
            setSheetPurpose(null);
          }}
          type="button"
        >
          Done
        </button>
      </BottomSheet>

      <Snackbar
        action={
          <button className="m3-button--text" onClick={dismissSnackbar} type="button">
            Dismiss
          </button>
        }
        message={
          snackbarPurpose === 'transient-information'
            ? 'Transient information'
            : 'Transient action confirmed'
        }
        onDismiss={dismissSnackbar}
        open={snackbarPurpose !== null}
        purpose={snackbarPurpose ?? 'transient-confirmation'}
      />
    </main>
  );
}
