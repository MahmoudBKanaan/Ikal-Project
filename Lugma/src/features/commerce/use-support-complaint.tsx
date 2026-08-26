import { useCallback, useState } from 'react';
import { getLocale } from '@/shared/i18n';
import { SupportModal } from './SupportModal';

export function useSupportComplaint() {
  const [visible, setVisible] = useState(false);
  const [orderId, setOrderId] = useState<string>();
  const rtl = getLocale() === 'ar';
  const openSupport = useCallback((options?: { orderId?: string }) => {
    setOrderId(options?.orderId);
    setVisible(true);
  }, []);
  const closeSupport = useCallback(() => setVisible(false), []);
  return {
    openSupport,
    supportHost: visible ? (
      <SupportModal
        visible
        orderId={orderId}
        rtl={rtl}
        onClose={closeSupport}
      />
    ) : null,
  };
}
