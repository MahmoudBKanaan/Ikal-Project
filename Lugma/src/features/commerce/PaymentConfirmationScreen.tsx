import { useMutation, useQuery } from '@tanstack/react-query';
import { router, useLocalSearchParams } from 'expo-router';
import { useMemo, useState } from 'react';
import { Image, Pressable, ScrollView, StyleSheet, TextInput, View } from 'react-native';
import { useCartStore } from '@/features/cart/store';
import { activePrice, localizedItemName } from '@/features/catalog/catalog-api';
import { catalogAssets } from '@/features/catalog/assets';
import { useCatalogContext } from '@/features/catalog/store';
import { useCatalog } from '@/features/catalog/use-catalog';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { loadSession } from '@/shared/auth/session-store';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { createOrder, loadAddresses } from './commerce-api';

type PaymentMethod = 'cash' | 'mada';

export function PaymentConfirmationScreen() {
  const locale = getLocale();
  const rtl = locale === 'ar';
  const params = useLocalSearchParams<{ fulfilment?: string; addressId?: string }>();
  const fulfilment = params.fulfilment === 'PICKUP' ? 'PICKUP' : 'DELIVERY';
  const catalog = useCatalog();
  const outletId = useCatalogContext(state => state.outletId);
  const lines = useCartStore(state => state.lines);
  const orderNote = useCartStore(state => state.orderNote);
  const clear = useCartStore(state => state.clear);
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('cash');
  const [saveCard, setSaveCard] = useState(false);
  const [notice, setNotice] = useState<string>();

  const addresses = useQuery({
    queryKey: ['mobile', 'customer', 'payment-addresses'],
    queryFn: async () => (await loadSession()) ? loadAddresses() : null,
    retry: false,
  });
  const address = addresses.data?.find(value => value.id === params.addressId)
    ?? addresses.data?.find(value => value.defaultAddress)
    ?? addresses.data?.[0];
  const rows = useMemo(() => lines.map((line, index) => ({
    line,
    index,
    entry: catalog.data?.items.find(value => value.item.id === line.menuItemId),
  })), [catalog.data?.items, lines]);
  const first = rows.find(row => row.entry)?.entry;
  const price = first ? activePrice(first, outletId) : undefined;
  const estimate = rows.reduce((sum, row) => {
    const current = row.entry ? activePrice(row.entry, outletId) : undefined;
    return sum + (current ? Number(current.price) * row.line.quantity : 0);
  }, 0);
  const canSubmit = paymentMethod === 'cash' && Boolean(
    lines.length && first?.item.brandId && price?.outletId && price.salesChannelId
    && (fulfilment === 'PICKUP' || address),
  );
  const order = useMutation({
    mutationFn: () => createOrder({
      brandId: first!.item.brandId!,
      outletId: price!.outletId!,
      salesChannelId: price!.salesChannelId!,
      orderType: fulfilment,
      customerNote: [orderNote, fulfilment === 'DELIVERY' && address
        ? `${address.label}: ${address.city}, ${address.district}, ${address.addressLine}`
        : undefined].filter(Boolean).join(' | ') || undefined,
      lines,
    }),
    onSuccess: value => {
      clear();
      router.replace({ pathname: '/orders/[id]/payment', params: { id: value.id, created: 'true' } } as never);
    },
    onError: () => setNotice(rtl
      ? 'رفض الخادم إنشاء الطلب. تحقق من الجلسة والعنوان وتوفر الأصناف.'
      : 'The backend rejected the order. Check your session, address, and item availability.'),
  });

  return <ScreenBackground source={catalogAssets.paymentBackground}>
    <ScrollView bounces={false} contentContainerStyle={styles.page}>
      <View style={styles.header}>
        <Image source={catalogAssets.cart} style={styles.cart} />
        <Text style={styles.title}>{rtl ? 'الدفع و إتمام الطلب' : 'Payment & order'}</Text>
        <Pressable accessibilityLabel={rtl ? 'رجوع' : 'Back'} onPress={() => router.back()}><Image source={catalogAssets.back} style={styles.back} /></Pressable>
      </View>

      <View style={styles.panel}>
        <Text style={styles.sectionTitle}>{rtl ? 'ملخص الطلب:' : 'Order summary'}</Text>
        {rows.map(({ line, index, entry }) => <View key={line.key} style={styles.line}>
          <View style={styles.linePrice}><Image source={catalogAssets.currency} style={styles.currency} /><Text style={styles.priceText}>{entry ? Number(activePrice(entry, outletId)?.price ?? 0).toFixed(0) : '—'}</Text></View>
          <View style={styles.quantity}><Text style={styles.quantityButton}>＋</Text><Text style={styles.quantityValue}>{line.quantity}</Text><Text style={styles.quantityButton}>−</Text></View>
          <Text style={styles.lineName}>{entry ? localizedItemName(entry.item, locale) : line.menuItemId}</Text>
          <Image source={catalogAssets.items[index % catalogAssets.items.length]} style={styles.thumb} />
        </View>)}
      </View>

      <View style={styles.panel}>
        <Text style={styles.sectionTitle}>{rtl ? 'طريقة الدفع:' : 'Payment method'}</Text>
        <View style={styles.paymentTabs}>
          <Pressable testID="payment-cash" accessibilityRole="radio" accessibilityState={{ checked: paymentMethod === 'cash' }} onPress={() => { setPaymentMethod('cash'); setNotice(undefined); }} style={[styles.paymentTab, paymentMethod === 'cash' && styles.selected]}><Text style={styles.paymentTabText}>{rtl ? 'كاش عند الإستلام' : 'Cash on receipt'}</Text></Pressable>
          <Pressable testID="payment-mada" accessibilityRole="radio" accessibilityState={{ checked: paymentMethod === 'mada' }} onPress={() => { setPaymentMethod('mada'); setNotice(rtl ? 'الدفع بمدى غير متاح حتى ينشر الخادم جلسة دفع مستضافة.' : 'Mada is unavailable until the backend publishes a hosted payment session.'); }} style={[styles.paymentTab, paymentMethod === 'mada' && styles.selected]}><Image source={catalogAssets.mada} resizeMode="contain" style={styles.mada} /></Pressable>
        </View>
        <Pressable accessibilityRole="switch" accessibilityState={{ checked: saveCard, disabled: true }} onPress={() => setSaveCard(false)} style={styles.saveRow}><View style={styles.switch}><View style={styles.switchDot} /></View><Text style={styles.saveText}>{rtl ? 'حفظ بيانات البطاقة' : 'Save card details'}</Text></Pressable>
        {['Card number', 'Expiry date', 'Security code', 'Cardholder name'].map((placeholder, index) => <TextInput key={placeholder} editable={false} value="" placeholder={rtl ? ['رقم البطاقة', 'تاريخ الإنتهاء', 'رمز الخلفي', 'اسم حامل البطاقة'][index] : placeholder} placeholderTextColor="#08764F" style={[styles.cardField, { fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks', textAlign: rtl ? 'right' : 'left' }]} />)}
        <Text accessibilityRole="alert" style={styles.authority}>{rtl ? 'لن يجمع التطبيق أو يحفظ بيانات البطاقة. يجب أن يتم الدفع الإلكتروني داخل جلسة مستضافة من مزود الدفع، وهي غير منشورة حالياً.' : 'The app will not collect or store card data. Online payment must use a provider-hosted session, which is not currently published.'}</Text>
      </View>

      <View style={styles.panel}>
        <View style={styles.totalRow}><Text style={styles.totalValue}>{estimate.toFixed(2)} SAR</Text><Text style={styles.totalLabel}>{rtl ? 'المجموع التقديري' : 'Estimated subtotal'}</Text></View>
        <View style={styles.totalRow}><Text style={styles.unavailableValue}>—</Text><Text style={styles.totalLabel}>{rtl ? 'الخصم / التوصيل / الإجمالي النهائي' : 'Discount / delivery / final total'}</Text></View>
        <Text style={styles.authority}>{rtl ? 'الخادم سيحسب ويحفظ الإجمالي النهائي عند تأكيد الطلب.' : 'The backend calculates and stores the final total when the order is confirmed.'}</Text>
        {notice ? <Text accessibilityRole="alert" style={styles.notice}>{notice}</Text> : null}
        <Pressable testID="confirm-order" disabled={!canSubmit || order.isPending} onPress={() => order.mutate()} style={[styles.confirm, (!canSubmit || order.isPending) && styles.disabled]}><Text style={styles.confirmText}>{order.isPending ? (rtl ? 'جارٍ التأكيد…' : 'Confirming…') : (rtl ? 'تأكيد الطلب' : 'Confirm order')}</Text></Pressable>
      </View>
    </ScrollView>
  </ScreenBackground>;
}

const shadow = { shadowColor: '#18251E', shadowOffset: { width: 0, height: 5 }, shadowOpacity: 0.27, shadowRadius: 7, elevation: 7 } as const;
const styles = StyleSheet.create({
  page: { padding: 17, paddingBottom: 42 }, header: { height: 112, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }, cart: { width: 62, height: 62 }, back: { width: 54, height: 54 }, title: { color: '#08764F', fontSize: 29 },
  panel: { marginBottom: 16, padding: 17, borderRadius: 31, backgroundColor: '#E4EEE8', ...shadow }, sectionTitle: { color: '#08764F', fontSize: 27, textAlign: 'right', marginBottom: 12 },
  line: { minHeight: 76, marginBottom: 10, padding: 8, borderRadius: 25, backgroundColor: '#EAF2ED', flexDirection: 'row', alignItems: 'center', gap: 9, ...shadow }, thumb: { width: 62, height: 58, borderRadius: 14 }, lineName: { flex: 1, color: '#FF6554', fontSize: 19, textAlign: 'right' }, linePrice: { flexDirection: 'row', alignItems: 'center' }, currency: { width: 28, height: 28 }, priceText: { color: '#FF6554', fontSize: 23 }, quantity: { minWidth: 105, height: 42, borderRadius: 19, backgroundColor: '#DCE9E2', flexDirection: 'row', alignItems: 'center', justifyContent: 'space-around', ...shadow }, quantityButton: { color: '#08764F', fontSize: 23 }, quantityValue: { color: '#08764F', fontSize: 23 },
  paymentTabs: { flexDirection: 'row', gap: 12 }, paymentTab: { flex: 1, minHeight: 58, borderRadius: 25, backgroundColor: '#EAF2ED', alignItems: 'center', justifyContent: 'center', ...shadow }, selected: { borderWidth: 2, borderColor: '#08764F' }, paymentTabText: { color: '#08764F', fontSize: 21 }, mada: { width: '78%', height: 50 }, saveRow: { minHeight: 50, flexDirection: 'row', alignItems: 'center', gap: 11 }, switch: { width: 55, height: 29, borderRadius: 15, padding: 3, backgroundColor: '#D2DED7' }, switchDot: { width: 23, height: 23, borderRadius: 12, backgroundColor: '#08764F' }, saveText: { color: '#08764F', fontSize: 16 }, cardField: { minHeight: 58, marginBottom: 11, paddingHorizontal: 18, borderRadius: 24, backgroundColor: '#EAF2ED', color: '#08764F', fontSize: 18, ...shadow }, authority: { color: '#8E453D', fontSize: 14, lineHeight: 21, textAlign: 'center', marginTop: 8 },
  totalRow: { minHeight: 55, flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' }, totalLabel: { flex: 1, color: '#08764F', fontSize: 19, textAlign: 'right' }, totalValue: { color: '#FF6554', fontSize: 22 }, unavailableValue: { color: '#9D443D', fontSize: 24 }, notice: { color: '#B32727', fontSize: 15, textAlign: 'center', marginTop: 9 }, confirm: { minHeight: 70, marginTop: 15, borderRadius: 32, backgroundColor: '#FF604F', alignItems: 'center', justifyContent: 'center', ...shadow }, confirmText: { color: 'white', fontSize: 28 }, disabled: { opacity: 0.45 },
});
