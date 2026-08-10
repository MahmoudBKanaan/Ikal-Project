import { localizedQueryKey } from '@shared/api/locale-query-key';
import { i18n } from '@shared/i18n/i18n';
import { LanguageSwitch } from '@shared/i18n/LanguageSwitch';
import { LocaleDocumentSync } from '@shared/i18n/LocaleDocumentSync';
import { useActiveLocale } from '@shared/i18n/use-active-locale';
import { QueryClient, QueryClientProvider, useQuery } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

type BusinessProbeProps = { load: (locale: 'ar' | 'en') => Promise<string> };

function BusinessProbe({ load }: BusinessProbeProps) {
  const locale = useActiveLocale();
  const { data = 'loading' } = useQuery({
    queryFn: () => load(locale),
    queryKey: localizedQueryKey(locale, 'business', 'home'),
    staleTime: Number.POSITIVE_INFINITY,
  });
  return <output>{data}</output>;
}

describe('LanguageSwitch', () => {
  it('updates lang and dir while preserving the complete safe URL state', async () => {
    const user = userEvent.setup();
    await i18n.changeLanguage('ar');
    window.history.replaceState({}, '', '/careers?search=%D9%85%D8%AF%D9%8A%D8%B1#results');
    const originalUrl = window.location.href;
    const queryClient = new QueryClient();

    render(
      <QueryClientProvider client={queryClient}>
        <LocaleDocumentSync />
        <LanguageSwitch />
      </QueryClientProvider>,
    );

    expect(document.documentElement).toHaveAttribute('lang', 'ar');
    expect(document.documentElement).toHaveAttribute('dir', 'rtl');
    await user.click(screen.getByRole('button', { name: /English/u }));

    expect(document.documentElement).toHaveAttribute('lang', 'en');
    expect(document.documentElement).toHaveAttribute('dir', 'ltr');
    expect(window.location.href).toBe(originalUrl);

    await i18n.changeLanguage('ar');
    window.history.replaceState({}, '', '/');
    queryClient.clear();
  });

  it('invalidates cached destination-locale business content and refetches it', async () => {
    const user = userEvent.setup();
    await i18n.changeLanguage('ar');
    const load = vi.fn((locale: 'ar' | 'en') => Promise.resolve(`fresh-${locale}`));
    const queryClient = new QueryClient({
      defaultOptions: { queries: { retry: false, staleTime: Number.POSITIVE_INFINITY } },
    });
    queryClient.setQueryData(localizedQueryKey('en', 'business', 'home'), 'stale-en');

    render(
      <QueryClientProvider client={queryClient}>
        <LanguageSwitch />
        <BusinessProbe load={load} />
      </QueryClientProvider>,
    );

    expect(await screen.findByText('fresh-ar')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /English/u }));
    expect(await screen.findByText('fresh-en')).toBeInTheDocument();
    expect(load).toHaveBeenCalledWith('ar');
    expect(load).toHaveBeenCalledWith('en');

    await i18n.changeLanguage('ar');
    queryClient.clear();
  });
});
