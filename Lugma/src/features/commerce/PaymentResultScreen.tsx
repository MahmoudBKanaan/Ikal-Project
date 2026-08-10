import { useQuery } from '@tanstack/react-query';
import { router, useLocalSearchParams } from 'expo-router';
import { Image, Pressable, ScrollView, StyleSheet, View } from 'react-native';
import { catalogAssets } from '@/features/catalog/assets';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { loadOrder, loadPayment } from './commerce-api';

const paymentSteps = ['PENDING', 'SUCCEEDED', 'FAILED', 'CANCELLED'] as const;

export function PaymentResultScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const locale = getLocale();
  const rtl = locale === 'ar';
  const order = useQuery({ queryKey: ['mobile', 'customer', 'order', id], queryFn: () => loadOrder(id), enabled: Boolean(id), retry: false });
  const payment = useQuery({ queryKey: ['mobile', 'customer', 'payment', id], queryFn: () => loadPayment(id), enabled: Boolean(id), retry: false });
  const current = String(payment.data?.status ?? 'PENDING').toUpperCase();
  const pending = !payment.data;
  const title = payment.data
    ? (rtl ? 'تم التحقق من حالة الدفع' : 'Payment status verified')
    : (rtl ? 'تعذر التحقق من عملية الدفع' : 'Payment verification unavailable');

  return <ScreenBackground source={catalogAssets.paymentBackground}>
    <ScrollView bounces={false} contentContainerStyle={styles.page}>
      <View style={styles.header}><Image source={catalogAssets.cart} style={styles.cart} /><Text style={styles.headerTitle}>{rtl ? 'إتمام عملية الدفع' : 'Payment result'}</Text><Pressable onPress={() => router.replace('/home')}><Image source={catalogAssets.back} style={styles.back} /></Pressable></View>
      <View style={styles.card}>
        <Text style={styles.title}>{rtl ? 'نتيجة الدفع' : 'Payment result'}</Text>
        <View accessibilityRole="tablist" style={styles.statusTabs}>{paymentSteps.map(step => <View key={step} style={[styles.statusTab, current === step && styles.activeTab]}><Text style={styles.statusText}>{rtl ? ({ PENDING: 'قيد التحقق', SUCCEEDED: 'نجح', FAILED: 'فشل', CANCELLED: 'ملغي' } as const)[step] : step.toLowerCase()}</Text></View>)}</View>
        <Text accessibilityRole="alert" style={[styles.result, pending && styles.pending]}>{title}</Text>
        {payment.isError ? <Text style={styles.integration}>{rtl ? 'الخادم الحالي لا ينشر واجهة حالة الدفع للعميل. لم يفترض التطبيق نجاح أو فشل الدفع.' : 'The current backend does not publish a customer payment-status endpoint. The app has not assumed payment success or failure.'}</Text> : null}
        {order.isLoading ? <Text style={styles.integration}>{rtl ? 'جارٍ تحميل الطلب…' : 'Loading order…'}</Text> : null}
        {order.data ? <>
          <InfoRow label={rtl ? 'رقم الطلب' : 'Order ID'} value={order.data.id} />
          <InfoRow label={rtl ? 'حالة الطلب' : 'Order status'} value={order.data.status} />
          <InfoRow label={rtl ? 'المبلغ المحسوب من الخادم' : 'Backend order total'} value={`${order.data.grandTotal} ${order.data.currency}`} />
        </> : null}
        <View style={styles.actions}>
          <Pressable accessibilityRole="button" onPress={() => router.push('/support')} style={styles.action}><Image source={catalogAssets.support} style={styles.actionIcon} /><Text style={styles.actionText}>{rtl ? 'التواصل مع الدعم' : 'Contact support'}</Text></Pressable>
          <Pressable accessibilityRole="button" onPress={() => router.replace(`/orders/${id}`)} style={styles.action}><Image source={catalogAssets.receipt} style={styles.actionIcon} /><Text style={styles.actionText}>{rtl ? 'عرض الإيصال' : 'View order'}</Text></Pressable>
        </View>
        <Pressable testID="continue-to-order" accessibilityRole="button" onPress={() => router.replace(`/orders/${id}`)} style={styles.continue}><Image source={catalogAssets.paymentResultDelivery} style={styles.delivery} /><Text style={styles.continueText}>{rtl ? 'المواصلة للطلب' : 'Continue to order'}</Text><Image source={catalogAssets.paymentResultDelivery} style={styles.delivery} /></Pressable>
      </View>
    </ScrollView>
  </ScreenBackground>;
}

function InfoRow({ label, value }: { label: string; value: string }) {
  return <View style={styles.infoRow}><Text numberOfLines={1} style={styles.infoValue}>{value}</Text><Text style={styles.infoLabel}>{label}</Text></View>;
}

const shadow = { shadowColor: '#18251E', shadowOffset: { width: 0, height: 5 }, shadowOpacity: 0.27, shadowRadius: 7, elevation: 7 } as const;
const styles = StyleSheet.create({
  page: { flexGrow: 1, padding: 17 }, header: { height: 115, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }, cart: { width: 62, height: 62 }, back: { width: 54, height: 54 }, headerTitle: { color: '#08764F', fontSize: 30 },
  card: { marginTop: 115, padding: 17, borderRadius: 33, backgroundColor: '#E4EEE8', ...shadow }, title: { color: '#08764F', fontSize: 31, textAlign: 'center', marginBottom: 15 }, statusTabs: { minHeight: 60, padding: 5, borderRadius: 28, backgroundColor: '#DCE8E1', flexDirection: 'row', alignItems: 'center', ...shadow }, statusTab: { flex: 1, minHeight: 48, borderRadius: 23, alignItems: 'center', justifyContent: 'center' }, activeTab: { backgroundColor: '#FFF', ...shadow }, statusText: { color: '#08764F', fontSize: 17, textAlign: 'center' }, result: { color: '#08764F', fontSize: 30, textAlign: 'center', marginVertical: 30 }, pending: { color: '#FF6554' }, integration: { color: '#8E453D', fontSize: 15, lineHeight: 22, textAlign: 'center', marginBottom: 13 },
  infoRow: { minHeight: 66, marginBottom: 12, paddingHorizontal: 17, borderRadius: 25, backgroundColor: '#EAF2ED', flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 15, ...shadow }, infoLabel: { color: '#08764F', fontSize: 20 }, infoValue: { flex: 1, color: '#FF6554', fontSize: 18 }, actions: { flexDirection: 'row', gap: 12, marginTop: 4 }, action: { flex: 1, minHeight: 65, padding: 8, borderRadius: 27, backgroundColor: '#EAF2ED', flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 9, ...shadow }, actionIcon: { width: 38, height: 38 }, actionText: { color: '#08764F', fontSize: 17, textAlign: 'center' }, continue: { minHeight: 78, marginTop: 18, borderRadius: 32, backgroundColor: '#EAF2ED', flexDirection: 'row', alignItems: 'center', justifyContent: 'space-around', ...shadow }, continueText: { color: '#08764F', fontSize: 28 }, delivery: { width: 58, height: 58 },
});
