import { i18n } from '@shared/i18n/i18n';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

import { HomeRoute } from './HomeRoute';

import type { PublicPageResponse } from '@shared/api/generated/types.gen';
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
        blockKey: 'service-outlets',
        type: 'FEATURE_LIST',
        sortOrder: 3,
        content:
          'Outlets & hospitality\nWelcoming physical food experiences.\nAvailability varies by location.',
      },
      {
        blockKey: 'abha-story-title',
        type: 'RICH_TEXT',
        sortOrder: 4,
        content: 'Our story',
      },
      {
        blockKey: 'abha-story',
        type: 'RICH_TEXT',
        sortOrder: 5,
        content: '<p>Ikal is a multi-brand food company based in Abha.</p>',
      },
      {
        blockKey: 'contact-panel',
        type: 'CALL_TO_ACTION',
        sortOrder: 6,
        content: 'Contact Ikal\nPublic channel|/contact',
      },
      {
        blockKey: 'weekend-offers',
        type: 'FEATURE_LIST',
        sortOrder: 7,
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
  beforeEach(async () => {
    await i18n.changeLanguage('en');
    pageState.isLoading = false;
    pageState.isPending = false;
    pageState.result = structuredClone(successPage);
    pageState.refetch.mockClear();
  });

  it('uses the social badge artwork that corresponds to the active SPA language', async () => {
    renderHome();

    const socialIcons = screen.getByTestId('home-contact-social-icons');
    const actionRow = socialIcons.closest('.cta-section__actions');
    expect(socialIcons).toHaveAttribute('data-icon-language', 'en');
    expect(socialIcons.querySelectorAll('img')).toHaveLength(4);
    expect(socialIcons.querySelectorAll('a[target="_blank"]')).toHaveLength(4);
    for (const link of socialIcons.querySelectorAll('a')) {
      expect(link.getAttribute('href')).toMatch(/^https:\/\//u);
      expect(link).toHaveAttribute('rel', 'noopener noreferrer');
    }
    expect(actionRow).toBeInTheDocument();
    expect(actionRow?.querySelectorAll('img, .cta-section__action')).toHaveLength(5);
    for (const icon of socialIcons.querySelectorAll('img')) {
      expect(icon.getAttribute('src')).toContain('-EN.webp');
    }

    await i18n.changeLanguage('ar');
    await waitFor(() => {
      expect(socialIcons).toHaveAttribute('data-icon-language', 'ar');
    });
    for (const icon of socialIcons.querySelectorAll('img')) {
      expect(icon.getAttribute('src')).not.toContain('-EN.webp');
    }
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

  it('keeps the brand portfolio off Home while rendering company services and story', () => {
    renderHome();

    expect(screen.queryByTestId('home-brands-grid')).not.toBeInTheDocument();
    expect(screen.queryByTestId('home-brands-empty')).not.toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Outlets & hospitality' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 2, name: 'Our story' })).toBeInTheDocument();
  });

  it('omits qualifier footnotes from Home service cards', () => {
    renderHome();

    expect(document.querySelector('.home-route .service-card__qualifier')).toBeNull();
    expect(screen.getByText('Welcoming physical food experiences.')).toBeInTheDocument();
  });

  it('N-009: page error remains recoverable without rendering portfolio content', async () => {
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

    expect(screen.queryByTestId('home-brands-grid')).not.toBeInTheDocument();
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
