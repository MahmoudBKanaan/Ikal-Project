import { i18n } from '@shared/i18n/i18n';
import {
  BrandCard,
  CTASection,
  HeroSection,
  PublishedPageRenderer,
  SafeHtml,
  ServiceCard,
  StatePanel,
  Timeline,
  ValueCard,
  sanitizePublishedHtml,
} from '@shared/ui';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

import type { PublicPageResponse } from '@shared/api/generated/types.gen';

vi.mock('@tanstack/react-router', () => ({
  Link: ({
    children,
    className,
    to,
    params,
    ...rest
  }: {
    children: React.ReactNode;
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
}));

describe('content primitives M-011–M-015', () => {
  it('M-011: sanitizes rich text and demotes headings in PublishedPageRenderer', () => {
    const dirty =
      '<p>Hello</p><script>alert(1)</script><h2>Section</h2><a href="javascript:alert(1)">x</a>';
    const clean = sanitizePublishedHtml(dirty, { demoteHeadings: true, baseHeadingLevel: 2 });
    expect(clean).toContain('<p>Hello</p>');
    expect(clean).not.toContain('script');
    expect(clean).not.toContain('javascript:');
    expect(clean).toContain('<h2>');

    const page: PublicPageResponse = {
      slug: 'about',
      title: 'About',
      contentBlocks: [
        {
          blockKey: 'story',
          type: 'RICH_TEXT',
          sortOrder: 1,
          content: '<p>Origin in Abha</p><img src=x onerror=alert(1) />',
        },
        {
          blockKey: 'hero',
          type: 'HERO',
          sortOrder: 0,
          content: 'Our story',
        },
      ],
    };

    render(<PublishedPageRenderer baseHeadingLevel={2} page={page} showPageTitle />);
    expect(screen.getByRole('heading', { level: 2, name: 'About' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 2, name: 'Our story' })).toBeInTheDocument();
    expect(screen.getByText('Origin in Abha')).toBeInTheDocument();
    expect(document.querySelector('script')).not.toBeInTheDocument();
  });

  it('M-012: hero applies contrast scrim when media is present', () => {
    render(
      <HeroSection
        mediaAlt="Food and hospitality"
        mediaSrc="/media/hero.jpg"
        primaryCta={{ label: 'Brands', to: '/brands' }}
        proposition="Premium multi-brand hospitality"
        title="Ikal Foods"
      />,
    );

    expect(screen.getByRole('heading', { name: 'Ikal Foods' })).toBeInTheDocument();
    expect(document.querySelector('.content-hero__scrim')).toBeInTheDocument();
    expect(screen.getByRole('img', { name: 'Food and hospitality' })).toHaveAttribute(
      'src',
      '/media/hero.jpg',
    );
    expect(screen.getByRole('link', { name: 'Brands' })).toHaveAttribute('href', '/brands');
  });

  it('M-013: brand and service cards render backend fields on elevated cards', () => {
    render(
      <>
        <BrandCard
          actionLabel="View brand"
          brand={{
            brandCode: 'shhala',
            displayName: "SH'Hala",
            displayDescription: 'Drive-through cafe',
            brandType: 'DRIVE_THROUGH_CAFE',
            positioning: 'CORE',
          }}
        />
        <ServiceCard
          ctaLabel="Contact"
          ctaTo="/contact"
          description="Dedicated brand applications where available."
          icon="storefront"
          qualifier="Availability varies by brand"
          title="Digital ordering"
        />
      </>,
    );

    expect(screen.getByRole('heading', { name: "SH'Hala" })).toBeInTheDocument();
    expect(screen.getByText('Drive-through cafe')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /View brand/i })).toHaveAttribute(
      'href',
      '/brands/shhala',
    );
    expect(screen.getByRole('heading', { name: 'Digital ordering' })).toBeInTheDocument();
    expect(screen.getByText('Availability varies by brand')).toBeInTheDocument();
    const serviceTitle = screen.getByRole('heading', { name: 'Digital ordering' });
    const serviceHeader = serviceTitle.closest('.service-card__header');
    expect(serviceHeader).toBeInTheDocument();
    expect(serviceHeader?.querySelector('.service-card__icon')).toBeInTheDocument();
  });

  it('localizes brand positioning and omits its information icon', async () => {
    await i18n.changeLanguage('ar');

    const { rerender } = render(
      <BrandCard
        brand={{
          brandCode: 'value-brand',
          displayName: 'علامة القيمة',
          brandType: 'CASUAL_FAST_FOOD',
          positioning: 'VALUE',
        }}
      />,
    );

    const arabicBadge = screen.getByText('اقتصادي').closest('.m3-badge');
    expect(arabicBadge).not.toBeNull();
    expect(arabicBadge?.querySelector('.m3-badge__icon')).toBeNull();
    expect(screen.getByText('مطعم وجبات سريعة')).toBeInTheDocument();

    await i18n.changeLanguage('en');
    rerender(
      <BrandCard
        brand={{
          brandCode: 'value-brand',
          displayName: 'Value brand',
          brandType: 'CASUAL_FAST_FOOD',
          positioning: 'VALUE',
        }}
      />,
    );
    expect(screen.getByText('Value')).toBeInTheDocument();
    expect(screen.getByText('Casual fast food')).toBeInTheDocument();

    await i18n.changeLanguage('ar');
  });

  it('M-014: timeline and value card use business icons and published copy', () => {
    render(
      <>
        <Timeline
          items={[
            {
              id: '1',
              title: 'Origin in Abha',
              period: 'Founding chapter',
              description: 'Building multi-brand hospitality.',
              icon: 'location',
            },
          ]}
          label="Company milestones"
        />
        <ValueCard description="Clear bilingual channels." icon="language" title="Clarity" />
      </>,
    );

    expect(screen.getByRole('list', { name: 'Company milestones' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Origin in Abha' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Clarity' })).toBeInTheDocument();
    expect(document.querySelector('.value-card .material-symbols-rounded')).toHaveTextContent(
      'language',
    );
  });

  it('M-015: CTA section and state panel variants support recovery actions', async () => {
    const user = userEvent.setup();
    const onRetry = vi.fn();
    render(
      <>
        <CTASection
          actionLabel="Contact us"
          actionTo="/contact"
          description="Public enquiries"
          title="Get in touch"
        />
        <StatePanel
          description="Try again when ready."
          onRetry={onRetry}
          title="Could not load"
          variant="error"
        />
        <SafeHtml html="<p>Sanitized <strong>block</strong></p>" />
      </>,
    );

    expect(screen.getByRole('link', { name: 'Contact us' })).toHaveAttribute('href', '/contact');
    expect(screen.getByRole('alert')).toHaveAttribute('data-variant', 'error');
    await user.click(screen.getByRole('button', { name: /Retry|إعادة/i }));
    expect(onRetry).toHaveBeenCalledOnce();
    expect(screen.getByText('Sanitized')).toBeInTheDocument();
  });

  it('X-002: state panels expose status/alert roles with icon + text (not color alone)', () => {
    render(
      <>
        <StatePanel description="Saved" title="Success" variant="success" />
        <StatePanel description="Note" title="Info" variant="information" />
        <StatePanel description="Offline" title="Warning" variant="offline" />
        <StatePanel description="Failed" title="Error" variant="error" />
      </>,
    );

    expect(document.querySelector('.state-panel[data-variant="success"]')).toHaveAttribute(
      'role',
      'status',
    );
    expect(document.querySelector('.state-panel[data-variant="information"]')).toHaveAttribute(
      'data-state',
      'information',
    );
    expect(document.querySelector('.state-panel[data-variant="error"]')).toHaveAttribute(
      'role',
      'alert',
    );
    expect(screen.getByRole('heading', { name: 'Success' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Error' })).toBeInTheDocument();
    // Decorative icons accompany text for every semantic panel.
    expect(
      document.querySelectorAll('.state-panel .material-symbols-rounded').length,
    ).toBeGreaterThanOrEqual(4);
  });
});
