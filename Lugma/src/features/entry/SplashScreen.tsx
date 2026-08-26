import { router } from 'expo-router';
import { useCallback, useEffect, useRef, useState } from 'react';
import { Animated, Easing, Image, Pressable, StyleSheet, View } from 'react-native';
import { ApiError } from '@/shared/api/errors';
import { runtime } from '@/shared/config/runtime';
import { authApi } from '@/features/auth/auth-api';
import { resolveAuthenticatedDestination } from '@/features/catalog/authenticated-destination';
import { getLocale, setLocale, type AppLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { entryAssets } from './assets';
import { readEntryPreferences } from './preferences';
import { ScreenBackground } from './ScreenBackground';
import { SaudiBurgerChase } from './SaudiBurgerChase';
import { loadStartupContent } from './startup-service';
import { resolveStartupDestination } from './startup-routing';

// Avoid a visual flash without making fast devices wait for a decorative screen.
const MINIMUM_SPLASH_MS = 250;
const STARTUP_DEADLINE_MS = 12_000;
const copy = {
  ar: {
    loadingTitle: 'جاري التحميل...',
    loading: 'يتم الآن الاتصال بخوادم لقمة، الرجاء الانتظار',
    offline: 'لا يوجد اتصال بالإنترنت. تحقق من الشبكة ثم حاول مجدداً.',
    error: 'تعذر الاتصال بخوادم لقمة. حاول مرة أخرى.',
    backendHint: 'إذا كنت تستخدم جهاز موبايل فعلي، تأكد أن رابط الخادم قابل للوصول من الجهاز.',
    retry: 'إعادة المحاولة',
  },
  en: {
    loadingTitle: 'Loading...',
    loading: 'Connecting to Luqma servers. Please wait.',
    offline: 'No internet connection. Check your network and try again.',
    error: 'Could not connect to Luqma servers. Please try again.',
    backendHint: 'If you are using a physical device, make sure the backend URL is reachable from the phone.',
    retry: 'Try again',
  },
} as const;

export function SplashScreen() {
  const [status, setStatus] = useState<'loading' | 'offline' | 'error'>('loading');
  const [backendHint, setBackendHint] = useState<string | null>(null);
  const initialLocale = getLocale();
  const [displayLocale, setDisplayLocale] = useState<AppLocale>(initialLocale);
  const [rotation] = useState(() => new Animated.Value(0));
  const mounted = useRef(true);
  const attempt = useRef(0);
  const startupTimeout = useRef<ReturnType<typeof setTimeout> | null>(null);
  const displayLocaleRef = useRef<AppLocale>(initialLocale);
  const requestedLocale = useRef<AppLocale | null>(null);
  const localeSave = useRef<Promise<unknown> | null>(null);

  const start = useCallback(async () => {
    const currentAttempt = ++attempt.current;
    const started = Date.now();
    setBackendHint(null);
    setStatus('loading');
    const deadline = new Promise<never>((_, reject) => {
      startupTimeout.current = setTimeout(
        () => reject(new ApiError('TIMEOUT', 'App startup timed out')),
        STARTUP_DEADLINE_MS,
      );
    });
    try {
      const { destination, selected } = await Promise.race([
        (async () => {
          const [preferences, , authenticated] = await Promise.all([
            readEntryPreferences(),
            loadStartupContent(),
            authApi.restoreSession(),
          ]);
          const authenticatedDestination = authenticated
            ? await resolveAuthenticatedDestination()
            : undefined;
          await new Promise(resolve => setTimeout(resolve, Math.max(0, MINIMUM_SPLASH_MS - (Date.now() - started))));
          if (localeSave.current) await localeSave.current;
          return {
            selected: requestedLocale.current ?? preferences.locale ?? displayLocaleRef.current,
            destination: authenticatedDestination
              ?? resolveStartupDestination(preferences, authenticated),
          };
        })(),
        deadline,
      ]);
      if (!mounted.current || attempt.current !== currentAttempt) return;
      router.replace(destination === '/language'
        ? { pathname: '/language', params: { selected } }
        : destination);
    } catch (error) {
      if (!mounted.current || attempt.current !== currentAttempt) return;
      const offline = error instanceof ApiError && error.code === 'OFFLINE';
      setStatus(offline ? 'offline' : 'error');
      setBackendHint(
        offline
          ? copy[displayLocaleRef.current].offline
          : `${copy[displayLocaleRef.current].backendHint}\n${runtime.apiUrl}`,
      );
    } finally {
      if (attempt.current === currentAttempt && startupTimeout.current) {
        clearTimeout(startupTimeout.current);
        startupTimeout.current = null;
      }
    }
  }, []);

  const retry = () => { setStatus('loading'); void start(); };

  useEffect(() => {
    mounted.current = true;
    const kickoff = setTimeout(() => void start(), 0);
    const animation = Animated.loop(Animated.timing(rotation, { toValue: 1, duration: 1300, easing: Easing.linear, useNativeDriver: true })); animation.start();
    return () => {
      clearTimeout(kickoff);
      if (startupTimeout.current) clearTimeout(startupTimeout.current);
      startupTimeout.current = null;
      attempt.current += 1;
      mounted.current = false;
      animation.stop();
    };
  }, [rotation, start]);

  const chooseLanguage = async (locale: AppLocale) => {
    displayLocaleRef.current = locale;
    setDisplayLocale(locale);
    requestedLocale.current = locale;
    localeSave.current = setLocale(locale);
    await localeSave.current;
  };
  return <ScreenBackground source={entryAssets.splashBackground} mirror>
    <SaudiBurgerChase />
    <View style={styles.content}>
      <Image source={displayLocale === 'ar' ? entryAssets.logoArabic : entryAssets.logoEnglish} resizeMode="contain" style={styles.logo} accessibilityLabel={displayLocale === 'ar' ? 'لقمة' : 'Luqma'} />
      <Text style={styles.loadingTitle}>{copy[displayLocale].loadingTitle}</Text>
      <View style={styles.fruits}>{entryAssets.loading.map((source, index) => <View key={index} testID={`loading-icon-shadow-${index}`} style={styles.fruitShadow}><Animated.Image source={source} style={[styles.fruit, { transform: [{ rotate: rotation.interpolate({ inputRange: [0, 1], outputRange: index % 2 === 0 ? ['0deg', '360deg'] : ['0deg', '-360deg'] }) }] }]} resizeMode="contain" /></View>)}</View>
      <View style={styles.statusCard} accessibilityLiveRegion="polite">
        <Image testID="loading-cloud" source={entryAssets.cloud} resizeMode="contain" style={[styles.cloud, status !== 'loading' && styles.cloudError]} />
        <Text style={[styles.statusText, status !== 'loading' && styles.statusTextError]}>{copy[displayLocale][status]}</Text>
        {backendHint ? <Text style={styles.statusHint}>{backendHint}</Text> : null}
        {status !== 'loading' ? <Pressable accessibilityRole="button" onPress={retry} style={styles.retry}><Text style={styles.retryText}>{copy[displayLocale].retry}</Text></Pressable> : null}
      </View>
      <View style={styles.languageRow}>
        <Pressable accessibilityRole="button" accessibilityLabel="Continue in English" onPress={() => void chooseLanguage('en')} style={[styles.languageButton, styles.secondary]}><Text style={styles.secondaryText}>English</Text></Pressable>
        <Pressable accessibilityRole="button" accessibilityLabel="المتابعة بالعربية" onPress={() => void chooseLanguage('ar')} style={[styles.languageButton, styles.primary]}><Text style={styles.primaryText}>العربية</Text></Pressable>
      </View>
    </View>
  </ScreenBackground>;
}

const shadow = { shadowColor: '#17231D', shadowOffset: { width: 0, height: 5 }, shadowOpacity: 0.28, shadowRadius: 8, elevation: 8 } as const;
const styles = StyleSheet.create({
  content: { flex: 1, zIndex: 1, alignItems: 'center', paddingHorizontal: 32, paddingTop: '27%', paddingBottom: 31 },
  logo: { width: '93%', height: '34%', transform: [{ translateY: 10 }] }, loadingTitle: { color: '#08734F', fontSize: 27, fontWeight: '700', textShadowColor: '#AAB4AC', textShadowOffset: { width: 1, height: 2 }, textShadowRadius: 3, marginTop: -16, transform: [{ translateY: 43 }] },
  fruits: { flexDirection: 'row', gap: 8, marginTop: 10, transform: [{ translateY: 43 }] }, fruitShadow: { width: 38, height: 38, borderRadius: 19, shadowColor: '#17231D', shadowOffset: { width: 0, height: 0 }, shadowOpacity: 0.32, shadowRadius: 5, boxShadow: [{ offsetX: 0, offsetY: 0, blurRadius: 5, color: 'rgba(23,35,29,0.32)' }] }, fruit: { width: 38, height: 38 },
  statusCard: { ...shadow, width: '84%', height: 230, borderRadius: 36, backgroundColor: 'rgba(241,249,245,0.94)', alignItems: 'center', justifyContent: 'center', paddingHorizontal: 18, paddingVertical: 14, marginTop: '11%', overflow: 'hidden', transform: [{ translateY: 43 }] },
  cloud: { width: '91.2%', height: 132 }, cloudError: { width: '72%', height: 98.4 }, statusText: { color: '#08734F', textAlign: 'center', fontSize: 23, lineHeight: 36, fontWeight: '600', maxWidth: 310 }, statusTextError: { fontSize: 18, lineHeight: 27 },
  statusHint: { color: '#0b5d43', textAlign: 'center', marginTop: 8, fontSize: 13, lineHeight: 18, maxWidth: 280 },
  retry: { minHeight: 48, paddingHorizontal: 24, justifyContent: 'center', borderRadius: 24, backgroundColor: '#08734F', marginTop: 8 }, retryText: { color: 'white', fontSize: 17, fontWeight: '700' },
  languageRow: { marginTop: 'auto', width: '100%', flexDirection: 'row', gap: 14 }, languageButton: { ...shadow, flex: 1, height: 60, borderRadius: 30, alignItems: 'center', justifyContent: 'center' }, primary: { backgroundColor: '#17765F' }, secondary: { backgroundColor: '#E7F0EB' }, primaryText: { color: 'white', fontSize: 25, fontWeight: '700' }, secondaryText: { color: '#17765F', fontSize: 25, fontWeight: '700' },
});
