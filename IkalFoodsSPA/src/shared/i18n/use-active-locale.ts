import { getActiveLocale, subscribeToLocale } from '@shared/i18n/locale';
import { useSyncExternalStore } from 'react';

export function useActiveLocale() {
  return useSyncExternalStore(subscribeToLocale, getActiveLocale, getActiveLocale);
}
