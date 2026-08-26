import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';

import { PrivacyRoute, TermsRoute } from './LegalRoutes';

import type { PublicLegalDocumentResponse } from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';
import type { ReactNode } from 'react';

const legalState = vi.hoisted(() => ({
  type: 'PRIVACY_POLICY',
  result: null as unknown as PublicApiResult<PublicLegalDocumentResponse>,
  isLoading: false,
  isPending: false,
  refetch: vi.fn(() => Promise.resolve(undefined)),
}));

vi.mock('@tanstack/react-router', () => ({
  Link: ({ children, to }: { children: ReactNode; to: string }) => (
    <a href={typeof to === 'string' ? to : '/'}>{children}</a>
  ),
  useRouterState: ({ select }: { select: (state: { location: { hash: string } }) => string }) =>
    select({ location: { hash: '' } }),
}));

vi.mock('@entities/legal-document/use-public-legal-document', () => ({
  usePublicLegalDocument: (type: string) => {
    legalState.type = type;
    return {
      data: legalState.result,
      isLoading: legalState.isLoading,
      isPending: legalState.isPending,
      refetch: legalState.refetch,
    };
  },
}));

function success(data: PublicLegalDocumentResponse): PublicApiResult<PublicLegalDocumentResponse> {
  return {
    ok: true,
    data,
    meta: {
      requestId: '10000000-0000-4000-8000-000000000070',
      timestamp: '2026-08-02T12:00:00Z',
      locale: 'en',
      direction: 'ltr',
    },
    status: 200,
    supportIds: {},
  };
}

function renderPrivacy() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <PrivacyRoute />
    </QueryClientProvider>,
  );
}

describe('Legal routes T-001–T-005', () => {
  beforeEach(() => {
    legalState.isLoading = false;
    legalState.isPending = false;
    legalState.refetch.mockClear();
    legalState.result = success({
      type: 'PRIVACY_POLICY',
      title: 'Privacy Policy',
      version: 'dev-1.0',
      publishedAt: '2026-08-01T00:00:00Z',
      body: '<h2>Scope</h2><p>Published privacy body for local tests.</p>',
    });
  });

  it('T-001: Privacy loads PRIVACY_POLICY type', async () => {
    renderPrivacy();
    await waitFor(() => {
      expect(legalState.type).toBe('PRIVACY_POLICY');
    });
    expect(screen.getByRole('heading', { name: 'Privacy Policy' })).toBeInTheDocument();
    expect(screen.getByTestId('legal-document-meta')).toHaveTextContent('dev-1.0');
    expect(screen.getByTestId('legal-document-body')).toHaveTextContent('Published privacy body');
    expect(screen.getByTestId('legal-document-toc')).toHaveTextContent('Scope');
    expect(screen.getByTestId('legal-related')).toBeInTheDocument();
  });

  it('T-002: Terms uses TERMS_AND_CONDITIONS type', async () => {
    legalState.result = success({
      type: 'TERMS_AND_CONDITIONS',
      title: 'Terms and Conditions',
      version: 'draft-not-published',
      body: '<p>Terms body</p>',
    });
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={client}>
        <TermsRoute />
      </QueryClientProvider>,
    );
    await waitFor(() => {
      expect(legalState.type).toBe('TERMS_AND_CONDITIONS');
    });
    expect(screen.getByRole('heading', { name: 'Terms and Conditions' })).toBeInTheDocument();
  });

  it('does not render the text size, print, or download toolbar on Privacy', () => {
    renderPrivacy();
    expect(screen.queryByTestId('legal-document-toolbar')).not.toBeInTheDocument();
    expect(screen.queryByTestId('legal-print')).not.toBeInTheDocument();
    expect(screen.queryByTestId('legal-download')).not.toBeInTheDocument();
  });

  it('does not render the text size, print, or download toolbar on Terms', () => {
    legalState.result = success({
      type: 'TERMS_AND_CONDITIONS',
      title: 'Terms and Conditions',
      version: 'dev-1.0',
      body: '<p>Terms body</p>',
    });
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={client}>
        <TermsRoute />
      </QueryClientProvider>,
    );
    expect(screen.queryByTestId('legal-document-toolbar')).not.toBeInTheDocument();
    expect(screen.queryByTestId('legal-print')).not.toBeInTheDocument();
    expect(screen.queryByTestId('legal-download')).not.toBeInTheDocument();
  });

  it('T-005: unavailable published document shows state panel', () => {
    legalState.result = {
      ok: false,
      failureKind: 'not-found',
      status: 404,
      error: null,
      meta: null,
      retryAfterSeconds: null,
      supportIds: {},
      privateStateCleared: false,
    };
    renderPrivacy();
    expect(screen.getByText(/unavailable|غير متاحة/i)).toBeInTheDocument();
  });
});
