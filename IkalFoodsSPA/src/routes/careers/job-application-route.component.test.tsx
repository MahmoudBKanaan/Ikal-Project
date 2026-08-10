import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

import { JobApplicationRoute } from './JobApplicationRoute';

import type { PublicJobResponse } from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';
import type { ReactNode } from 'react';

const jobState = vi.hoisted(() => ({
  jobId: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1',
  result: null as unknown as PublicApiResult<PublicJobResponse>,
  isLoading: false,
  isPending: false,
  refetch: vi.fn(async () => undefined),
}));

vi.mock('@tanstack/react-router', () => ({
  getRouteApi: () => ({
    useParams: () => ({ jobId: jobState.jobId }),
  }),
  Link: ({ children, to }: { children: ReactNode; to: string }) => (
    <a href={typeof to === 'string' ? to : '/'}>{children}</a>
  ),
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
        body: 'Published applicant privacy body for local SPA tests.',
        publishedAt: '2026-06-01T00:00:00Z',
      },
      meta: {
        requestId: '10000000-0000-4000-8000-000000000090',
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
      requestId: '10000000-0000-4000-8000-000000000091',
      timestamp: '2026-08-02T12:00:00Z',
      locale: 'en',
      direction: 'ltr',
    },
    status: 200,
    supportIds: {},
  };
}

function renderApply() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <JobApplicationRoute />
    </QueryClientProvider>,
  );
}

describe('JobApplicationRoute S-001–S-007', () => {
  beforeEach(() => {
    jobState.jobId = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1';
    jobState.isLoading = false;
    jobState.isPending = false;
    jobState.refetch.mockClear();
    jobState.result = success({
      id: jobState.jobId,
      title: 'Barista',
      description: 'Serve guests.',
      requirements: 'Food safety',
      jobType: 'FULL_TIME',
      publishedAt: '2026-06-01T00:00:00Z',
    });
    sessionStorage.clear();
    localStorage.clear();
  });

  it('S-001/S-002: revalidates job and stays outside public nav chrome markers', async () => {
    renderApply();
    await waitFor(() => {
      expect(jobState.refetch).toHaveBeenCalled();
    });
    expect(screen.getByRole('heading', { name: 'Barista' })).toBeInTheDocument();
    expect(document.querySelector('[data-public-nav="absent"]')).toBeInTheDocument();
    expect(document.querySelector('[data-bottom-nav="hidden"]')).toBeInTheDocument();
  });

  it('S-003/S-005/S-015/S-019/S-020: gates, recruitment consent, dev CAPTCHA', async () => {
    const user = userEvent.setup();
    renderApply();

    expect(screen.getByTestId('application-step-personal')).toBeInTheDocument();
    await user.type(screen.getByLabelText(/full name|الاسم|nameLabel/i), 'Sara Applicant');
    await user.type(screen.getByLabelText(/email|البريد|emailLabel/i), 'sara@example.test');
    await user.type(screen.getByLabelText(/mobile|الجوال|phoneLabel/i), '+966501234567');
    await user.click(screen.getByRole('button', { name: /continue|متابعة/i }));

    expect(await screen.findByTestId('application-step-details')).toBeInTheDocument();
    await user.type(screen.getByLabelText(/cover|خطاب|coverLetterLabel/i), 'I am interested.');
    await user.click(screen.getByRole('button', { name: /continue|متابعة/i }));

    expect(await screen.findByTestId('application-step-review')).toBeInTheDocument();
    const primary = screen.getByTestId('application-primary-action');
    expect(primary).toBeDisabled();

    // S-019: recruitment consent scope, unchecked by default, not marketing.
    const consent = screen.getByTestId('application-recruitment-consent');
    expect(consent).toHaveAttribute('data-consent-scope', 'recruitment-only');
    expect(consent).toHaveAttribute('data-marketing-opt-in', 'false');
    expect(screen.getByRole('checkbox')).not.toBeChecked();

    // S-015: consent alone is insufficient without a clean CV.
    await user.click(screen.getByRole('checkbox'));
    expect(primary).toBeDisabled();
    expect(screen.getByTestId('application-clean-cv-gate')).toBeInTheDocument();

    // S-018: published notice body is rendered when available.
    expect(screen.getByTestId('applicant-privacy-body')).toHaveTextContent(
      'Published applicant privacy body for local SPA tests.',
    );

    // S-020: local CAPTCHA path marker when backend does not require a provider.
    expect(screen.getByTestId('captcha-dev-mode')).toBeInTheDocument();
    expect(screen.getByTestId('application-dev-captcha-marker')).toBeInTheDocument();
  });

  it('S-006/S-007: temporary progress warning and no web storage draft', () => {
    renderApply();
    expect(screen.getByTestId('application-temp-warning')).toBeInTheDocument();
    expect(document.querySelector('[data-ephemeral-draft="memory-only"]')).toBeInTheDocument();
    expect(sessionStorage.length).toBe(0);
    expect(localStorage.length).toBe(0);
  });

  it('S-002: unavailable job blocks the application form', () => {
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
    renderApply();
    expect(screen.getByTestId('job-detail-unavailable')).toBeInTheDocument();
    expect(screen.queryByTestId('application-step-personal')).not.toBeInTheDocument();
  });
});
