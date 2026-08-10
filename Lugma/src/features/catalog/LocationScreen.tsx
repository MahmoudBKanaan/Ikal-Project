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
import { useCatalog } from './use-catalog';

export function LocationScreen() {
  const locale = getLocale(); const rtl = locale === 'ar'; const catalog = useCatalog();
  const selectOutlet = useCatalogContext(state => state.selectOutlet); const setCartContext = useCartStore(state => state.setContext);
  const [manual, setManual] = useState(false); const [busy, setBusy] = useState(false); const [message, setMessage] = useState<string | null>(null);
  const choose = (outletId: string) => { selectOutlet(outletId); setCartContext(outletId, 'MOBILE_DELIVERY'); router.replace('/home'); };
  const automatic = async () => {
    setBusy(true); setMessage(null);
    try {
      const permission = await Location.requestForegroundPermissionsAsync();
      if (permission.status !== 'granted') { setMessage(rtl ? 'لم يتم السماح بالموقع. اختر الفرع المتاح يدوياً.' : 'Location permission was denied. Choose an available outlet manually.'); setManual(true); return; }
      await Location.getCurrentPositionAsync({ accuracy: Location.Accuracy.Balanced });
      const outletId = catalog.data?.outletIds[0];
      if (!outletId) { setMessage(rtl ? 'لم ينشر الخادم فروعاً قابلة للخدمة بعد.' : 'The server has not published serviceable outlets yet.'); return; }
      setMessage(rtl ? 'استلمنا موقعك. لا يدعم الخادم حساب الفرع الأقرب بعد؛ تم اختيار الفرع المتاح.' : 'Location received. Nearest-outlet calculation is not published yet; the available outlet was selected.');
      choose(outletId);
    } catch { setMessage(rtl ? 'تعذر تحديد الموقع. اختر الفرع يدوياً.' : 'Could not determine your location. Choose an outlet manually.'); setManual(true); }
    finally { setBusy(false); }
  };
  return <ScreenBackground source={catalogAssets.locationBackground} mirror>
    <ScrollView bounces={false} contentContainerStyle={styles.page}>
      <Image source={rtl ? require('../../../Assests/LogoArabic-01.webp') : require('../../../Assests/LogoEnglish-01.webp')} resizeMode="contain" style={styles.logo} />
      <Image source={catalogAssets.locationHero} resizeMode="contain" style={styles.hero} />
      <Text style={styles.title}>{rtl ? 'فعل الموقع' : 'Enable location'}</Text>
      <Text style={styles.subtitle}>{rtl ? 'تحديد الموقع يخلينا:' : 'Location helps us:'}</Text>
      <View style={styles.info}>
        <Image source={catalogAssets.locationTarget} style={styles.infoIcon} />
        <View style={styles.infoCopy}>
          <View style={styles.infoLine}><Image source={catalogAssets.locationStore} style={styles.lineIcon} /><Text style={styles.infoText}>{rtl ? 'نحدد أقرب فرع لك.' : 'Find an available outlet.'}</Text></View>
          <View style={styles.infoLine}><Image source={catalogAssets.locationDelivery} style={styles.lineIcon} /><Text style={styles.infoText}>{rtl ? 'نوصل طلبك بسهولة.' : 'Check delivery serviceability.'}</Text></View>
        </View>
      </View>
      <Pressable accessibilityRole="button" disabled={busy || catalog.isLoading} onPress={() => void automatic()} testID="location-automatic" style={styles.primary}><Image source={catalogAssets.locationAutomatic} style={styles.buttonIcon} /><Text style={styles.primaryText}>{busy ? (rtl ? 'جارٍ التحديد…' : 'Locating…') : (rtl ? 'حدد موقعك تلقائياً' : 'Use my current location')}</Text></Pressable>
      <Pressable accessibilityRole="button" onPress={() => setManual(value => !value)} testID="location-manual" style={styles.secondary}><Image source={catalogAssets.locationMap} style={styles.buttonIcon} /><Text style={styles.secondaryText}>{rtl ? 'حدد موقعك على الخريطة' : 'Choose an available outlet'}</Text></Pressable>
      {manual && <View testID="manual-outlets" style={styles.outlets}>{catalog.data?.outletIds.length ? catalog.data.outletIds.map(id => <Pressable key={id} accessibilityRole="button" onPress={() => choose(id)} style={styles.outlet}><Text style={styles.outletText}>{rtl ? 'الفرع المتاح' : 'Available outlet'} · {id.slice(0, 8)}</Text></Pressable>) : <Text style={styles.message}>{rtl ? 'لا توجد فروع منشورة من الخادم.' : 'No outlets are published by the server.'}</Text>}</View>}
      {message && <Text accessibilityRole="alert" style={styles.message}>{message}</Text>}
      {catalog.isError && <Pressable accessibilityRole="button" onPress={() => void catalog.refetch()} style={styles.retry}><Text style={styles.retryText}>{rtl ? 'إعادة تحميل الفروع' : 'Reload outlets'}</Text></Pressable>}
      <View style={styles.later}><Image source={catalogAssets.locationGuest} style={styles.laterIcon} /><Text style={styles.laterText}>{rtl ? 'تختار الموقع بعدين؟' : 'Choose location later?'}</Text></View>
    </ScrollView>
  </ScreenBackground>;
}

const shadow = { shadowColor: '#18251E', shadowOffset: { width: 0, height: 5 }, shadowOpacity: 0.27, shadowRadius: 7, elevation: 7 } as const;
const styles = StyleSheet.create({
  page: { flexGrow: 1, alignItems: 'center', padding: 17, paddingBottom: 30 }, logo: { width: '55%', height: 160 }, hero: { width: '96%', height: 260, marginTop: -8 }, title: { color: '#FF4D42', fontSize: 48, textShadowColor: '#AAA', textShadowOffset: { width: 1, height: 3 }, textShadowRadius: 4 }, subtitle: { alignSelf: 'flex-end', color: '#08764F', fontSize: 23, marginVertical: 4 },
  info: { width: '82%', minHeight: 110, borderRadius: 25, backgroundColor: '#FFFCF8', flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'center', gap: 17, ...shadow }, infoIcon: { width: 75, height: 75 }, infoCopy: { gap: 10 }, infoLine: { flexDirection: 'row-reverse', alignItems: 'center', gap: 9 }, lineIcon: { width: 28, height: 28 }, infoText: { color: '#08764F', fontSize: 18, textAlign: 'center' },
  primary: { width: '84%', minHeight: 68, marginTop: 16, borderRadius: 32, backgroundColor: '#08764F', flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 22, ...shadow }, primaryText: { color: 'white', fontSize: 25, textAlign: 'center' }, secondary: { width: '84%', minHeight: 65, marginTop: 13, borderRadius: 31, backgroundColor: '#E7F0EA', flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 18, ...shadow }, secondaryText: { color: '#08764F', fontSize: 23, textAlign: 'center' }, buttonIcon: { width: 47, height: 47 },
  outlets: { width: '80%', padding: 10, gap: 5, borderRadius: 20, backgroundColor: '#EEF5F1', ...shadow }, outlet: { minHeight: 45, justifyContent: 'center', borderBottomWidth: StyleSheet.hairlineWidth, borderColor: '#8CB4A4' }, outletText: { color: '#08764F', fontSize: 17, textAlign: 'center' }, message: { color: '#A73B34', fontSize: 15, textAlign: 'center', marginTop: 8 }, retry: { padding: 10 }, retryText: { color: '#08764F', textDecorationLine: 'underline' },
  later: { minHeight: 75, marginTop: 17, paddingHorizontal: 20, borderRadius: 28, backgroundColor: '#FFFCF8', flexDirection: 'row', alignItems: 'center', gap: 16, ...shadow }, laterIcon: { width: 57, height: 57 }, laterText: { color: '#08764F', fontSize: 24 },
});
