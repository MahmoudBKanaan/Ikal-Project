import { formatBackendInstant } from '@shared/i18n/backend-instant';
import { useActiveLocale } from '@shared/i18n/use-active-locale';
import { useTranslation } from 'react-i18next';

type LocalizedInstantProps = {
  value: unknown;
};

export function LocalizedInstant({ value }: LocalizedInstantProps) {
  const locale = useActiveLocale();
  const { t } = useTranslation();
  const formatted = formatBackendInstant(value, locale);
  if (!formatted || typeof value !== 'string') {
    return <span>{t('dateTime.invalid')}</span>;
  }
  return (
    <time dateTime={value} title={t('dateTime.riyadhTime')}>
      {formatted}
    </time>
  );
}
