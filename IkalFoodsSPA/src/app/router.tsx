import { runtimeConfig } from '@shared/config/runtime-config';
import { RootShell } from '@shared/ui/shell/RootShell';
import {
  createRootRoute,
  createRoute,
  createRouter,
  lazyRouteComponent,
} from '@tanstack/react-router';

import { NotFoundRoute } from './error-boundary/NotFoundRoute';
import { RouteErrorBoundary } from './error-boundary/RouteErrorBoundary';

const rootRoute = createRootRoute({
  component: RootShell,
  errorComponent: RouteErrorBoundary,
  notFoundComponent: NotFoundRoute,
});

const homeRoute = createRoute({
  component: lazyRouteComponent(() => import('@routes/home/FoundationRoute'), 'FoundationRoute'),
  getParentRoute: () => rootRoute,
  path: '/',
});
const aboutRoute = createRoute({
  component: lazyRouteComponent(() => import('@routes/about/AboutRoute'), 'AboutRoute'),
  getParentRoute: () => rootRoute,
  path: '/about',
});
const brandsRoute = createRoute({
  component: lazyRouteComponent(() => import('@routes/brands/BrandsRoute'), 'BrandsRoute'),
  getParentRoute: () => rootRoute,
  path: '/brands',
  validateSearch: (search: Record<string, unknown>) => {
    // Lazy import avoided: keep validation pure for filter URL state (P-014).
    const typeRaw = typeof search.type === 'string' ? search.type.trim() : '';
    const positioningRaw =
      typeof search.positioning === 'string' ? search.positioning.trim() : '';
    const brandTypes = new Set([
      'DRIVE_THROUGH_CAFE',
      'TRADITIONAL_KITCHEN',
      'CASUAL_FAST_FOOD',
      'ONLINE_ORDERING_RESTAURANT',
      'GENERAL_RESTAURANT',
      'RESTAURANT',
      'CLOUD',
    ]);
    const positionings = new Set(['CORE', 'VALUE', 'PREMIUM']);
    return {
      ...(brandTypes.has(typeRaw) ? { type: typeRaw } : {}),
      ...(positionings.has(positioningRaw) ? { positioning: positioningRaw } : {}),
    };
  },
});
const brandDetailRoute = createRoute({
  component: lazyRouteComponent(
    () => import('@routes/brands/BrandDetailRoute'),
    'BrandDetailRoute',
  ),
  getParentRoute: () => rootRoute,
  path: '/brands/$brandCode',
});
const servicesRoute = createRoute({
  component: lazyRouteComponent(() => import('@routes/services/ServicesRoute'), 'ServicesRoute'),
  getParentRoute: () => rootRoute,
  path: '/services',
});
const contactRoute = createRoute({
  component: lazyRouteComponent(() => import('@routes/contact/ContactRoute'), 'ContactRoute'),
  getParentRoute: () => rootRoute,
  path: '/contact',
});
const careersRoute = createRoute({
  component: lazyRouteComponent(() => import('@routes/careers/CareersRoute'), 'CareersRoute'),
  getParentRoute: () => rootRoute,
  path: '/careers',
  validateSearch: (search: Record<string, unknown>) => {
    const queryRaw = typeof search.query === 'string' ? search.query.trim().slice(0, 120) : '';
    const jobTypeRaw = typeof search.jobType === 'string' ? search.jobType.trim() : '';
    const jobTypes = new Set([
      'FULL_TIME',
      'PART_TIME',
      'CONTRACT',
      'INTERNSHIP',
      'TEMPORARY',
    ]);
    const pageRaw = search.page;
    const page =
      typeof pageRaw === 'number' && pageRaw >= 1
        ? Math.floor(pageRaw)
        : typeof pageRaw === 'string' && /^\d+$/u.test(pageRaw)
          ? Math.max(1, Number(pageRaw))
          : undefined;
    return {
      ...(queryRaw ? { query: queryRaw } : {}),
      ...(jobTypes.has(jobTypeRaw) ? { jobType: jobTypeRaw } : {}),
      ...(page && page > 1 ? { page } : {}),
    };
  },
});
const jobDetailRoute = createRoute({
  component: lazyRouteComponent(() => import('@routes/careers/JobDetailRoute'), 'JobDetailRoute'),
  getParentRoute: () => rootRoute,
  path: '/careers/$jobId',
});
const jobApplicationRoute = createRoute({
  component: lazyRouteComponent(
    () => import('@routes/careers/JobApplicationRoute'),
    'JobApplicationRoute',
  ),
  getParentRoute: () => rootRoute,
  path: '/careers/$jobId/apply',
});
const privacyRoute = createRoute({
  component: lazyRouteComponent(() => import('@routes/legal/LegalRoutes'), 'PrivacyRoute'),
  getParentRoute: () => rootRoute,
  path: '/privacy',
});
const termsRoute = createRoute({
  component: lazyRouteComponent(() => import('@routes/legal/LegalRoutes'), 'TermsRoute'),
  getParentRoute: () => rootRoute,
  path: '/terms',
});
const cookiesRoute = createRoute({
  component: lazyRouteComponent(() => import('@routes/legal/LegalRoutes'), 'CookiesRoute'),
  getParentRoute: () => rootRoute,
  path: '/cookies',
});
const faqRoute = createRoute({
  component: lazyRouteComponent(() => import('@routes/faq/FaqRoute'), 'FaqRoute'),
  getParentRoute: () => rootRoute,
  path: '/faq',
});

const retainedRoutes = [
  homeRoute,
  aboutRoute,
  brandsRoute,
  brandDetailRoute,
  servicesRoute,
  contactRoute,
  careersRoute,
  jobDetailRoute,
  jobApplicationRoute,
  privacyRoute,
  termsRoute,
  ...(runtimeConfig.cookieConsentEnabled ? [cookiesRoute] : []),
  faqRoute,
];

const designSystemRoute = import.meta.env.DEV
  ? createRoute({
      component: lazyRouteComponent(
        () => import('@routes/design-system/DesignSystemRoute'),
        'DesignSystemRoute',
      ),
      getParentRoute: () => rootRoute,
      path: '/__design-system',
    })
  : null;

const routeTree = rootRoute.addChildren(
  designSystemRoute ? [...retainedRoutes, designSystemRoute] : retainedRoutes,
);

export const router = createRouter({
  routeTree,
  // Fetch lazy route modules as soon as a link receives hover/focus/touch intent.
  // Data queries still use their own short freshness windows and revalidate normally.
  defaultPreload: 'intent',
  defaultPreloadDelay: 60,
  defaultPreloadStaleTime: 30_000,
  scrollRestoration: true,
  scrollRestorationBehavior: 'auto',
});

declare module '@tanstack/react-router' {
  interface Register {
    router: typeof router;
  }
}
