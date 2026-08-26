import { useQuery } from '@tanstack/react-query';
import { router, useLocalSearchParams } from 'expo-router';
import {
  Image,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  View,
} from 'react-native';
import { catalogAssets } from '@/features/catalog/assets';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { loadOrder, loadPayment } from './commerce-api';
import { customerOrderNumber } from './order-number';
import { useOrderReceipt } from './use-order-receipt';
import { useSupportComplaint } from './use-support-complaint';
import { vatLabel } from './vat-label';

const visualSteps = ['CANCELLED', 'FAILED', 'SUCCEEDED', 'PENDING'] as const;
type VisualPaymentState = (typeof visualSteps)[number];

export function paymentState(status?: string): VisualPaymentState {
  switch (status?.toUpperCase()) {
    case 'CAPTURED':
    case 'SUCCEEDED':
    case 'PARTIALLY_REFUNDED':
    case 'REFUNDED':
      return 'SUCCEEDED';
    case 'FAILED':
      return 'FAILED';
    case 'CANCELLED':
      return 'CANCELLED';
    default:
      return 'PENDING';
  }
}

export function PaymentResultScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const locale = getLocale();
  const rtl = locale === 'ar';
  const { openSupport, supportHost } = useSupportComplaint();
  const order = useQuery({
    queryKey: ['mobile', 'customer', 'order', id],
    queryFn: () => loadOrder(id),
    enabled: Boolean(id),
    retry: false,
  });
  const receipt = useOrderReceipt(id, order.data?.status);
  const payment = useQuery({
    queryKey: ['mobile', 'customer', 'payment', id],
    queryFn: () => loadPayment(id),
    enabled: Boolean(id),
    retry: false,
    refetchInterval: (query) =>
      paymentState(query.state.data?.status) === 'PENDING' ? 3000 : false,
  });
  const current = paymentState(payment.data?.status);
  const resultTitle = resultCopy(current, rtl, payment.data?.status);
  const paymentReference =
    payment.data?.providerReference ?? payment.data?.id ?? '—';
  const amount = payment.data?.amount ?? order.data?.grandTotal;
  const currency = payment.data?.currency ?? order.data?.currency;

  return (
    <ScreenBackground source={catalogAssets.paymentBackground}>
      <ScrollView bounces={false} contentContainerStyle={styles.page}>
        <View testID="payment-result-header" style={styles.header}>
          <Image
            source={catalogAssets.cart}
            resizeMode="contain"
            style={styles.cart}
          />
          <Text
            adjustsFontSizeToFit
            minimumFontScale={0.8}
            numberOfLines={1}
            style={styles.headerTitle}
          >
            {rtl ? 'إتمام عملية الدفع' : 'Complete payment'}
          </Text>
          <Pressable
            accessibilityLabel={rtl ? 'العودة للرئيسية' : 'Back to home'}
            accessibilityRole="button"
            onPress={() => router.replace('/home')}
            style={styles.backButton}
            testID="payment-result-return"
          >
            <Image
              source={catalogAssets.back}
              resizeMode="contain"
              style={styles.back}
            />
          </Pressable>
        </View>

        <View style={styles.card} testID="payment-result-card">
          <Text style={styles.title}>
            {rtl ? 'نتيجة الدفع' : 'Payment result'}
          </Text>
          <View
            accessibilityRole="tablist"
            style={styles.statusTabs}
            testID="payment-status-tabs"
          >
            {visualSteps.map((step) => (
              <View
                accessibilityRole="tab"
                accessibilityState={{ selected: current === step }}
                key={step}
                style={[styles.statusTab, current === step && styles.activeTab]}
                testID={`payment-status-${step.toLowerCase()}`}
              >
                <Text style={styles.statusText}>{stepLabel(step, rtl)}</Text>
              </View>
            ))}
          </View>

          <Text
            accessibilityRole="alert"
            style={[styles.result, current !== 'SUCCEEDED' && styles.pending]}
          >
            {resultTitle}
          </Text>

          {payment.isError ? (
            <View style={styles.errorPanel}>
              <Text style={styles.integration}>
                {rtl
                  ? 'تعذر تحميل حالة الدفع من الخادم. لم يفترض التطبيق نجاح العملية.'
                  : 'Payment status could not be loaded from the backend. The app has not assumed success.'}
              </Text>
              <Pressable
                accessibilityRole="button"
                onPress={() => payment.refetch()}
                style={styles.retry}
              >
                <Text style={styles.retryText}>
                  {rtl ? 'إعادة المحاولة' : 'Try again'}
                </Text>
              </Pressable>
            </View>
          ) : null}

          <InfoRow
            label={rtl ? 'رقم الطلب' : 'Order number'}
            value={order.data ? customerOrderNumber(order.data) : '—'}
          />
          <InfoRow
            label={rtl ? 'مرجع الدفع' : 'Payment reference'}
            value={paymentReference}
          />
          <InfoRow
            label={rtl ? 'المبلغ' : 'Amount'}
            value={amount && currency ? `${amount} ${currency}` : '—'}
          />
          {order.data?.taxTotal ? (
            <InfoRow
              label={vatLabel(rtl, order.data.taxRate)}
              value={`${order.data.taxTotal} ${order.data.currency}`}
            />
          ) : null}
          {order.data?.appliedOffers?.map((offer) => (
            <View key={offer.id} style={styles.offer} testID={`payment-result-offer-${offer.id}`}>
              <Text style={styles.offerTitle}>{rtl ? offer.titleAr : offer.titleEn}</Text>
              <Text style={styles.offerText}>{rtl ? offer.explanationAr : offer.explanationEn}</Text>
            </View>
          ))}

          {order.isError ? (
            <Text style={styles.integration}>
              {rtl
                ? 'تعذر تحميل تفاصيل الطلب من الخادم.'
                : 'Order details could not be loaded from the backend.'}
            </Text>
          ) : null}

          <View style={styles.actions}>
            <Pressable
              accessibilityRole="button"
              accessibilityLabel={
                rtl ? 'فاتورة ضريبية مبسطة' : 'Receipt / Tax Invoice'
              }
              disabled={receipt.pending || !receipt.eligible}
              onPress={receipt.open}
              style={[
                styles.action,
                (receipt.pending || !receipt.eligible) && { opacity: 0.5 },
              ]}
              testID="view-payment-receipt"
            >
              <Image source={catalogAssets.receipt} style={styles.actionIcon} />
              <Text style={styles.actionText}>
                {receipt.pending
                  ? rtl
                    ? 'جارٍ تجهيز الفاتورة…'
                    : 'Preparing invoice…'
                  : rtl
                    ? 'الإيصال / الفاتورة الضريبية'
                    : 'Receipt / Tax Invoice'}
              </Text>
            </Pressable>
            <Pressable
              accessibilityRole="button"
              onPress={() => openSupport({ orderId: id })}
              style={styles.action}
              testID="contact-payment-support"
            >
              <Image source={catalogAssets.support} style={styles.actionIcon} />
              <Text style={styles.actionText}>
                {rtl ? 'التواصل مع الدعم' : 'Contact support'}
              </Text>
            </Pressable>
          </View>
          <Pressable
            accessibilityRole="button"
            onPress={() => router.replace(`/orders/${id}/track`)}
            style={styles.continue}
            testID="continue-to-order"
          >
            <Image
              source={catalogAssets.paymentResultDelivery}
              style={styles.delivery}
            />
            <Text style={styles.continueText}>
              {rtl ? 'المواصلة للطلب' : 'Continue to order'}
            </Text>
            <Image
              source={catalogAssets.paymentResultDelivery}
              style={styles.delivery}
            />
          </Pressable>
        </View>
      </ScrollView>
      {supportHost}
    </ScreenBackground>
  );
}

function resultCopy(
  state: VisualPaymentState,
  rtl: boolean,
  backendStatus?: string,
) {
  if (backendStatus?.toUpperCase() === 'REFUNDED')
    return rtl ? 'تم رد مبلغ عملية الدفع' : 'The payment was refunded';
  if (backendStatus?.toUpperCase() === 'PARTIALLY_REFUNDED')
    return rtl ? 'تم رد جزء من مبلغ عملية الدفع' : 'The payment was partially refunded';
  const copy = {
    PENDING: rtl ? 'جاري التحقق من عملية الدفع' : 'Verifying the payment',
    SUCCEEDED: rtl ? 'تمت عملية الدفع بنجاح' : 'Payment completed successfully',
    FAILED: rtl ? 'فشلت عملية الدفع' : 'Payment failed',
    CANCELLED: rtl ? 'تم إلغاء عملية الدفع' : 'Payment was cancelled',
  } as const;
  return copy[state];
}

function stepLabel(state: VisualPaymentState, rtl: boolean) {
  const labels = {
    PENDING: rtl ? 'قيد التحقق' : 'Pending',
    SUCCEEDED: rtl ? 'نجح' : 'Success',
    FAILED: rtl ? 'فشل' : 'Failed',
    CANCELLED: rtl ? 'ملغي' : 'Cancelled',
  } as const;
  return labels[state];
}

function InfoRow({ label, value }: { label: string; value: string }) {
  return (
    <View style={styles.infoRow}>
      <Text numberOfLines={1} style={styles.infoValue}>{value}</Text>
      <Text style={styles.infoLabel}>{label}</Text>
    </View>
  );
}

const shadow = {
  shadowColor: '#18251E',
  shadowOffset: { width: 0, height: 5 },
  shadowOpacity: 0.27,
  shadowRadius: 7,
  elevation: 7,
} as const;
const fixedRow = Platform.select({
  web: { flexDirection: 'row' as const },
  default: { direction: 'ltr' as const, flexDirection: 'row' as const },
});

const styles = StyleSheet.create({
  page: { flexGrow: 1, padding: 17, paddingBottom: 42 },
  header: { height: 115, ...fixedRow, alignItems: 'center', gap: 12 },
  cart: { width: 62, height: 62 },
  headerTitle: { flex: 1, color: '#08764F', fontSize: 30, textAlign: 'center' },
  backButton: { width: 58, height: 58, borderRadius: 29, backgroundColor: '#E7F0EB', alignItems: 'center', justifyContent: 'center', ...shadow },
  back: { width: 42, height: 42 },
  card: { marginTop: 115, padding: 17, borderRadius: 33, backgroundColor: '#E4EEE8', ...shadow },
  title: { color: '#08764F', fontSize: 31, textAlign: 'center', marginBottom: 15 },
  statusTabs: { minHeight: 60, padding: 5, borderRadius: 28, backgroundColor: '#DCE8E1', ...fixedRow, alignItems: 'center', ...shadow },
  statusTab: { flex: 1, minHeight: 48, borderRadius: 23, alignItems: 'center', justifyContent: 'center' },
  activeTab: { backgroundColor: '#FFF', ...shadow },
  statusText: { color: '#08764F', fontSize: 17, textAlign: 'center' },
  result: { color: '#08764F', fontSize: 30, textAlign: 'center', marginVertical: 30 },
  pending: { color: '#FF6554' },
  errorPanel: { alignItems: 'center', marginBottom: 12 },
  integration: { color: '#8E453D', fontSize: 15, lineHeight: 22, textAlign: 'center', marginBottom: 13 },
  retry: { minHeight: 42, paddingHorizontal: 20, borderRadius: 21, backgroundColor: '#08764F', alignItems: 'center', justifyContent: 'center' },
  retryText: { color: '#FFF', fontSize: 16 },
  infoRow: { minHeight: 66, marginBottom: 12, paddingHorizontal: 17, borderRadius: 25, backgroundColor: '#EAF2ED', ...fixedRow, alignItems: 'center', justifyContent: 'space-between', gap: 15, ...shadow },
  infoLabel: { color: '#08764F', fontSize: 20, textAlign: 'right' },
  infoValue: { flex: 1, color: '#FF6554', fontSize: 18, textAlign: 'left' },
  offer: { marginBottom: 12, padding: 13, borderRadius: 22, backgroundColor: '#D8EADF' },
  offerTitle: { color: '#08764F', fontSize: 18, textAlign: 'right' },
  offerText: { color: '#667D72', fontSize: 14, textAlign: 'right' },
  actions: { ...fixedRow, gap: 12, marginTop: 4 },
  action: { flex: 1, minHeight: 65, padding: 8, borderRadius: 27, backgroundColor: '#EAF2ED', ...fixedRow, alignItems: 'center', justifyContent: 'center', gap: 9, ...shadow },
  actionIcon: { width: 38, height: 38 },
  actionText: { color: '#08764F', fontSize: 17, textAlign: 'center' },
  continue: { minHeight: 78, marginTop: 18, borderRadius: 32, backgroundColor: '#EAF2ED', ...fixedRow, alignItems: 'center', justifyContent: 'space-around', ...shadow },
  continueText: { color: '#08764F', fontSize: 28 },
  delivery: { width: 58, height: 58 },
});
