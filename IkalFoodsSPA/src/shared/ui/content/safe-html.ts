import DOMPurify from 'dompurify';

/**
 * Allowlist for backend-published rich text (M-011).
 * Scripts, event handlers, and unknown tags are stripped. Links receive safe rel behavior.
 */
const ALLOWED_TAGS = [
  'p',
  'br',
  'strong',
  'b',
  'em',
  'i',
  'u',
  'ul',
  'ol',
  'li',
  'a',
  'h2',
  'h3',
  'h4',
  'blockquote',
  'span',
  'div',
] as const;

const ALLOWED_ATTR = ['href', 'title', 'target', 'rel', 'class', 'dir', 'lang', 'id'] as const;

export type SanitizePublishedHtmlOptions = Readonly<{
  /** When true, demote h2–h4 so route-level h1 remains unique. */
  demoteHeadings?: boolean;
  /** Base level used when demoting (default 2 → h2 stays h2). */
  baseHeadingLevel?: 2 | 3 | 4;
}>;

function demoteHeadingTags(html: string, baseHeadingLevel: 2 | 3 | 4): string {
  const offset = baseHeadingLevel - 2;
  if (offset <= 0) return html;
  return html
    .replaceAll(/<\/?h4\b/giu, (match) => match.replace(/h4/iu, `h${String(Math.min(6, 4 + offset))}`))
    .replaceAll(/<\/?h3\b/giu, (match) => match.replace(/h3/iu, `h${String(Math.min(6, 3 + offset))}`))
    .replaceAll(/<\/?h2\b/giu, (match) => match.replace(/h2/iu, `h${String(Math.min(6, 2 + offset))}`));
}

function enforceSafeAnchors(html: string): string {
  if (typeof document === 'undefined') return html;
  const template = document.createElement('template');
  template.innerHTML = html;
  template.content.querySelectorAll('a').forEach((anchor) => {
    const href = anchor.getAttribute('href') ?? '';
    const isHttp = /^https?:\/\//iu.test(href);
    const isMailto = /^mailto:/iu.test(href);
    const isTel = /^tel:/iu.test(href);
    if (!isHttp && !isMailto && !isTel && !href.startsWith('/')) {
      anchor.removeAttribute('href');
    }
    if (anchor.getAttribute('target') === '_blank') {
      anchor.setAttribute('rel', 'noopener noreferrer');
    } else if (isHttp) {
      const existing = anchor.getAttribute('rel') ?? '';
      if (!existing.includes('noopener')) {
        anchor.setAttribute('rel', [existing, 'noopener', 'noreferrer'].filter(Boolean).join(' '));
      }
    }
  });
  return template.innerHTML;
}

/** Sanitize published HTML for browser rendering. Never use unrestricted HTML injection. */
export function sanitizePublishedHtml(
  dirty: string | null | undefined,
  options: SanitizePublishedHtmlOptions = {},
): string {
  if (!dirty || dirty.trim() === '') return '';

  const purified = DOMPurify.sanitize(dirty, {
    ALLOWED_TAGS: [...ALLOWED_TAGS],
    ALLOWED_ATTR: [...ALLOWED_ATTR],
    ALLOW_DATA_ATTR: false,
    FORBID_TAGS: ['script', 'style', 'iframe', 'object', 'embed', 'form', 'input'],
    FORBID_ATTR: ['style', 'onerror', 'onclick', 'onload'],
  });

  const withHeadings = options.demoteHeadings
    ? demoteHeadingTags(purified, options.baseHeadingLevel ?? 2)
    : purified;

  return enforceSafeAnchors(withHeadings);
}

export function isSafeHttpUrl(value: string | null | undefined): boolean {
  if (!value) return false;
  try {
    const url = new URL(value);
    return url.protocol === 'http:' || url.protocol === 'https:';
  } catch {
    return value.startsWith('/');
  }
}
