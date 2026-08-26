import NetInfo from '@react-native-community/netinfo';
import { onlineManager, useQueryClient } from '@tanstack/react-query';
import { usePathname } from 'expo-router';
import {
  createContext,
  type PropsWithChildren,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';
import { StyleSheet, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { getLocale } from '@/shared/i18n';
import { tokens } from '@/shared/theme/tokens';
import { AppText as Text } from '@/shared/ui/AppText';
import { resolveNetworkState } from './network-state';

const OFFLINE_BANNER_DELAY_MS = 5_000;
const BACK_ONLINE_DURATION_MS = 2_500;

type ConnectivityStatus = 'unknown' | 'online' | 'offline';
type BannerStatus = 'hidden' | 'offline' | 'back-online';

interface ConnectivityValue {
  status: ConnectivityStatus;
  isOnline: boolean;
}

const ConnectivityContext = createContext<ConnectivityValue>({
  status: 'unknown',
  isOnline: true,
});

export function ConnectivityProvider({ children }: PropsWithChildren) {
  const queryClient = useQueryClient();
  const pathname = usePathname();
  const insets = useSafeAreaInsets();
  const [status, setStatus] = useState<ConnectivityStatus>('unknown');
  const [banner, setBanner] = useState<BannerStatus>('hidden');
  const statusRef = useRef<ConnectivityStatus>('unknown');
  const bannerRef = useRef<BannerStatus>('hidden');
  const offlineTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const recoveryTimer = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    const clearOfflineTimer = () => {
      if (offlineTimer.current) clearTimeout(offlineTimer.current);
      offlineTimer.current = null;
    };
    const clearRecoveryTimer = () => {
      if (recoveryTimer.current) clearTimeout(recoveryTimer.current);
      recoveryTimer.current = null;
    };
    const setBannerStatus = (next: BannerStatus) => {
      bannerRef.current = next;
      setBanner(next);
    };

    const unsubscribe = NetInfo.addEventListener((networkState) => {
      const connected = resolveNetworkState(networkState);
      if (connected === null) return;

      onlineManager.setOnline(connected);
      const previousStatus = statusRef.current;
      const nextStatus: ConnectivityStatus = connected ? 'online' : 'offline';
      statusRef.current = nextStatus;
      setStatus(nextStatus);

      if (!connected) {
        clearRecoveryTimer();
        if (bannerRef.current === 'back-online') {
          setBannerStatus('hidden');
        }
        if (!offlineTimer.current && bannerRef.current !== 'offline') {
          offlineTimer.current = setTimeout(() => {
            offlineTimer.current = null;
            setBannerStatus('offline');
          }, OFFLINE_BANNER_DELAY_MS);
        }
        return;
      }

      clearOfflineTimer();
      if (previousStatus === 'offline' && bannerRef.current === 'offline') {
        setBannerStatus('back-online');
        void queryClient.invalidateQueries({ refetchType: 'active' });
        clearRecoveryTimer();
        recoveryTimer.current = setTimeout(() => {
          recoveryTimer.current = null;
          setBannerStatus('hidden');
        }, BACK_ONLINE_DURATION_MS);
      } else if (bannerRef.current !== 'hidden') {
        setBannerStatus('hidden');
      }
    });

    return () => {
      unsubscribe();
      clearOfflineTimer();
      clearRecoveryTimer();
    };
  }, [queryClient]);

  const value = useMemo<ConnectivityValue>(
    () => ({ status, isOnline: status !== 'offline' }),
    [status],
  );
  const locale = getLocale();
  const hideOnStartupScreen = pathname === '/';

  return (
    <ConnectivityContext.Provider value={value}>
      {children}
      {!hideOnStartupScreen && banner !== 'hidden' ? (
        <View
          accessibilityLiveRegion="polite"
          pointerEvents="none"
          style={[
            styles.banner,
            { top: insets.top + tokens.spacing.xs },
            banner === 'offline' ? styles.offline : styles.recovered,
          ]}
          testID={`connectivity-${banner}`}
        >
          <Text
            style={[
              styles.text,
              banner === 'back-online' && styles.recoveredText,
            ]}
          >
            {banner === 'offline'
              ? locale === 'ar'
                ? 'لا يوجد اتصال. يمكنك التصفح، لكن الطلبات والتغييرات غير متاحة.'
                : 'You’re offline. You can browse, but orders and changes are unavailable.'
              : locale === 'ar'
                ? 'تم استعادة الاتصال. جارٍ تحديث البيانات…'
                : 'Back online. Refreshing data…'}
          </Text>
        </View>
      ) : null}
    </ConnectivityContext.Provider>
  );
}

export function useConnectivity(): ConnectivityValue {
  return useContext(ConnectivityContext);
}

const styles = StyleSheet.create({
  banner: {
    position: 'absolute',
    left: tokens.spacing.md,
    right: tokens.spacing.md,
    zIndex: 10_000,
    minHeight: tokens.touchTarget,
    justifyContent: 'center',
    borderRadius: tokens.radius.lg,
    paddingHorizontal: tokens.spacing.md,
    paddingVertical: tokens.spacing.sm,
    shadowColor: '#000000',
    shadowOffset: { width: 0, height: 3 },
    shadowOpacity: 0.24,
    shadowRadius: 5,
    elevation: 8,
  },
  offline: {
    backgroundColor: '#FFF4D9',
  },
  recovered: {
    backgroundColor: '#E2F4EA',
  },
  text: {
    color: '#6D4A00',
    textAlign: 'center',
    fontSize: tokens.typography.label,
    fontWeight: '700',
    lineHeight: 20,
  },
  recoveredText: {
    color: '#08734F',
  },
});
