import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

import { BrandsRoute } from './BrandsRoute';

import type { PublicBrandResponse } from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';
import type { ReactNode } from 'react';

const fiveBrands: PublicBrandResponse[] = [
  {
    brandCode: 'one',
    displayName: 'Brand One',
    brandType: 'DRIVE_THROUGH_CAFE',
    positioning: 'CORE',
  },
  {
    brandCode: 'two',
    displayName: 'Brand Two',
    brandType: 'TRADITIONAL_KITCHEN',
    positioning: 'PREMIUM',
  },
  {
    brandCode: 'three',
    displayName: 'Brand Three',
    brandType: 'CASUAL_FAST_FOOD',
    positioning: 'VALUE',
  },
  {
    brandCode: 'four',
    displayName: 'Brand Four',
    brandType: 'ONLINE_ORDERING_RESTAURANT',
    positioning: 'PREMIUM',
  },
  {
    brandCode: 'five',
    displayName: 'Brand Five',
    brandType: 'DRIVE_THROUGH_CAFE',
    positioning: 'CORE',
  },
];

const portfolioBrands: PublicBrandResponse[] = [
  { brandCode: 'SHHALA', displayName: "SH'Hala", imageUrl: '/catalog/v1/brands/shhala.webp' },
  { brandCode: 'SHABAB', displayName: 'SHabab', imageUrl: '/catalog/v1/brands/shabab.webp' },
  {
    brandCode: 'CHEESYPAL',
    displayName: 'CheesyPal',
    imageUrl: '/catalog/v1/brands/cheesypal.webp',
  },
  { brandCode: 'LUQMA', displayName: 'Luqma', imageUrl: '/catalog/v1/brands/luqma.webp' },
];

const successResult = (data: PublicBrandResponse[]): PublicApiResult<PublicBrandResponse[]> => ({
  ok: true,
  data,
  meta: {
    requestId: '10000000-0000-4000-8000-000000000020',
    timestamp: '2026-08-02T12:00:00Z',
    locale: 'en',
    direction: 'ltr',
  },
  status: 200,
  supportIds: {},
});

const brandsState = vi.hoisted(() => ({
  result: null as unknown as PublicApiResult<PublicBrandResponse[]>,
  isLoading: false,
  isPending: false,
  refetch: vi.fn(),
  search: { type: undefined as string | undefined, positioning: undefined as string | undefined },
  navigate: vi.fn(
    (opts: { search?: { type?: string; positioning?: string }; replace?: boolean }) => {
      brandsState.search = opts.search
        ? { type: opts.search.type, positioning: opts.search.positioning }
        : { type: undefined, positioning: undefined };
    },
  ),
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
  getRouteApi: () => ({
    useSearch: () => brandsState.search,
    useNavigate: () => brandsState.navigate,
  }),
  Link: ({
    children,
    className,
    to,
    params,
    ...rest
  }: {
    children: ReactNode;
    className?: string;
    to: string;
    params?: Record<string, string>;
    [key: string]: unknown;
  }) => {
    const href =
      typeof to === 'string' && params?.brandCode
        ? to.replace('$brandCode', params.brandCode)
        : typeof to === 'string'
          ? to
          : '/';
    return (
      <a className={className} href={href} {...rest}>
        {children}
      </a>
    );
  },
}));

function renderBrands() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <BrandsRoute />
    </QueryClientProvider>,
  );
}

describe('BrandsRoute P-001–P-015', () => {
  beforeEach(() => {
    brandsState.isLoading = false;
    brandsState.isPending = false;
    brandsState.result = successResult(fiveBrands);
    brandsState.search = { type: undefined, positioning: undefined };
    brandsState.refetch.mockClear();
    brandsState.navigate.mockClear();
    sessionStorage.clear();
  });

  it('P-001/P-002/P-007: connects listBrands and renders any brand count including five', () => {
    renderBrands();
    expect(screen.getByRole('heading', { level: 1 })).toBeInTheDocument();
    const grid = screen.getByTestId('brands-grid');
    expect(grid).toHaveAttribute('data-brand-count', '5');
    expect(within(grid).getByText('Brand Five')).toBeInTheDocument();
    expect(document.querySelector('[data-brands-source="listBrands"]')).toBeInTheDocument();
  });

  it('P-004: brand detail destinations are accessible links', () => {
    renderBrands();
    const destinations = screen.getAllByTestId('brand-card-destinations');
    expect(
      destinations[0]?.querySelector('[data-destination-kind="brand-detail"]'),
    ).toHaveAttribute('href', '/brands/one');
  });

  it('renders the complete portfolio without a filter card', () => {
    renderBrands();
    expect(screen.queryByTestId('brands-filters')).not.toBeInTheDocument();
    expect(screen.getByTestId('brands-grid')).toHaveAttribute('data-brand-count', '5');
    expect(document.querySelector('[data-state-preserved="scroll"]')).toBeInTheDocument();
  });

  it('renders the approved image for each current portfolio brand', () => {
    brandsState.result = successResult(portfolioBrands);
    renderBrands();

    for (const brand of portfolioBrands) {
      const card = document.querySelector(`[data-brand-code="${brand.brandCode}"]`);
      expect(card).not.toBeNull();
      expect(card?.querySelector('img')?.getAttribute('src')).toMatch(/\.webp$/u);
    }

    const lugmaImage = document.querySelector('[data-brand-code="LUQMA"] img');
    expect(lugmaImage).toHaveAttribute('src', '/catalog/v1/brands/luqma.webp');
  });

  it('P-006: zero brands empty state with contact CTA', () => {
    brandsState.result = successResult([]);
    renderBrands();
    expect(screen.getByTestId('brands-empty')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /contact|chrome\.contact|تواصل/i })).toHaveAttribute(
      'href',
      '/contact',
    );
  });

  it('P-006: loading skeletons and transport retry', async () => {
    const user = userEvent.setup();
    brandsState.isLoading = true;
    brandsState.isPending = true;
    brandsState.result = undefined as unknown as PublicApiResult<PublicBrandResponse[]>;
    const { unmount } = renderBrands();
    expect(screen.getByTestId('brands-loading')).toBeInTheDocument();
    unmount();

    brandsState.isLoading = false;
    brandsState.isPending = false;
    brandsState.result = {
      ok: false,
      failureKind: 'server-error',
      status: 500,
      error: null,
      meta: null,
      retryAfterSeconds: null,
      supportIds: {},
      privateStateCleared: false,
    };
    renderBrands();
    await user.click(screen.getByRole('button', { name: /Retry|إعادة|network\.retry/i }));
    expect(brandsState.refetch).toHaveBeenCalled();
  });

  it('P-008: revalidation with shorter list removes deactivated brand', () => {
    const { rerender } = render(
      <QueryClientProvider
        client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}
      >
        <BrandsRoute />
      </QueryClientProvider>,
    );
    expect(screen.getByText('Brand Five')).toBeInTheDocument();

    brandsState.result = successResult(fiveBrands.filter((brand) => brand.brandCode !== 'five'));
    rerender(
      <QueryClientProvider
        client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}
      >
        <BrandsRoute />
      </QueryClientProvider>,
    );
    expect(screen.queryByText('Brand Five')).not.toBeInTheDocument();
    expect(screen.getByTestId('brands-grid')).toHaveAttribute('data-brand-count', '4');
  });
});
