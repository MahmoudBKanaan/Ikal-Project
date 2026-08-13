import * as Location from 'expo-location';
import { router } from 'expo-router';
import { useState } from 'react';
import { Image, Pressable, ScrollView, StyleSheet, View } from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { getLocale } from '@/shared/i18n';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { useCartStore } from '@/features/cart/store';
import { catalogAssets } from './assets';
import { useCatalogContext } from './store';
import { defaultOutlet, nearestOutlet } from './outlet-api';
import { useOutlets } from './use-outlets';

export function LocationScreen() {
  const locale = getLocale(); const rtl = locale === 'ar'; const outlets = useOutlets();
  const selectOutlet = useCatalogContext(state => state.selectOutlet); const setCartContext = useCartStore(state => state.setContext);
  const [manual, setManual] = useState(false); const [busy, setBusy] = useState(false); const [message, setMessage] = useState<string | null>(null);
  const choose = (outletId: string, channel: 'MOBILE_DELIVERY' | 'MOBILE_PICKUP' = 'MOBILE_DELIVERY') => { selectOutlet(outletId); setCartContext(outletId, channel); router.replace('/home'); };
  const chooseLater = () => {
    const outlet = defaultOutlet(outlets.data ?? []);
    if (!outlet) { setMessage(rtl ? 'تعذر تحميل الفرع الافتراضي. حاول مرة أخرى.' : 'The default outlet could not be loaded. Try again.'); return; }
    choose(outlet.id, 'MOBILE_PICKUP');
  };
  const automatic = async () => {
    setBusy(true); setMessage(null);
    try {
      const permission = await Location.requestForegroundPermissionsAsync();
      if (permission.status !== 'granted') { setMessage(rtl ? 'لم يتم السماح بالموقع. اختر الفرع المتاح يدوياً.' : 'Location permission was denied. Choose an available outlet manually.'); setManual(true); return; }
      const position = await Location.getCurrentPositionAsync({ accuracy: Location.Accuracy.Balanced });
      const outlet = nearestOutlet(outlets.data ?? [], position.coords.latitude, position.coords.longitude);
      if (!outlet) { setMessage(rtl ? 'لم ينشر الخادم فروعاً قابلة للخدمة بعد.' : 'The server has not published serviceable outlets yet.'); return; }
      choose(outlet.id);
    } catch { setMessage(rtl ? 'تعذر تحديد الموقع. اختر الفرع يدوياً.' : 'Could not determine your location. Choose an outlet manually.'); setManual(true); }
    finally { setBusy(false); }
  };
  return <ScreenBackground source={catalogAssets.locationBackground} mirror>
    <ScrollView bounces={false} contentContainerStyle={styles.page}>
      <Image source={rtl ? require('../../../Assests/LogoArabic-01.webp') : require('../../../Assests/LogoEnglish-01.webp')} resizeMode="contain" style={styles.logo} />
      <Image testID="location-hero" source={catalogAssets.locationHero} resizeMode="contain" style={styles.hero} />
      <Text style={styles.title}>{rtl ? 'فعل الموقع' : 'Enable location'}</Text>
      <Text testID="location-subtitle" style={styles.subtitle}>{rtl ? 'تحديد الموقع يخلينا:' : 'Location helps us:'}</Text>
      <View style={styles.info}>
        <Image source={catalogAssets.locationTarget} style={styles.infoIcon} />
        <View style={styles.infoCopy}>
          <View style={styles.infoLine}><Image source={catalogAssets.locationStore} style={styles.lineIcon} /><Text style={styles.infoText}>{rtl ? 'نحدد أقرب فرع لك.' : 'Find an available outlet.'}</Text></View>
          <View style={styles.infoLine}><Image source={catalogAssets.locationDelivery} style={styles.lineIcon} /><Text style={styles.infoText}>{rtl ? 'نوصل طلبك بسهولة.' : 'Check delivery serviceability.'}</Text></View>
        </View>
      </View>
      <Pressable accessibilityRole="button" disabled={busy || outlets.isLoading} onPress={() => void automatic()} testID="location-automatic" style={styles.primary}><Image source={catalogAssets.locationAutomatic} style={styles.buttonIcon} /><Text style={styles.primaryText}>{busy ? (rtl ? 'جارٍ التحديد…' : 'Locating…') : (rtl ? 'حدد موقعك تلقائياً' : 'Use my current location')}</Text></Pressable>
      <Pressable accessibilityRole="button" onPress={() => setManual(value => !value)} testID="location-manual" style={styles.secondary}><Image source={catalogAssets.locationMap} style={styles.buttonIcon} /><Text style={styles.secondaryText}>{rtl ? 'اختر الفرع الأقرب لك.' : 'Choose the nearest branch.'}</Text></Pressable>
      {manual && <View testID="manual-outlets" style={styles.outlets}>{outlets.data?.length ? outlets.data.map(outlet => <Pressable key={outlet.id} accessibilityRole="button" onPress={() => choose(outlet.id)} style={styles.outlet}><Text style={styles.outletText}>{rtl ? outlet.nameAr : outlet.nameEn}{outlet.city ? ` · ${outlet.city}` : ''}</Text></Pressable>) : <Text style={styles.message}>{rtl ? 'لا توجد فروع منشورة من الخادم.' : 'No outlets are published by the server.'}</Text>}</View>}
      {message && <Text accessibilityRole="alert" style={styles.message}>{message}</Text>}
      {outlets.isError && <Pressable accessibilityRole="button" onPress={() => void outlets.refetch()} style={styles.retry}><Text style={styles.retryText}>{rtl ? 'إعادة تحميل الفروع' : 'Reload outlets'}</Text></Pressable>}
      <Pressable accessibilityRole="button" disabled={outlets.isLoading || outlets.isError} onPress={chooseLater} testID="location-later" style={({ pressed }) => [styles.later, pressed && styles.pressed]}><Image source={catalogAssets.locationGuest} style={styles.laterIcon} /><Text style={styles.laterText}>{rtl ? 'تصفح كضيف' : 'Explore as guest'}</Text></Pressable>
    </ScrollView>
  </ScreenBackground>;
}

const shadow = { shadowColor: '#18251E', shadowOffset: { width: 0, height: 5 }, shadowOpacity: 0.27, shadowRadius: 7, elevation: 7 } as const;
const styles = StyleSheet.create({
  page: { flexGrow: 1, width: '100%', alignItems: 'center', paddingHorizontal: 12, paddingTop: 6, paddingBottom: 30 }, logo: { width: '56%', height: 154, marginBottom: -8 }, hero: { width: '94%', aspectRatio: 2048 / 1240, marginTop: -10 }, title: { marginTop: -4, color: '#FF4D42', fontSize: 48, lineHeight: 60, textShadowColor: '#AAA', textShadowOffset: { width: 1, height: 3 }, textShadowRadius: 4 }, subtitle: { width: '80%', alignSelf: 'center', color: '#08764F', fontSize: 23, lineHeight: 31, textAlign: 'right', marginTop: -2, marginBottom: 8 },
  info: { width: '78%', minHeight: 110, paddingHorizontal: 14, borderRadius: 25, backgroundColor: '#FFFCF8', direction: 'ltr', flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'center', gap: 17, ...shadow }, infoIcon: { width: 75, height: 75 }, infoCopy: { flex: 1, gap: 10 }, infoLine: { direction: 'ltr', flexDirection: 'row-reverse', alignItems: 'center', gap: 9 }, lineIcon: { width: 28, height: 28 }, infoText: { flex: 1, color: '#08764F', fontSize: 18, lineHeight: 24, textAlign: 'right' },
  primary: { width: '80%', minHeight: 68, marginTop: 16, borderRadius: 32, backgroundColor: '#08764F', direction: 'ltr', flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 22, ...shadow }, primaryText: { color: 'white', fontSize: 25, textAlign: 'center' }, secondary: { width: '80%', minHeight: 65, marginTop: 13, borderRadius: 31, backgroundColor: '#E7F0EA', direction: 'ltr', flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 18, ...shadow }, secondaryText: { color: '#08764F', fontSize: 22, textAlign: 'center' }, buttonIcon: { width: 47, height: 47 },
  outlets: { width: '80%', padding: 10, gap: 5, borderRadius: 20, backgroundColor: '#EEF5F1', ...shadow }, outlet: { minHeight: 45, justifyContent: 'center', borderBottomWidth: StyleSheet.hairlineWidth, borderColor: '#8CB4A4' }, outletText: { color: '#08764F', fontSize: 17, textAlign: 'center' }, message: { color: '#A73B34', fontSize: 15, textAlign: 'center', marginTop: 8 }, retry: { padding: 10 }, retryText: { color: '#08764F', textDecorationLine: 'underline' },
  later: { width: '68%', minHeight: 75, marginTop: 17, paddingHorizontal: 20, borderRadius: 28, backgroundColor: '#FFFCF8', direction: 'ltr', flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 16, ...shadow }, pressed: { opacity: 0.82, transform: [{ scale: 0.98 }] }, laterIcon: { width: 57, height: 57 }, laterText: { flex: 1, color: '#08764F', fontSize: 24, lineHeight: 30, textAlign: 'center' },
});
