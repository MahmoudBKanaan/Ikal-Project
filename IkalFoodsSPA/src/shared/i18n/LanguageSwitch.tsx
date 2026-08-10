import { isQueryForLocale } from '@shared/api/query-keys';
import { cancelAllPublicQueries } from '@shared/api/query-lifecycle';
import { changeLocale } from '@shared/i18n/locale';
import { useActiveLocale } from '@shared/i18n/use-active-locale';
import { Icon } from '@shared/ui/Icon/Icon';
import { useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';

export function LanguageSwitch() {
  const locale = useActiveLocale();
  const queryClient = useQueryClient();
  const { t } = useTranslation();
  const [pending, setPending] = useState(false);
  const nextLocale = locale === 'ar' ? 'en' : 'ar';

  const switchLanguage = async () => {
    if (pending) return;
    setPending(true);
    try {
      // L-016: abort in-flight public reads before the locale partition changes.
      await cancelAllPublicQueries(queryClient);
      await changeLocale(nextLocale);
      await queryClient.invalidateQueries({
        predicate: (query) => isQueryForLocale(query.queryKey, nextLocale),
        refetchType: 'none',
      });
      await queryClient.refetchQueries({
        predicate: (query) => isQueryForLocale(query.queryKey, nextLocale),
        type: 'active',
      });
    } finally {
      setPending(false);
    }
  };

  return (
    <button
      aria-label={t('language.switchLabel', { language: t(`language.names.${nextLocale}`) })}
      className="language-switch m3-button--tonal"
      disabled={pending}
      lang={nextLocale}
      onClick={() => {
        void switchLanguage();
      }}
      type="button"
    >
      <Icon decorative name="language" />
      <span>{t(`language.names.${nextLocale}`)}</span>
    </button>
  );
}
