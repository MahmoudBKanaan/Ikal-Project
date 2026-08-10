import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

import { AboutRoute } from './AboutRoute';

import type { PublicPageResponse } from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';
import type { ReactNode } from 'react';

const successPage: PublicApiResult<PublicPageResponse> = {
  ok: true,
  data: {
    slug: 'about',
    title: 'About Ikal',
    pageType: 'ABOUT',
    contentBlocks: [
      {
        blockKey: 'hero',
        type: 'HERO',
        sortOrder: 1,
        content: 'About Ikal\nFrom Abha',
      },
      {
        blockKey: 'origin-story',
        type: 'RICH_TEXT',
        sortOrder: 2,
        content: 'Our origin\nPublished only.',
      },
      {
        blockKey: 'mission',
        type: 'RICH_TEXT',
        sortOrder: 3,
        content: 'Mission\nBuild well.',
      },
      {
        blockKey: 'culture-teaser',
        type: 'RICH_TEXT',
        sortOrder: 4,
        content: 'Culture\nJoin us|/careers',
      },
    ],
  },
  meta: {
    requestId: '10000000-0000-4000-8000-000000000010',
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
  Link: ({
    children,
    className,
    to,
  }: {
    children: ReactNode;
    className?: string;
    to: string;
  }) => (
    <a className={className} href={typeof to === 'string' ? to : '/'}>
      {children}
    </a>
  ),
}));

function renderAbout() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <AboutRoute />
    </QueryClientProvider>,
  );
}

describe('AboutRoute O-001–O-004', () => {
  beforeEach(() => {
    pageState.isLoading = false;
    pageState.isPending = false;
    pageState.result = structuredClone(successPage);
    pageState.refetch.mockClear();
  });

  it('O-001/O-002: connects About projection and renders published sections', () => {
    renderAbout();
    expect(screen.getByRole('heading', { level: 1, name: 'About Ikal' })).toBeInTheDocument();
    expect(screen.getByTestId('about-origin')).toBeInTheDocument();
    expect(screen.getByTestId('about-mission')).toBeInTheDocument();
    expect(screen.getByTestId('about-culture')).toBeInTheDocument();
  });

  it('O-012: sets document metadata with site title and semantic main landmark', () => {
    renderAbout();
    expect(document.title).toMatch(/About Ikal/i);
    expect(document.title).toMatch(/Ikal|إكال/i);
    expect(document.querySelector('meta[name="description"]')).toBeTruthy();
    expect(screen.getByRole('main')).toHaveAttribute('data-route', 'about');
  });

  it('O-004: missing page shows unavailable state', () => {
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
    renderAbout();
    expect(screen.getByRole('status')).toHaveAttribute('data-variant', 'unavailable');
  });

  it('O-004: transport error exposes retry', async () => {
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
    renderAbout();
    await user.click(screen.getByRole('button', { name: /Retry|إعادة/i }));
    expect(pageState.refetch).toHaveBeenCalled();
  });
});
