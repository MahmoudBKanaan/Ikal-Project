import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, within } from '@testing-library/react';

import { ServicesRoute } from './ServicesRoute';

import type { PublicPageResponse } from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';
import type { ReactNode } from 'react';

const successPage: PublicApiResult<PublicPageResponse> = {
  ok: true,
  data: {
    slug: 'services',
    title: 'Services',
    pageType: 'SERVICES',
    contentBlocks: [
      {
        blockKey: 'hero',
        type: 'HERO',
        sortOrder: 1,
        content: 'Services\nConnected channels',
      },
      {
        blockKey: 'channel-in-branch',
        type: 'FEATURE_LIST',
        sortOrder: 2,
        content: 'In-branch\nAt participating locations\nVaries by brand',
      },
      {
        blockKey: 'digital-apps',
        type: 'FEATURE_LIST',
        sortOrder: 3,
        content: 'Brand apps\nWhere published\nNot all brands\nOpen|https://apps.example.test',
      },
      {
        blockKey: 'digital-broken',
        type: 'FEATURE_LIST',
        sortOrder: 4,
        content: 'Broken partner\nMissing destination\nOpen|not-a-url',
      },
      {
        blockKey: 'digital-guidance',
        type: 'RICH_TEXT',
        sortOrder: 5,
        content: 'Channels vary by brand. Do not assume universal support.',
      },
      {
        blockKey: 'franchise-offer',
        type: 'FEATURE_LIST',
        sortOrder: 6,
        content: 'Franchise opportunities nationwide',
      },
    ],
  },
  meta: {
    requestId: '10000000-0000-4000-8000-000000000011',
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

vi.mock('@entities/content/use-public-page', () => ({
  usePublicPage: () => ({
    data: pageState.result,
    isLoading: pageState.isLoading,
    isPending: pageState.isPending,
    refetch: pageState.refetch,
  }),
}));

vi.mock('@tanstack/react-router', () => ({
  Link: ({ children, className, to }: { children: ReactNode; className?: string; to: string }) => (
    <a className={className} href={typeof to === 'string' ? to : '/'}>
      {children}
    </a>
  ),
}));

function renderServices() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <ServicesRoute />
    </QueryClientProvider>,
  );
}

describe('ServicesRoute O-008–O-013', () => {
  beforeEach(() => {
    pageState.isLoading = false;
    pageState.isPending = false;
    pageState.result = structuredClone(successPage);
    pageState.refetch.mockClear();
  });

  it('O-008: renders Careers and Contact as separate business actions', () => {
    renderServices();
    const actions = screen.getByTestId('services-business-actions');
    expect(within(actions).getByRole('heading', { level: 2 })).toBeInTheDocument();
    expect(actions.querySelector('[data-business-action="careers"]')).toBeInTheDocument();
    expect(actions.querySelector('[data-business-action="contact"]')).toBeInTheDocument();
    expect(within(actions).getByRole('link', { name: /careers|الوظائف/i })).toHaveAttribute(
      'href',
      '/careers',
    );
    expect(within(actions).getByRole('link', { name: /contact|تواصل/i })).toHaveAttribute(
      'href',
      '/contact',
    );
  });

  it('O-009/O-010: suppresses franchise claims and omits empty optional holes', () => {
    renderServices();
    expect(screen.queryByText(/Franchise opportunities/i)).not.toBeInTheDocument();
    expect(document.querySelector('[data-restricted-claims="suppressed"]')).toBeInTheDocument();
    expect(screen.getByTestId('services-physical')).toBeInTheDocument();
    expect(screen.queryByTestId('services-principles')).not.toBeInTheDocument();
  });

  it('O-011: handles unavailable external destinations safely', () => {
    renderServices();
    const unavailable = screen.getByTestId('service-destination-unavailable');
    expect(unavailable).toBeInTheDocument();
    expect(
      within(unavailable).getByRole('link', { name: /brands|chrome\.brands|العلامات/i }),
    ).toHaveAttribute('href', '/brands');
    expect(document.querySelector('[data-destination="unavailable"]')).toBeInTheDocument();
  });

  it('O-012: sets document metadata and a single crawlable h1', () => {
    renderServices();
    expect(screen.getByRole('heading', { level: 1, name: 'Services' })).toBeInTheDocument();
    expect(document.title).toMatch(/Services/i);
    expect(document.querySelector('meta[name="description"]')).toBeTruthy();
    expect(screen.getByRole('main')).toHaveAttribute('data-route', 'services');
    expect(
      screen.getByRole('heading', {
        level: 2,
        name: /physicalChannels|Service channels|قنوات الخدمة/i,
      }),
    ).toBeInTheDocument();
  });

  it('O-007: digital section marks non-universal brand channels', () => {
    renderServices();
    const digital = screen.getByTestId('services-digital');
    expect(digital).toHaveAttribute('data-brand-universal', 'false');
    expect(digital).toHaveTextContent(/vary by brand/i);
  });

  it('omits qualifier footnotes from every Services-page card', () => {
    renderServices();
    expect(document.querySelector('.services-route .service-card__qualifier')).toBeNull();
  });
});
