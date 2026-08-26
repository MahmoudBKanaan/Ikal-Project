import { I18nManager } from 'react-native';
import * as i18n from '@/shared/i18n';

export function isEnglishLayout(): boolean {
  return typeof i18n.getLocale === 'function'
    ? i18n.getLocale() === 'en'
    : !I18nManager.isRTL;
}
