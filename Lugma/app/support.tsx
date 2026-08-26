import { router, useLocalSearchParams } from 'expo-router';
import { getLocale } from '@/shared/i18n';
import { SupportModal } from '@/features/commerce/SupportModal';

export default function SupportRoute() {
  const params = useLocalSearchParams<{ orderId?: string | string[] }>();
  const orderId = Array.isArray(params.orderId) ? params.orderId[0] : params.orderId;
  return (
    <SupportModal
      visible
      orderId={orderId}
      rtl={getLocale() === 'ar'}
      onClose={() => {
        if (router.canGoBack()) router.back();
        else router.replace('/home');
      }}
    />
  );
}
