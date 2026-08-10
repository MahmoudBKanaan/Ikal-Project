import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

import { JobDetailRoute } from './JobDetailRoute';

import type { PublicJobResponse } from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';
import type { ReactNode } from 'react';

const jobState = vi.hoisted(() => ({
  jobId: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1',
  result: null as unknown as PublicApiResult<PublicJobResponse>,
  isLoading: false,
  isPending: false,
  refetch: vi.fn(),
}));

vi.mock('@tanstack/react-router', () => ({
  getRouteApi: () => ({
    useParams: () => ({ jobId: jobState.jobId }),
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
    let href = typeof to === 'string' ? to : '/';
    if (params) {
      for (const [key, value] of Object.entries(params)) {
        href = href.replace(`$${key}`, value);
      }
    }
    return (
      <a className={className} href={href} {...rest}>
        {children}
      </a>
    );
  },
  useRouter: () => ({ history: { canGoBack: () => false, back: vi.fn() } }),
}));

vi.mock('@entities/job/use-public-job', () => ({
  usePublicJob: () => ({
    data: jobState.result,
    isLoading: jobState.isLoading,
    isPending: jobState.isPending,
    refetch: jobState.refetch,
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
        body: 'Published notice body.',
        publishedAt: '2026-01-01T00:00:00Z',
      },
      meta: {
        requestId: '10000000-0000-4000-8000-000000000051',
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

function success(data: PublicJobResponse): PublicApiResult<PublicJobResponse> {
  return {
    ok: true,
    data,
    meta: {
      requestId: '10000000-0000-4000-8000-000000000050',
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
      <JobDetailRoute />
    </QueryClientProvider>,
  );
}

describe('JobDetailRoute Q-009–Q-015', () => {
  beforeEach(() => {
    jobState.jobId = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1';
    jobState.isLoading = false;
    jobState.isPending = false;
    jobState.refetch.mockClear();
    jobState.result = success({
      id: jobState.jobId,
      title: 'Barista',
      description: 'Serve guests with care.',
      requirements: 'Food safety certificate',
      jobType: 'FULL_TIME',
      publishedAt: '2026-06-01T00:00:00Z',
    });
  });

  it('Q-009/Q-010: connects job id and renders summary + sections', () => {
    renderDetail();
    expect(screen.getByRole('heading', { level: 1, name: 'Barista' })).toBeInTheDocument();
    expect(screen.getByTestId('job-detail-summary')).toBeInTheDocument();
    expect(screen.getByTestId('job-detail-section-overview')).toBeInTheDocument();
    expect(screen.getByTestId('job-detail-section-requirements')).toBeInTheDocument();
    expect(screen.queryByText(/salary|visa|sponsor|guaranteed/i)).not.toBeInTheDocument();
  });

  it('Q-011: invention markers are false', () => {
    renderDetail();
    expect(document.querySelector('[data-invents-salary="false"]')).toBeInTheDocument();
    expect(document.querySelector('[data-invents-sponsorship="false"]')).toBeInTheDocument();
  });

  it('Q-012: Apply enabled for applicable published job', () => {
    renderDetail();
    const apply = screen.getByTestId('job-detail-apply').querySelector('a');
    expect(apply).toHaveAttribute('data-apply-enabled', 'true');
    expect(apply).toHaveAttribute('href', `/careers/${jobState.jobId}/apply`);
  });

  it('Q-013: missing job uses one generic unavailable surface without cause', () => {
    jobState.result = {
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
    const panel = screen.getByTestId('job-detail-unavailable');
    expect(panel).toHaveAttribute('data-surface', 'job-generic-unavailable');
    expect(panel).toHaveAttribute('data-reveal-cause', 'false');
    expect(panel).not.toHaveTextContent(/CLOSED|unpublished|expired/i);
    expect(screen.queryByTestId('job-detail-apply')).not.toBeInTheDocument();
  });

  it('Q-013: guessed job id uses the same generic unavailable surface', () => {
    jobState.jobId = 'not-a-real-job-id';
    renderDetail();
    expect(screen.getByTestId('job-detail-unavailable')).toHaveAttribute(
      'data-surface',
      'job-generic-unavailable',
    );
  });

  it('Q-014/S-018: renders applicant privacy access from published notice', () => {
    renderDetail();
    expect(screen.getByTestId('applicant-privacy-access')).toHaveAttribute(
      'data-notice-state',
      'published-with-body',
    );
    expect(screen.getByTestId('applicant-privacy-access')).toHaveTextContent(
      'Applicant Privacy Notice',
    );
    expect(screen.getByTestId('applicant-privacy-body')).toHaveTextContent(
      'Published notice body.',
    );
  });

  it('transport error allows retry', async () => {
    const user = userEvent.setup();
    jobState.result = {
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
    expect(jobState.refetch).toHaveBeenCalled();
  });
});
