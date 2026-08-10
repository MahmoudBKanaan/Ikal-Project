import { directionForLocale } from '@shared/i18n/locale';
import { useActiveLocale } from '@shared/i18n/use-active-locale';
import { useLayoutEffect } from 'react';

export function LocaleDocumentSync() {
  const locale = useActiveLocale();

  useLayoutEffect(() => {
    const root = document.documentElement;
    root.lang = locale;
    root.dir = directionForLocale(locale);
  }, [locale]);

  return null;
}
