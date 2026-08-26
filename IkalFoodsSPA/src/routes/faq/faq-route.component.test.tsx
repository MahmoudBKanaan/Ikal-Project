import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

import { FaqRoute } from './FaqRoute';

import type { PublicPageResponse } from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';
import type { ReactNode } from 'react';

const pageState = vi.hoisted(() => ({
  result: null as unknown as PublicApiResult<PublicPageResponse>,
  isLoading: false,
  isPending: false,
  hash: '',
  refetch: vi.fn(() => Promise.resolve(undefined)),
}));

vi.mock('@tanstack/react-router', () => ({
  Link: ({
    children,
    to,
    ...rest
  }: {
    children: ReactNode;
    to: string;
    className?: string;
    'data-testid'?: string;
  }) => (
    <a href={typeof to === 'string' ? to : '/'} {...rest}>
      {children}
    </a>
  ),
  useRouterState: ({ select }: { select: (state: { location: { hash: string } }) => string }) =>
    select({ location: { hash: pageState.hash } }),
}));

vi.mock('@entities/content/use-public-page', () => ({
  usePublicPage: () => ({
    data: pageState.result,
    isLoading: pageState.isLoading,
    isPending: pageState.isPending,
    refetch: pageState.refetch,
  }),
}));

function success(data: PublicPageResponse): PublicApiResult<PublicPageResponse> {
  return {
    ok: true,
    data,
    meta: {
      requestId: '10000000-0000-4000-8000-000000000071',
      timestamp: '2026-08-02T12:00:00Z',
      locale: 'en',
      direction: 'ltr',
    },
    status: 200,
    supportIds: {},
  };
}

function renderFaq() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <FaqRoute />
    </QueryClientProvider>,
  );
}

const richPage: PublicPageResponse = {
  slug: 'faq',
  title: 'Frequently asked questions',
  pageType: 'FAQ',
  contentBlocks: [
    {
      blockKey: 'faq-featured',
      type: 'FEATURE_LIST',
      sortOrder: 1,
      content: 'How do I apply for a job?|Open Careers and choose a published role.',
    },
    {
      blockKey: 'faq-category-brands',
      type: 'FEATURE_LIST',
      sortOrder: 2,
      content: 'Where can I browse brands?|Use the Brands directory.',
    },
    {
      blockKey: 'contact-cta',
      type: 'CALL_TO_ACTION',
      sortOrder: 3,
      content: 'Need more help?',
    },
  ],
};

describe('FaqRoute T-011–T-014', () => {
  beforeEach(() => {
    pageState.isLoading = false;
    pageState.isPending = false;
    pageState.hash = '';
    pageState.refetch.mockClear();
    pageState.result = success(richPage);
  });

  it('T-011: loads faq page projection and lists Q&A', async () => {
    renderFaq();
    await waitFor(() => {
      expect(
        screen.getByRole('heading', { name: 'Frequently asked questions' }),
      ).toBeInTheDocument();
    });
    expect(screen.getByTestId('faq-results')).toBeInTheDocument();
    expect(screen.getAllByText(/How do I apply/i).length).toBeGreaterThan(0);
  });

  it('T-012: search, categories, featured, contact CTA', async () => {
    const user = userEvent.setup();
    renderFaq();
    expect(screen.getByTestId('faq-featured')).toBeInTheDocument();
    expect(screen.getByTestId('faq-categories')).toBeInTheDocument();
    expect(screen.getByTestId('faq-contact-cta')).toHaveAttribute('href', '/contact');
    const legalLinks = within(screen.getByTestId('faq-legal-links')).getAllByRole('link');
    expect(legalLinks.map((link) => link.getAttribute('href'))).toEqual(['/privacy', '/terms']);

    await user.type(screen.getByRole('searchbox'), 'brands');
    expect(screen.getByText(/browse brands/i)).toBeInTheDocument();
  });

  it('T-013: loading state', () => {
    pageState.isLoading = true;
    pageState.result = undefined as unknown as PublicApiResult<PublicPageResponse>;
    renderFaq();
    expect(screen.getByTestId('faq-loading')).toBeInTheDocument();
  });

  it('T-013: no results for non-matching search', async () => {
    const user = userEvent.setup();
    renderFaq();
    await user.type(screen.getByRole('searchbox'), 'zzzz-no-match');
    expect(screen.getByTestId('faq-no-results')).toBeInTheDocument();
  });

  it('T-013: malformed anchor shows warning', () => {
    pageState.hash = '#does-not-exist';
    renderFaq();
    expect(screen.getByTestId('faq-malformed-anchor')).toBeInTheDocument();
  });

  it('T-013: unavailable projection when page has no Q&A', () => {
    pageState.result = success({
      slug: 'faq',
      title: 'FAQ',
      pageType: 'FAQ',
      contentBlocks: [{ blockKey: 'hero', type: 'HERO', content: 'Title only', sortOrder: 1 }],
    });
    renderFaq();
    expect(screen.getByTestId('faq-unavailable')).toBeInTheDocument();
  });

  it('T-013: transport error offers retry / offline variant', () => {
    pageState.result = {
      ok: false,
      failureKind: 'network-offline',
      status: null,
      error: null,
      meta: null,
      retryAfterSeconds: null,
      supportIds: {},
      privateStateCleared: false,
    };
    renderFaq();
    expect(screen.getByTestId('faq-transport-error')).toBeInTheDocument();
    expect(document.querySelector('[data-variant="offline"]')).toBeInTheDocument();
  });

  it('T-013: missing page shows generic unavailable', () => {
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
    renderFaq();
    expect(screen.getByTestId('faq-unavailable')).toBeInTheDocument();
    expect(document.querySelector('[data-variant="unavailable"]')).toBeInTheDocument();
  });
});
