import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';

import { ContactRoute } from './ContactRoute';

import type { PublicPageResponse } from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';
import type { ReactNode } from 'react';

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

vi.mock('@entities/legal-document/use-public-legal-document', () => ({
  usePublicLegalDocument: () => ({
    data: {
      ok: true,
      data: {
        type: 'CUSTOMER_PRIVACY_NOTICE',
        title: 'Contact Privacy Notice',
        version: '1.0',
        body: 'Published contact privacy body for local tests.',
      },
      meta: {
        requestId: '10000000-0000-4000-8000-000000000060',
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

function success(data: PublicPageResponse): PublicApiResult<PublicPageResponse> {
  return {
    ok: true,
    data,
    meta: {
      requestId: '10000000-0000-4000-8000-000000000061',
      timestamp: '2026-08-02T12:00:00Z',
      locale: 'en',
      direction: 'ltr',
    },
    status: 200,
    supportIds: {},
  };
}

function renderContact() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <ContactRoute />
    </QueryClientProvider>,
  );
}

describe('ContactRoute R-001–R-006', () => {
  beforeEach(() => {
    pageState.isLoading = false;
    pageState.isPending = false;
    pageState.result = success({
      slug: 'contact',
      title: 'Contact Ikal',
      pageType: 'CONTACT',
      contentBlocks: [
        {
          blockKey: 'hero',
          type: 'HERO',
          sortOrder: 1,
          content: 'Contact Ikal\nPublic channel',
        },
        {
          blockKey: 'contact-details',
          type: 'CONTACT_DETAILS',
          sortOrder: 2,
          content: 'Call +966501234567\nhello@example.test',
        },
      ],
    });
  });

  it('R-001/R-002: connects Contact page and renders backend channels only', () => {
    renderContact();
    expect(screen.getByRole('heading', { level: 1, name: 'Contact Ikal' })).toBeInTheDocument();
    expect(screen.getByTestId('contact-channels')).toBeInTheDocument();
    expect(document.querySelector('[data-channel-kind="phone"]')).toBeInTheDocument();
    expect(document.querySelector('[data-channel-kind="email"]')).toBeInTheDocument();
  });

  it('R-003/R-004/R-005: renders schema form with topics and M3 fields', () => {
    renderContact();
    expect(screen.getByTestId('contact-form')).toBeInTheDocument();
    expect(screen.getByRole('radiogroup')).toBeInTheDocument();
    expect(screen.getByLabelText(/name|الاسم|routes\.contact\.nameLabel/i)).toBeInTheDocument();
  });

  it('R-006: loads contact privacy notice from published projection', () => {
    renderContact();
    expect(screen.getByTestId('contact-privacy-notice')).toHaveAttribute(
      'data-notice-state',
      'customer-notice',
    );
    expect(screen.getByTestId('contact-privacy-notice')).toHaveTextContent(
      'Contact Privacy Notice',
    );
  });
});
