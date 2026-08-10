import { useRouterState } from '@tanstack/react-router';
import { useEffect, useRef } from 'react';

export function RouteFocusManager() {
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  const previousPathname = useRef<string | null>(null);

  useEffect(() => {
    const routeContainer = document.querySelector<HTMLElement>('.public-shell__route');
    if (!routeContainer) return undefined;
    const headingBeforeRouteCommit = routeContainer.querySelector<HTMLElement>('h1');

    const focusHeading = (heading: HTMLElement) => {
      if (!heading.hasAttribute('tabindex')) heading.tabIndex = -1;
      heading.focus({ preventScroll: true });
    };

    if (previousPathname.current === null) {
      const animationFrame = window.requestAnimationFrame(() => {
        const heading = routeContainer.querySelector<HTMLElement>('h1');
        if (heading) focusHeading(heading);
      });
      previousPathname.current = pathname;

      return () => {
        window.cancelAnimationFrame(animationFrame);
      };
    }

    previousPathname.current = pathname;
    const observer = new MutationObserver(() => {
      const heading = routeContainer.querySelector<HTMLElement>('h1');
      if (!heading || heading === headingBeforeRouteCommit) return;

      focusHeading(heading);
      observer.disconnect();
    });
    observer.observe(routeContainer, { childList: true, subtree: true });

    return () => {
      observer.disconnect();
    };
  }, [pathname]);

  return null;
}
