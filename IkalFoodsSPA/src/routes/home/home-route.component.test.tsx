import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

import { HomeRoute } from './HomeRoute';

import type { PublicBrandResponse, PublicPageResponse } from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';
import type { ReactNode } from 'react';

const successPage: PublicApiResult<PublicPageResponse> = {
  ok: true,
  data: {
    slug: 'home',
    title: 'Ikal Foods',
    pageType: 'HOME',
    contentBlocks: [
      {
        blockKey: 'hero',
        type: 'HERO',
        sortOrder: 1,
        content: 'Ikal Foods\nHospitality from Abha',
      },
      {
        blockKey: 'careers-teaser',
        type: 'RICH_TEXT',
        sortOrder: 2,
        content: 'Careers at Ikal\nOpen roles|/careers',
      },
      {
        blockKey: 'contact-panel',
        type: 'CALL_TO_ACTION',
        sortOrder: 3,
        content: 'Contact Ikal\nPublic channel|/contact',
      },
      {
        blockKey: 'weekend-offers',
        type: 'FEATURE_LIST',
        sortOrder: 4,
        content: '50% off coupons',
      },
    ],
  },
  meta: {
    requestId: '10000000-0000-4000-8000-000000000001',
    timestamp: '2026-08-02T12:00:00Z',
    locale: 'en',
    direction: 'ltr',
  },
  status: 200,
  supportIds: {},
};

const successBrands: PublicApiResult<PublicBrandResponse[]> = {
  ok: true,
  data: [
    { brandCode: 'one', displayName: 'Brand One' },
    { brandCode: 'two', displayName: 'Brand Two' },
  ],
  meta: {
    requestId: '10000000-0000-4000-8000-000000000002',
    timestamp: '2026-08-02T12:00:00Z',
    locale: 'en',
    direction: 'ltr',
  },
  status: 200,
  supportIds: {},
};

const pageState = vi.hoisted(() => ({
  result: null as unknown as PublicApiResult<PublicPageResponse>,
  isLoading: false,
  isPending: false,
  refetch: vi.fn(),
}));

const brandsState = vi.hoisted(() => ({
  result: null as unknown as PublicApiResult<PublicBrandResponse[]>,
  isLoading: false,
  isPending: false,
  refetch: vi.fn(),
}));

vi.mock('@entities/content/use-public-page', () => ({
  usePublicPage: () => ({
    data: pageState.result,
    isLoading: pageState.isLoading,
    isPending: pageState.isPending,
    refetch: pageState.refetch,
  }),
}));

vi.mock('@entities/brand/use-public-brands', () => ({
  usePublicBrands: () => ({
    data: brandsState.result,
    isLoading: brandsState.isLoading,
    isPending: brandsState.isPending,
    refetch: brandsState.refetch,
  }),
}));

vi.mock('@tanstack/react-router', () => ({
  Link: ({
    children,
    className,
    to,
  }: {
    children: ReactNode;
    className?: string;
    to: string;
    params?: Record<string, string>;
  }) => (
    <a className={className} href={typeof to === 'string' ? to : '/'}>
      {children}
    </a>
  ),
}));

function renderHome() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <HomeRoute />
    </QueryClientProvider>,
  );
}

describe('HomeRoute N-007–N-012', () => {
  beforeEach(() => {
    pageState.isLoading = false;
    pageState.isPending = false;
    brandsState.isLoading = false;
    brandsState.isPending = false;
    pageState.result = structuredClone(successPage);
    brandsState.result = structuredClone(successBrands);
    pageState.refetch.mockClear();
    brandsState.refetch.mockClear();
  });

  it('N-007/N-008/N-011: careers teaser, contact CTA, no offers, crawlable h1', () => {
    renderHome();

    expect(screen.getByRole('heading', { level: 1, name: 'Ikal Foods' })).toBeInTheDocument();
    expect(document.title).toContain('Ikal Foods');

    const careers = screen.getByTestId('home-careers-teaser');
    expect(within(careers).getByRole('heading', { level: 2 })).toHaveTextContent('Careers at Ikal');
    expect(within(careers).getByRole('link')).toHaveAttribute('href', '/careers');

    expect(screen.getByRole('link', { name: /Contact/i })).toHaveAttribute('href', '/contact');
    expect(document.querySelector('[data-home-offers="absent"]')).toBeInTheDocument();
    expect(screen.queryByText(/50% off|coupon/i)).not.toBeInTheDocument();
  });

  it('N-009/N-010: independent brand empty state while page content remains', () => {
    brandsState.result = {
      ok: true,
      data: [],
      meta: {
        requestId: '10000000-0000-4000-8000-000000000002',
        timestamp: '2026-08-02T12:00:00Z',
        locale: 'en',
        direction: 'ltr',
      },
      status: 200,
      supportIds: {},
    };
    renderHome();

    expect(screen.getByRole('heading', { level: 1, name: 'Ikal Foods' })).toBeInTheDocument();
    expect(screen.getByTestId('home-brands-empty')).toBeInTheDocument();
  });

  it('N-009: page error still allows brand grid and retry', async () => {
    const user = userEvent.setup();
    pageState.result = {
      ok: false,
      failureKind: 'server-error',
      status: 500,
      error: null,
      meta: null,
      retryAfterSeconds: null,
      supportIds: {},
      privateStateCleared: false,
    };
    renderHome();

    expect(screen.getByTestId('home-brands-grid')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Retry|إعادة/i }));
    expect(pageState.refetch).toHaveBeenCalled();
  });

  it('N-010: missing page uses unavailable copy and noindex path', () => {
    pageState.result = {
      ok: false,
      failureKind: 'not-found',
      status: 404,
      error: null,
      meta: null,
      retryAfterSeconds: null,
      supportIds: {},
      privateStateCleared: false,
    };
    renderHome();

    expect(screen.getByRole('status')).toHaveAttribute('data-variant', 'unavailable');
    expect(document.querySelector('meta[name="robots"]')?.getAttribute('content')).toMatch(
      /noindex/i,
    );
  });

  it('N-012: exposes main landmark and keyboard-focusable primary actions', async () => {
    const user = userEvent.setup();
    renderHome();

    expect(screen.getByRole('main')).toBeInTheDocument();
    const careersLink = screen.getByRole('link', { name: /careers|roles|الوظائف/i });
    careersLink.focus();
    expect(careersLink).toHaveFocus();
    await user.keyboard('{Enter}');
  });
});
