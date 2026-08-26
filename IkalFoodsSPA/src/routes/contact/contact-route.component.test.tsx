import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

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
  Link: ({ children, className, to }: { children: ReactNode; className?: string; to: string }) => (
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

  it('R-003/R-004/R-005: renders an elevated M3 topic menu', async () => {
    const user = userEvent.setup();
    renderContact();
    expect(screen.getByTestId('contact-form')).toBeInTheDocument();
    const topicPicker = screen.getByRole('combobox', { name: /Topic|الموضوع/i });
    expect(topicPicker).toBeInTheDocument();
    expect(topicPicker.closest('.contact-form__topic-picker')).not.toBeNull();
    expect(topicPicker).toHaveAttribute('aria-haspopup', 'listbox');
    await user.click(topicPicker);
    const topicMenu = screen.getByRole('listbox', { name: /Topic|الموضوع/i });
    expect(topicMenu).toHaveClass('m3-topic-picker__menu');
    expect(topicMenu.querySelectorAll('a')).toHaveLength(0);
    expect(screen.getAllByRole('option').length).toBeGreaterThan(1);
    expect(screen.getByLabelText(/name|الاسم|routes\.contact\.nameLabel/i)).toBeInTheDocument();
  });

  it('renders the shared linked social destinations', () => {
    renderContact();
    const socialLinks = screen.getByTestId('contact-page-social-icons');
    expect(socialLinks.querySelectorAll('a[target="_blank"]')).toHaveLength(4);
    expect(socialLinks.querySelector('[data-social-platform="instagram"]')).toHaveAttribute(
      'href',
      'https://www.instagram.com/ikal.foods.demo',
    );
  });

  it('R-006: links the consent text to the privacy notice without a separate notice card', () => {
    renderContact();
    expect(screen.queryByTestId('contact-privacy-notice')).not.toBeInTheDocument();
    const privacyLink = screen.getByRole('link', {
      name: /privacy notice|إشعار الخصوصية/i,
    });
    expect(privacyLink).toHaveAttribute('href', '/privacy');
    expect(privacyLink).toHaveAttribute('target', '_blank');
    expect(privacyLink).toHaveAttribute('rel', 'noopener noreferrer');
  });
});
