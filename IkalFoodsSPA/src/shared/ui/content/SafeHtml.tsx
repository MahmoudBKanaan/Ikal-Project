import { classNames } from '@shared/ui/class-names';

import { sanitizePublishedHtml, type SanitizePublishedHtmlOptions } from './safe-html';

export type SafeHtmlProps = SanitizePublishedHtmlOptions & {
  className?: string;
  html: string | null | undefined;
  /** Semantic wrapper; default div for block content. */
  as?: 'div' | 'section' | 'article';
};

/** Renders sanitized published HTML only (M-011). */
export function SafeHtml({
  as: Component = 'div',
  baseHeadingLevel,
  className,
  demoteHeadings = true,
  html,
}: SafeHtmlProps) {
  const clean = sanitizePublishedHtml(html, { baseHeadingLevel, demoteHeadings });
  if (!clean) return null;

  return (
    <Component
      className={classNames('safe-html', className)}
      // Sanitized through the single allowlisted boundary.
      dangerouslySetInnerHTML={{ __html: clean }}
    />
  );
}
