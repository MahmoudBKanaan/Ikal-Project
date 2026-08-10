import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { router, useLocalSearchParams } from 'expo-router';
import { Image, Pressable, ScrollView, StyleSheet, View } from 'react-native';
import { catalogAssets } from '@/features/catalog/assets';
import type { CatalogItem } from '@/features/catalog/catalog-api';
import { CommerceBottomNav } from '@/features/catalog/CommerceChrome';
import { useCatalog } from '@/features/catalog/use-catalog';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { loadOrder, loadPayment, requestOrderCancellation, type CustomerOrderDetail } from './commerce-api';

const timeline = ['PLACED', 'ACCEPTED', 'PREPARING', 'OUT_FOR_DELIVERY', 'COMPLETED'] as const;
const terminalStatuses = new Set(['COMPLETED', 'CANCELLED', 'REFUNDED']);

export function OrderDetailScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const locale = getLocale();
  const rtl = locale === 'ar';
  const queryClient = useQueryClient();
  const catalog = useCatalog();
  const order = useQuery({ queryKey: ['mobile', 'customer', 'order', id], queryFn: () => loadOrder(id), enabled: Boolean(id), retry: false });
  const payment = useQuery({ queryKey: ['mobile', 'customer', 'payment', id], queryFn: () => loadPayment(id), enabled: Boolean(id), retry: false });
  const cancel = useMutation({
    mutationFn: () => requestOrderCancellation(id),
    onSuccess: async () => queryClient.invalidateQueries({ queryKey: ['mobile', 'customer', 'order', id] }),
  });
  const data = order.data;
  const statusIndex = data ? timelineIndex(data.status) : 0;

  return <ScreenBackground source={catalogAssets.orderBackground}>
    <View style={styles.root}>
      <ScrollView bounces={false} contentContainerStyle={styles.page}>
        <View style={styles.header}><Image source={catalogAssets.cart} style={styles.cart} /><Text style={styles.title}>{rtl ? 'تفاصيل الطلب' : 'Order details'}</Text><Pressable onPress={() => router.back()}><Image source={catalogAssets.back} style={styles.back} /></Pressable></View>
        {order.isLoading ? <StateCard text={rtl ? 'جارٍ تحميل تفاصيل الطلب…' : 'Loading order details…'} /> : null}
        {order.isError ? <StateCard error text={rtl ? 'تعذر تحميل الطلب. سجل الدخول وتحقق من ملكية الطلب.' : 'The order could not be loaded. Sign in and verify order ownership.'} onRetry={() => void order.refetch()} /> : null}
        {data ? <>
          <InfoRow label={rtl ? 'رقم الطلب' : 'Order ID'} value={data.id} />
          <InfoRow label={rtl ? 'حالة الطلب' : 'Order status'} value={statusLabel(data.status, rtl)} />
          <View style={styles.split}>
            <View style={styles.timeline}>{timeline.map((status, index) => <View key={status} style={styles.timelineRow}><View style={[styles.timelineLabel, index <= statusIndex && styles.timelineActive]}><Text style={[styles.timelineText, index > statusIndex && styles.muted]}>{statusLabel(status, rtl)}</Text></View><Image source={catalogAssets.orderStatus[index]} style={[styles.timelineIcon, index > statusIndex && styles.iconMuted]} /></View>)}</View>
            <View style={styles.fulfilment}><InfoPill label={rtl ? 'التاريخ' : 'Placed'} value={formatDate(data.placedAt, locale)} /><InfoPill label={rtl ? 'نوع الطلب' : 'Type'} value={data.orderType === 'DELIVERY' ? (rtl ? 'توصيل' : 'Delivery') : (rtl ? 'إستلام' : 'Pickup')} /><InfoPill label={rtl ? 'العنوان' : 'Address'} value={data.customerNote || (rtl ? 'لم ينشر الخادم عنواناً مستقلاً لهذا الطلب.' : 'No separate order address was published.')} multiline /></View>
          </View>
          <View style={styles.branch}><Text style={styles.sectionTitle}>{rtl ? 'الفرع:' : 'Outlet'}</Text><View style={styles.branchRow}><Image source={catalogAssets.locationTarget} style={styles.location} /><Text style={styles.branchText}>{rtl ? 'معرف الفرع المؤكد من الخادم' : 'Backend-confirmed outlet ID'}{`\n${data.outletId}`}</Text></View></View>
          <View style={styles.payment}><Text style={styles.sectionTitle}>{rtl ? 'الدفع:' : 'Payment'}</Text>{payment.data ? <View style={styles.paymentRow}><Image source={catalogAssets.mada} style={styles.mada} resizeMode="contain" /><Text style={styles.paymentText}>{payment.data.paymentMethod ?? payment.data.status ?? '—'}{payment.data.maskedPan ? `  ${payment.data.maskedPan}` : ''}</Text></View> : <Text accessibilityRole="alert" style={styles.integration}>{rtl ? 'تفاصيل الدفع غير منشورة من الخادم الحالي؛ لم يتم عرض طريقة أو حالة دفع افتراضية.' : 'Payment detail is not published by the current backend; no payment method or status has been assumed.'}</Text>}</View>
          <OrderItems order={data} rtl={rtl} catalog={catalog.data?.items ?? []} />
          <View style={styles.totals}>
            <TotalRow label={rtl ? 'المجموع الفرعي' : 'Subtotal'} value={data.subtotal} currency={data.currency} />
            <TotalRow label={rtl ? 'الخصم' : 'Discount'} value={data.discountTotal} currency={data.currency} />
            <TotalRow label={rtl ? 'التوصيل' : 'Delivery'} value={data.deliveryFee} currency={data.currency} />
            <TotalRow label={rtl ? 'الضريبة' : 'Tax'} value={data.taxTotal} currency={data.currency} />
            <TotalRow label={rtl ? 'الإجمالي' : 'Total'} value={data.grandTotal} currency={data.currency} strong />
          </View>
          <View style={styles.actionsPanel}>
            <View style={styles.actions}>
              <Pressable accessibilityRole="button" onPress={() => router.push('/support')} style={styles.action}><Image source={catalogAssets.orderSupport} style={styles.actionIcon} /><Text style={styles.actionText}>{rtl ? 'التواصل مع الدعم' : 'Contact support'}</Text></Pressable>
              <View accessibilityState={{ disabled: true }} style={[styles.action, styles.actionDisabled]}><Image source={catalogAssets.orderRepeat} style={styles.actionIcon} /><Text style={styles.actionText}>{rtl ? 'إعادة الطلب' : 'Reorder'}</Text></View>
            </View>
            <Text style={styles.integration}>{rtl ? 'إعادة الطلب معطلة حتى ينشر الخادم واجهة عرض سعر جديدة لإعادة الطلب.' : 'Reorder is disabled until the backend publishes its reorder-quote endpoint.'}</Text>
            {!terminalStatuses.has(data.status) ? <Pressable testID="cancel-order" disabled={cancel.isPending} onPress={() => cancel.mutate()} style={styles.cancel}><Text style={styles.cancelText}>{cancel.isPending ? (rtl ? 'جارٍ إرسال الطلب…' : 'Sending request…') : (rtl ? 'إلغاء الطلب' : 'Request cancellation')}</Text></Pressable> : null}
            {cancel.isError ? <Text accessibilityRole="alert" style={styles.error}>{rtl ? 'رفض الخادم طلب الإلغاء في حالة الطلب الحالية.' : 'The backend rejected cancellation in the current order state.'}</Text> : null}
          </View>
        </> : null}
      </ScrollView>
      <CommerceBottomNav active="orders" />
    </View>
  </ScreenBackground>;
}

function OrderItems({ order, rtl, catalog }: { order: CustomerOrderDetail; rtl: boolean; catalog: CatalogItem[] }) {
  return <View style={styles.items}><Text style={styles.sectionTitle}>{rtl ? 'ملخص الطلب:' : 'Order summary'}</Text>{order.items.map((item, index) => {
    const entryIndex = catalog.findIndex(value => value.item.id === item.menuItemId);
    return <View key={item.id} style={styles.itemRow}><View style={styles.itemPrice}><Image source={catalogAssets.currency} style={styles.currency} /><Text style={styles.priceText}>{item.totalPrice}</Text></View><View style={styles.quantity}><Text style={styles.quantityButton}>＋</Text><Text style={styles.quantityValue}>{item.quantity}</Text><Text style={styles.quantityButton}>−</Text></View><Text style={styles.itemName}>{(rtl ? item.nameAr : item.nameEn) || item.menuItemId}</Text><Image source={catalogAssets.items[Math.max(0, entryIndex === -1 ? index : entryIndex) % catalogAssets.items.length]} style={styles.thumb} /></View>;
  })}</View>;
}

function timelineIndex(status: string): number { if (status === 'SENT_TO_KITCHEN' || status === 'READY') return status === 'READY' ? 2 : 1; if (status === 'CANCELLED' || status === 'REFUNDED') return 0; return Math.max(0, timeline.indexOf(status as typeof timeline[number])); }
function statusLabel(status: string, rtl: boolean): string { const ar: Record<string, string> = { PLACED: 'تم إنشاء الطلب', ACCEPTED: 'تم تأكيد الطلب', SENT_TO_KITCHEN: 'أرسل للمطبخ', PREPARING: 'جاري التحضير', READY: 'جاهز', OUT_FOR_DELIVERY: 'خرج للتوصيل', COMPLETED: 'تم التوصيل', CANCELLED: 'ملغي', REFUND_REQUESTED: 'طلب استرداد', REFUNDED: 'تم الاسترداد' }; return rtl ? (ar[status] ?? status) : status.replaceAll('_', ' ').toLowerCase(); }
function formatDate(value: string | undefined, locale: 'ar' | 'en'): string { if (!value) return '—'; const date = new Date(value); return Number.isNaN(date.valueOf()) ? value : new Intl.DateTimeFormat(locale === 'ar' ? 'ar-SA' : 'en-GB', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'Asia/Riyadh' }).format(date); }
function InfoRow({ label, value }: { label: string; value: string }) { return <View style={styles.infoRow}><Text numberOfLines={1} style={styles.infoValue}>{value}</Text><Text style={styles.infoLabel}>{label}</Text></View>; }
function InfoPill({ label, value, multiline }: { label: string; value: string; multiline?: boolean }) { return <View style={[styles.infoPill, multiline && styles.infoPillLarge]}><Text style={styles.pillLabel}>{label}:</Text><Text numberOfLines={multiline ? 4 : 1} style={styles.pillValue}>{value}</Text></View>; }
function TotalRow({ label, value, currency, strong }: { label: string; value: string; currency: string; strong?: boolean }) { return <View style={styles.totalRow}><Text style={[styles.totalValue, strong && styles.strong]}>{value} {currency}</Text><Text style={[styles.totalLabel, strong && styles.strong]}>{label}</Text></View>; }
function StateCard({ text, error, onRetry }: { text: string; error?: boolean; onRetry?: () => void }) { return <View style={styles.state}><Text accessibilityRole={error ? 'alert' : undefined} style={[styles.stateText, error && styles.error]}>{text}</Text>{onRetry ? <Pressable onPress={onRetry} style={styles.retry}><Text style={styles.retryText}>Retry / إعادة المحاولة</Text></Pressable> : null}</View>; }

const shadow = { shadowColor: '#18251E', shadowOffset: { width: 0, height: 5 }, shadowOpacity: 0.27, shadowRadius: 7, elevation: 7 } as const;
const styles = StyleSheet.create({
  root: { flex: 1 }, page: { padding: 16, paddingBottom: 35 }, header: { height: 112, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }, cart: { width: 62, height: 62 }, back: { width: 54, height: 54 }, title: { color: '#08764F', fontSize: 30 },
  infoRow: { minHeight: 66, marginBottom: 12, paddingHorizontal: 18, borderRadius: 27, backgroundColor: '#E4EEE8', flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 15, ...shadow }, infoLabel: { color: '#08764F', fontSize: 22 }, infoValue: { flex: 1, color: '#FF6554', fontSize: 19 }, split: { flexDirection: 'row', gap: 13 }, timeline: { flex: 1, padding: 12, borderRadius: 28, backgroundColor: '#E4EEE8', ...shadow }, timelineRow: { minHeight: 57, flexDirection: 'row', alignItems: 'center', gap: 9 }, timelineLabel: { flex: 1, minHeight: 43, borderRadius: 20, backgroundColor: '#EAF2ED', alignItems: 'center', justifyContent: 'center', ...shadow }, timelineActive: { backgroundColor: '#EAF2ED' }, timelineText: { color: '#FF6554', fontSize: 16, textAlign: 'center' }, timelineIcon: { width: 39, height: 39 }, muted: { color: '#08764F' }, iconMuted: { opacity: 0.48 }, fulfilment: { flex: 1, padding: 12, borderRadius: 28, backgroundColor: '#E4EEE8', ...shadow }, infoPill: { minHeight: 52, marginBottom: 9, padding: 8, borderRadius: 20, backgroundColor: '#EAF2ED', ...shadow }, infoPillLarge: { minHeight: 125 }, pillLabel: { color: '#08764F', fontSize: 16, textAlign: 'right' }, pillValue: { color: '#FF6554', fontSize: 14, textAlign: 'right' },
  branch: { marginTop: 14, padding: 17, borderRadius: 30, backgroundColor: '#E4EEE8', ...shadow }, sectionTitle: { color: '#08764F', fontSize: 26, textAlign: 'right', marginBottom: 10 }, branchRow: { minHeight: 95, flexDirection: 'row', alignItems: 'center', gap: 15 }, location: { width: 67, height: 67 }, branchText: { flex: 1, color: '#FF6554', fontSize: 17, lineHeight: 25, textAlign: 'right' }, payment: { marginTop: 14, padding: 17, borderRadius: 29, backgroundColor: '#E4EEE8', ...shadow }, paymentRow: { minHeight: 62, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }, mada: { width: 125, height: 58 }, paymentText: { flex: 1, color: '#FF6554', fontSize: 18, textAlign: 'right' }, integration: { color: '#8E453D', fontSize: 14, lineHeight: 21, textAlign: 'center' },
  items: { marginTop: 14, padding: 17, borderRadius: 30, backgroundColor: '#E4EEE8', ...shadow }, itemRow: { minHeight: 76, marginBottom: 10, padding: 8, borderRadius: 24, backgroundColor: '#EAF2ED', flexDirection: 'row', alignItems: 'center', gap: 8, ...shadow }, itemPrice: { flexDirection: 'row', alignItems: 'center' }, currency: { width: 28, height: 28 }, priceText: { color: '#FF6554', fontSize: 21 }, quantity: { minWidth: 104, height: 42, borderRadius: 19, backgroundColor: '#DCE9E2', flexDirection: 'row', alignItems: 'center', justifyContent: 'space-around', ...shadow }, quantityButton: { color: '#08764F', fontSize: 22 }, quantityValue: { color: '#08764F', fontSize: 22 }, itemName: { flex: 1, color: '#FF6554', fontSize: 18, textAlign: 'right' }, thumb: { width: 61, height: 58, borderRadius: 14 },
  totals: { marginTop: 14, padding: 18, borderRadius: 29, backgroundColor: '#E4EEE8', ...shadow }, totalRow: { minHeight: 42, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }, totalLabel: { color: '#08764F', fontSize: 19 }, totalValue: { color: '#FF6554', fontSize: 18 }, strong: { fontSize: 23 }, actionsPanel: { marginTop: 14, padding: 17, borderRadius: 30, backgroundColor: '#E4EEE8', ...shadow }, actions: { flexDirection: 'row', gap: 12 }, action: { flex: 1, minHeight: 64, padding: 8, borderRadius: 26, backgroundColor: '#EAF2ED', flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 8, ...shadow }, actionDisabled: { opacity: 0.55 }, actionIcon: { width: 37, height: 37 }, actionText: { color: '#08764F', fontSize: 17, textAlign: 'center' }, cancel: { minHeight: 69, marginTop: 15, borderRadius: 31, backgroundColor: '#FF604F', alignItems: 'center', justifyContent: 'center', ...shadow }, cancelText: { color: 'white', fontSize: 27 }, error: { color: '#B32727', textAlign: 'center', marginTop: 9 }, state: { marginTop: 100, padding: 24, borderRadius: 28, backgroundColor: '#E4EEE8', alignItems: 'center', ...shadow }, stateText: { color: '#08764F', fontSize: 21, textAlign: 'center' }, retry: { minHeight: 48, marginTop: 15, paddingHorizontal: 20, borderRadius: 24, backgroundColor: '#08764F', justifyContent: 'center' }, retryText: { color: 'white', fontSize: 17 },
});
