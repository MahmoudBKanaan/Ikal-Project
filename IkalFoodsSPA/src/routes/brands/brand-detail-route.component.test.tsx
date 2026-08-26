import { i18n } from '@shared/i18n/i18n';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

import { BrandDetailRoute } from './BrandDetailRoute';

import type {
  PublicBrandResponse,
  PublicMenuCatalogResponse,
} from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';
import type { ReactNode } from 'react';

const brandState = vi.hoisted(() => ({
  brandCode: 'shhala',
  result: null as unknown as PublicApiResult<PublicBrandResponse>,
  isLoading: false,
  isPending: false,
  refetch: vi.fn(),
}));

const menuState = vi.hoisted(() => ({
  result: null as unknown as PublicApiResult<PublicMenuCatalogResponse>,
  isLoading: false,
  isPending: false,
  refetch: vi.fn(),
}));

vi.mock('@tanstack/react-router', () => ({
  getRouteApi: () => ({
    useParams: () => ({ brandCode: brandState.brandCode }),
  }),
  Link: ({ children, className, to }: { children: ReactNode; className?: string; to: string }) => (
    <a className={className} href={typeof to === 'string' ? to : '/'}>
      {children}
    </a>
  ),
  useRouter: () => ({ history: { canGoBack: () => false, back: vi.fn() } }),
}));

vi.mock('@entities/brand/use-public-brand', () => ({
  usePublicBrand: () => ({
    data: brandState.result,
    isLoading: brandState.isLoading,
    isPending: brandState.isPending,
    refetch: brandState.refetch,
  }),
}));

vi.mock('@entities/brand/use-public-brand-menu', () => ({
  usePublicBrandMenu: () => ({
    data: menuState.result,
    isLoading: menuState.isLoading,
    isPending: menuState.isPending,
    refetch: menuState.refetch,
  }),
}));

function successBrand(data: PublicBrandResponse): PublicApiResult<PublicBrandResponse> {
  return {
    ok: true,
    data,
    meta: {
      requestId: '10000000-0000-4000-8000-000000000030',
      timestamp: '2026-08-02T12:00:00Z',
      locale: 'en',
      direction: 'ltr',
    },
    status: 200,
    supportIds: {},
  };
}

function successMenu(data: PublicMenuCatalogResponse): PublicApiResult<PublicMenuCatalogResponse> {
  return {
    ok: true,
    data,
    meta: {
      requestId: '10000000-0000-4000-8000-000000000031',
      timestamp: '2026-08-02T12:00:00Z',
      locale: 'en',
      direction: 'ltr',
    },
    status: 200,
    supportIds: {},
  };
}

function renderDetail() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <BrandDetailRoute />
    </QueryClientProvider>,
  );
}

describe('BrandDetailRoute P-009–P-013', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('en');
    brandState.brandCode = 'shhala';
    brandState.isLoading = false;
    brandState.isPending = false;
    menuState.isLoading = false;
    menuState.isPending = false;
    brandState.refetch.mockClear();
    menuState.refetch.mockClear();
    brandState.result = successBrand({
      brandCode: 'shhala',
      displayName: "SH'Hala",
      brandType: 'DRIVE_THROUGH_CAFE',
      positioning: 'CORE',
      displayDescription: 'Drive-through cafe story.',
      imageUrl: '/Assets/ShHala.webp',
      instagramUrl: 'https://www.instagram.com/shhala.test',
      tiktokUrl: 'https://www.tiktok.com/@shhala.test',
      snapchatUrl: 'https://www.snapchat.com/add/shhala.test',
      whatsappUrl: 'https://wa.me/966500000000',
    });
    menuState.result = successMenu({
      categories: [{ id: 'drinks', displayName: 'Drinks', sortOrder: 1 }],
      items: [
        {
          id: '1',
          displayName: 'Saudi coffee',
          displayDescription: 'House blend',
          menuCategoryId: 'drinks',
        },
        { id: '2', displayName: 'Sambosa' },
      ],
    });
  });

  it('P-009/P-010: connects brand code and renders identity, story, menu preview', () => {
    renderDetail();
    expect(screen.getByRole('heading', { level: 1, name: "SH'Hala" })).toBeInTheDocument();
    expect(screen.getByRole('img', { name: "SH'Hala" })).toHaveAttribute(
      'src',
      expect.stringContaining('ShHala.webp'),
    );
    expect(screen.getByTestId('brand-detail-story')).toHaveTextContent(/Drive-through cafe story/i);
    expect(screen.getByTestId('brand-detail-menu')).toHaveTextContent('Saudi coffee');
    expect(screen.getByRole('heading', { level: 3, name: 'Drinks' })).toHaveClass(
      'brand-detail-route__menu-category',
    );
    const positioningBadge = document.querySelector(
      '.brand-detail-route__meta [data-tone="information"]',
    );
    expect(positioningBadge).not.toBeNull();
    expect(positioningBadge?.querySelector('.m3-badge__icon')).toBeNull();
    expect(screen.queryByText(/SAR|price|open now|hours/i)).not.toBeInTheDocument();
    expect(document.querySelector('[data-location-hours="omitted"]')).toBeInTheDocument();
    expect(document.querySelector('[data-commercial-signals="absent"]')).toBeInTheDocument();
  });

  it('P-013: missing brand shows generic unavailable', () => {
    brandState.result = {
      ok: false,
      failureKind: 'not-found',
      status: 404,
      error: null,
      meta: null,
      retryAfterSeconds: null,
      supportIds: {},
      privateStateCleared: false,
    };
    renderDetail();
    expect(screen.getByTestId('brand-detail-unavailable')).toBeInTheDocument();
    expect(document.querySelector('meta[name="robots"]')?.getAttribute('content')).toMatch(
      /noindex/i,
    );
  });

  it('P-013: transport error allows retry', async () => {
    const user = userEvent.setup();
    brandState.result = {
      ok: false,
      failureKind: 'server-error',
      status: 500,
      error: null,
      meta: null,
      retryAfterSeconds: null,
      supportIds: {},
      privateStateCleared: false,
    };
    renderDetail();
    await user.click(screen.getByRole('button', { name: /Retry|إعادة|network\.retry/i }));
    expect(brandState.refetch).toHaveBeenCalled();
  });

  it('renders the Contact Us card with social artwork for the active language', async () => {
    renderDetail();

    const socialIcons = screen.getByTestId('brand-contact-social-icons');
    const actionRow = socialIcons.closest('.cta-section__actions');
    expect(socialIcons).toHaveAttribute('data-icon-language', 'en');
    expect(socialIcons.querySelectorAll('img')).toHaveLength(4);
    expect(socialIcons.querySelectorAll('a[target="_blank"]')).toHaveLength(4);
    for (const link of socialIcons.querySelectorAll('a')) {
      expect(link.getAttribute('href')).toMatch(/^https:\/\//u);
    }
    expect(actionRow?.querySelectorAll('img, .cta-section__action')).toHaveLength(5);
    expect(screen.getByRole('link', { name: 'Contact' })).toHaveAttribute('href', '/contact');
    for (const icon of socialIcons.querySelectorAll('img')) {
      expect(icon.getAttribute('src')).toContain('-EN.webp');
    }

    await i18n.changeLanguage('ar');
    await waitFor(() => {
      expect(socialIcons).toHaveAttribute('data-icon-language', 'ar');
    });
    expect(screen.getByRole('link', { name: 'تواصل معنا' })).toHaveAttribute('href', '/contact');
    for (const icon of socialIcons.querySelectorAll('img')) {
      expect(icon.getAttribute('src')).not.toContain('-EN.webp');
    }
  });
});
