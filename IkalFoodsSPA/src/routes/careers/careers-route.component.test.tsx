import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

import { CareersRoute } from './CareersRoute';

import type { PublicJobResponse } from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';
import type { ReactNode } from 'react';

const sampleJobs: PublicJobResponse[] = [
  {
    id: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1',
    title: 'Barista',
    description: 'Cafe service',
    jobType: 'FULL_TIME',
    publishedAt: '2026-01-01T00:00:00Z',
  },
  {
    id: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa2',
    title: 'Line cook',
    description: 'Kitchen prep',
    jobType: 'PART_TIME',
    publishedAt: '2026-06-01T00:00:00Z',
  },
];

const careersState = vi.hoisted(() => ({
  result: null as unknown as PublicApiResult<PublicJobResponse[]>,
  isLoading: false,
  isPending: false,
  refetch: vi.fn(),
  search: {
    query: undefined as string | undefined,
    jobType: undefined as string | undefined,
    page: undefined as number | undefined,
  },
  navigate: vi.fn((opts: { search?: Record<string, string | number | undefined> }) => {
    careersState.search = {
      query: typeof opts.search?.query === 'string' ? opts.search.query : undefined,
      jobType: typeof opts.search?.jobType === 'string' ? opts.search.jobType : undefined,
      page: opts.search?.page !== undefined ? Number(opts.search.page) : undefined,
    };
  }),
}));

vi.mock('@entities/job/use-public-jobs', () => ({
  usePublicJobs: () => ({
    data: careersState.result,
    isLoading: careersState.isLoading,
    isPending: careersState.isPending,
    refetch: careersState.refetch,
  }),
}));

vi.mock('@entities/legal-document/use-public-legal-document', () => ({
  usePublicLegalDocument: () => ({
    data: {
      ok: true,
      data: {
        type: 'APPLICANT_PRIVACY_NOTICE',
        title: 'Applicant Privacy Notice',
        version: '1.0',
      },
      meta: {
        requestId: '10000000-0000-4000-8000-000000000052',
        timestamp: '2026-08-02T12:00:00Z',
        locale: 'en',
        direction: 'ltr',
      },
      status: 200,
      supportIds: {},
    },
    isLoading: false,
    isPending: false,
  }),
}));

vi.mock('@tanstack/react-router', () => ({
  getRouteApi: () => ({
    useSearch: () => careersState.search,
    useNavigate: () => careersState.navigate,
  }),
  Link: ({
    children,
    className,
    to,
    params,
  }: {
    children: ReactNode;
    className?: string;
    to: string;
    params?: Record<string, string>;
  }) => {
    let href = typeof to === 'string' ? to : '/';
    if (params) {
      for (const [key, value] of Object.entries(params)) {
        href = href.replace(`$${key}`, value);
      }
    }
    return (
      <a className={className} href={href}>
        {children}
      </a>
    );
  },
}));

function success(data: PublicJobResponse[]): PublicApiResult<PublicJobResponse[]> {
  return {
    ok: true,
    data,
    meta: {
      requestId: '10000000-0000-4000-8000-000000000040',
      timestamp: '2026-08-02T12:00:00Z',
      locale: 'en',
      direction: 'ltr',
    },
    status: 200,
    supportIds: {},
  };
}

function renderCareers() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <CareersRoute />
    </QueryClientProvider>,
  );
}

describe('CareersRoute Q-001–Q-007', () => {
  beforeEach(() => {
    careersState.isLoading = false;
    careersState.isPending = false;
    careersState.result = success(sampleJobs);
    careersState.search = { query: undefined, jobType: undefined, page: undefined };
    careersState.refetch.mockClear();
    careersState.navigate.mockClear();
  });

  it('Q-001/Q-005: renders job cards from published list', () => {
    renderCareers();
    expect(screen.getByRole('heading', { level: 1 })).toBeInTheDocument();
    expect(screen.getByTestId('careers-list')).toBeInTheDocument();
    expect(screen.getByText('Barista')).toBeInTheDocument();
    expect(screen.getByText('Line cook')).toBeInTheDocument();
    expect(document.querySelector('[data-openapi-query-fields="query"]')).toBeInTheDocument();
  });

  it('Q-004: search submit updates URL search state', async () => {
    const user = userEvent.setup();
    renderCareers();
    const input = screen.getByRole('searchbox');
    await user.clear(input);
    await user.type(input, 'cook{Enter}');
    expect(careersState.navigate).toHaveBeenCalled();
    const last = careersState.navigate.mock.calls.at(-1)?.[0] as {
      search?: { query?: string };
    };
    expect(last.search?.query).toBe('cook');
  });

  it('Q-004: job type chip writes client filter to search', async () => {
    const user = userEvent.setup();
    renderCareers();
    await user.click(screen.getByRole('button', { name: /full time/i }));
    expect(careersState.navigate).toHaveBeenCalled();
    const last = careersState.navigate.mock.calls.at(-1)?.[0] as {
      search?: { jobType?: string };
    };
    expect(last.search?.jobType).toBe('FULL_TIME');
  });

  it('Q-007: empty list shows no open roles', () => {
    careersState.result = success([]);
    renderCareers();
    expect(screen.getByTestId('careers-empty')).toBeInTheDocument();
  });

  it('Q-007: loading and retry states', async () => {
    const user = userEvent.setup();
    careersState.isLoading = true;
    careersState.isPending = true;
    careersState.result = undefined as unknown as PublicApiResult<PublicJobResponse[]>;
    const { unmount } = renderCareers();
    expect(screen.getByTestId('careers-loading')).toBeInTheDocument();
    unmount();

    careersState.isLoading = false;
    careersState.isPending = false;
    careersState.result = {
      ok: false,
      failureKind: 'network-offline',
      status: null,
      error: null,
      meta: null,
      retryAfterSeconds: null,
      supportIds: {},
      privateStateCleared: false,
    };
    renderCareers();
    await user.click(screen.getByRole('button', { name: /Retry|إعادة|network\.retry/i }));
    expect(careersState.refetch).toHaveBeenCalled();
  });

  it('Q-007: client filter no-match state', () => {
    careersState.search = { query: undefined, jobType: 'INTERNSHIP', page: undefined };
    renderCareers();
    expect(screen.getByTestId('careers-no-match')).toBeInTheDocument();
  });

  it('Q-008: list marks state preservation for return from Job Detail', () => {
    renderCareers();
    expect(screen.getByTestId('careers-list')).toHaveAttribute(
      'data-state-preserved',
      'search-filter-page-scroll',
    );
  });

  it('Q-014/Q-015: exposes privacy access and main landmark for a11y', () => {
    renderCareers();
    expect(screen.getByTestId('applicant-privacy-access')).toBeInTheDocument();
    expect(screen.getByRole('main')).toHaveAttribute('data-route', 'careers');
    expect(screen.getByRole('heading', { level: 1 })).toBeInTheDocument();
  });
});
