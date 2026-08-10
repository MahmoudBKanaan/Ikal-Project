import { useEffect } from 'react';

export type RouteDocumentMeta = Readonly<{
  title: string;
  description?: string;
  /** When true, robots should not index (unavailable/missing pages). */
  noIndex?: boolean;
}>;

function upsertMeta(name: string, content: string): void {
  let element = document.head.querySelector(`meta[name="${name}"]`);
  if (!element) {
    element = document.createElement('meta');
    element.setAttribute('name', name);
    document.head.append(element);
  }
  element.setAttribute('content', content);
}

/**
 * Sets document title and description for local preview / crawlable hierarchy checks (N-011).
 * Cleans up robots meta when the route unmounts or becomes indexable.
 */
export function useRouteDocumentMeta(meta: RouteDocumentMeta): void {
  useEffect(() => {
    const previousTitle = document.title;
    document.title = meta.title;

    if (meta.description) {
      upsertMeta('description', meta.description);
    }

    if (meta.noIndex) {
      upsertMeta('robots', 'noindex, nofollow');
    } else {
      document.head.querySelector('meta[name="robots"]')?.remove();
    }

    return () => {
      document.title = previousTitle;
    };
  }, [meta.description, meta.noIndex, meta.title]);
}
