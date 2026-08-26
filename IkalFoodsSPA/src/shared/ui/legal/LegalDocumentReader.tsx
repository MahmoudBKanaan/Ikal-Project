import { LocalizedInstant } from '@shared/i18n/LocalizedInstant';
import { classNames } from '@shared/ui/class-names';
import { SafeHtml } from '@shared/ui/content/SafeHtml';
import { useEffect, useMemo } from 'react';

import { TextSizeControls, type TextSizeLevel } from './TextSizeControls';

import type { PublicLegalDocumentResponse } from '@shared/api/generated/types.gen';
import type { ReactNode } from 'react';

export type LegalTocItem = Readonly<{
  id: string;
  label: string;
}>;

export type LegalDocumentReaderProps = {
  className?: string;
  document: PublicLegalDocumentResponse;
  /** Optional pre-processed body (e.g. heading ids injected). Defaults to document.body. */
  bodyHtml?: string;
  decreaseLabel: string;
  increaseLabel: string;
  resetLabel: string;
  tocLabel: string;
  textSizeLevel: TextSizeLevel;
  onTextSizeChange: (level: TextSizeLevel) => void;
  /** Optional TOC derived from published headings / approved anchors. */
  toc?: readonly LegalTocItem[];
  relatedLinks?: ReactNode;
  downloadControl?: ReactNode;
  printControl?: ReactNode;
  /** Whether to render text-size and document action controls. */
  showToolbar?: boolean;
  /** T-005: focus target after deep-link navigation. */
  deepLinkHash?: string;
  versionLabel?: string;
  publishedLabel?: string;
  /**
   * Heading level for the document title. Public legal routes use `h1` (one page h1).
   * Nested demos (design-system gallery) should use `h2` so the page keeps a single h1 (W-008).
   */
  titleHeadingLevel?: 'h1' | 'h2';
};

/**
 * Legal reader: tonal metadata, elevated mobile TOC, text size, safe body (T-003–T-005).
 * No decorative borders — surface-tone cards only.
 */
export function LegalDocumentReader({
  bodyHtml,
  className,
  decreaseLabel,
  deepLinkHash,
  document: legalDocument,
  downloadControl,
  increaseLabel,
  onTextSizeChange,
  printControl,
  publishedLabel,
  relatedLinks,
  resetLabel,
  showToolbar = true,
  textSizeLevel,
  toc = [],
  tocLabel,
  titleHeadingLevel = 'h1',
  versionLabel,
}: LegalDocumentReaderProps) {
  const title = legalDocument.title?.trim() ?? legalDocument.type ?? 'Document';
  const body = bodyHtml ?? legalDocument.body;
  const TitleTag = titleHeadingLevel;

  const sizeClass = useMemo(() => `legal-reader--size-${String(textSizeLevel)}`, [textSizeLevel]);

  // T-005: deep-link focus on hash target (heading/section).
  useEffect(() => {
    const raw = deepLinkHash?.replace(/^#/u, '').trim();
    if (!raw) return;
    const target = document.getElementById(raw);
    if (!target) return;
    if (!target.hasAttribute('tabindex')) {
      target.setAttribute('tabindex', '-1');
    }
    target.scrollIntoView({ block: 'start', behavior: 'smooth' });
    target.focus({ preventScroll: true });
  }, [deepLinkHash, body]);

  return (
    <article
      className={classNames('legal-reader', sizeClass, className)}
      data-legal-type={legalDocument.type}
      data-testid="legal-document-reader"
    >
      <header className="legal-reader__header">
        <TitleTag className="legal-reader__title type-headline-large" id="legal-document-title">
          {title}
        </TitleTag>

        {/* T-004: M3 tonal legal metadata cards — no decorative borders. */}
        <div className="legal-reader__meta-grid" data-testid="legal-document-meta">
          {legalDocument.version ? (
            <div className="legal-reader__meta-card m3-surface-tone m3-surface-tone--container-low">
              <p className="type-label-medium">{versionLabel ?? 'Version'}</p>
              <p className="type-title-small">v{legalDocument.version}</p>
            </div>
          ) : null}
          {legalDocument.publishedAt ? (
            <div className="legal-reader__meta-card m3-surface-tone m3-surface-tone--container-low">
              <p className="type-label-medium">{publishedLabel ?? 'Published'}</p>
              <p className="type-title-small">
                <LocalizedInstant value={legalDocument.publishedAt} />
              </p>
            </div>
          ) : null}
        </div>

        {showToolbar ? (
          <div className="legal-reader__toolbar" data-testid="legal-document-toolbar">
            <TextSizeControls
              decreaseLabel={decreaseLabel}
              increaseLabel={increaseLabel}
              level={textSizeLevel}
              onChange={onTextSizeChange}
              resetLabel={resetLabel}
            />
            <div className="legal-reader__actions">
              {printControl}
              {downloadControl}
            </div>
          </div>
        ) : null}
      </header>

      {/* T-004: elevated mobile navigation (TOC) without decorative borders. */}
      {toc.length > 0 ? (
        <nav
          aria-label={tocLabel}
          className="legal-reader__toc m3-surface-tone m3-surface-tone--container-high legal-reader__toc--elevated"
          data-testid="legal-document-toc"
        >
          <p className="type-label-large legal-reader__toc-title">{tocLabel}</p>
          <ol>
            {toc.map((item) => (
              <li key={item.id}>
                <a className="legal-reader__toc-link m3-state-layer" href={`#${item.id}`}>
                  {item.label}
                </a>
              </li>
            ))}
          </ol>
        </nav>
      ) : null}

      <div className="legal-reader__body" data-testid="legal-document-body">
        {body?.includes('<') ? (
          <SafeHtml baseHeadingLevel={2} demoteHeadings html={body} />
        ) : body ? (
          <p className="type-body-large legal-reader__plain">{body}</p>
        ) : null}
      </div>

      {relatedLinks ? (
        <footer className="legal-reader__related m3-surface-tone m3-surface-tone--container-low">
          {relatedLinks}
        </footer>
      ) : null}
    </article>
  );
}
