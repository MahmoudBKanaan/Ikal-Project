import { useActiveLocale } from '@shared/i18n/use-active-locale';
import { useQueryClient } from '@tanstack/react-query';
import { useRouterState } from '@tanstack/react-router';
import { useEffect, useRef } from 'react';

import { cancelObsoletePublicQueries, routesForPathname } from './query-lifecycle';

/**
 * Cancels obsolete public queries when the route changes (L-016).
 * Locale switches cancel via LanguageSwitch before this runs with the new locale.
 */
export function QueryLifecycleManager() {
  const queryClient = useQueryClient();
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  const locale = useActiveLocale();
  const previousPathname = useRef<string | null>(null);

  useEffect(() => {
    if (previousPathname.current === null) {
      previousPathname.current = pathname;
      return;
    }
    if (previousPathname.current === pathname) return;

    previousPathname.current = pathname;
    void cancelObsoletePublicQueries(queryClient, {
      activeRoutes: routesForPathname(pathname),
      activeLocale: locale,
    });
  }, [pathname, locale, queryClient]);

  return null;
}
