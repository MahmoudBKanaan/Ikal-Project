import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { router, useLocalSearchParams } from 'expo-router';
import { useEffect, useState } from 'react';
import {
  Animated,
  Easing,
  Image,
  Linking,
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  View,
} from 'react-native';
import { catalogAssets, catalogFallbackImage } from '@/features/catalog/assets';
import { CatalogImage } from '@/features/catalog/CatalogImage';
import type { CatalogItem } from '@/features/catalog/catalog-api';
import { CommerceBottomNav } from '@/features/catalog/CommerceChrome';
import { useCatalogContext } from '@/features/catalog/store';
import { useCatalog } from '@/features/catalog/use-catalog';
import { useOutlets } from '@/features/catalog/use-outlets';
import { useCartStore } from '@/features/cart/store';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { AuthNoticeModal } from '@/features/auth/AuthScaffold';
import { ApiError } from '@/shared/api/errors';
import { useConnectivity } from '@/shared/connectivity/ConnectivityProvider';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import {
  loadOrder,
  loadPayment,
  loadReorderQuote,
  requestOrderCancellation,
  type CustomerOrderDetail,
} from './commerce-api';
import { customerOrderNumber } from './order-number';
import { useOrderReceipt } from './use-order-receipt';
import { useSupportComplaint } from './use-support-complaint';
import { vatLabel } from './vat-label';

const timeline = [
  'PLACED',
  'ACCEPTED',
  'PREPARING',
  'OUT_FOR_DELIVERY',
  'COMPLETED',
] as const;
const terminalStatuses = new Set(['COMPLETED', 'CANCELLED', 'REFUNDED']);

export function branchGoogleMapsUrl(
  latitude: string | number | null | undefined,
  longitude: string | number | null | undefined,
): string | null {
  const lat = Number(latitude);
  const lng = Number(longitude);
  if (
    latitude == null ||
    longitude == null ||
    !Number.isFinite(lat) ||
    !Number.isFinite(lng) ||
    lat < -90 ||
    lat > 90 ||
    lng < -180 ||
    lng > 180
  ) {
    return null;
  }
  return `https://www.google.com/maps/search/?api=1&query=${lat},${lng}`;
}

export function orderPollingInterval(status?: string): number | false {
  return status && terminalStatuses.has(status) ? false : 5_000;
}

export function localizedOrderOutletName(
  order: Pick<
    CustomerOrderDetail,
    'outletId' | 'outletNameAr' | 'outletNameEn'
  >,
  outlets:
    | { id: string; nameAr: string; nameEn: string; displayName: string }[]
    | undefined,
  rtl: boolean,
) {
  const published =
    (rtl ? order.outletNameAr : order.outletNameEn)?.trim() ||
    (rtl ? order.outletNameEn : order.outletNameAr)?.trim();
  if (published && !looksLikeOutletCode(published)) return published;
  const outlet = outlets?.find(
    (candidate) => String(candidate.id) === String(order.outletId),
  );
  const listed = outlet
    ? (rtl ? outlet.nameAr : outlet.nameEn)?.trim() ||
      (rtl ? outlet.nameEn : outlet.nameAr)?.trim() ||
      outlet.displayName?.trim()
    : '';
  if (listed && !looksLikeOutletCode(listed)) return listed;
  return rtl
    ? 'لم ينشر الخادم اسم هذا الفرع.'
    : 'The backend did not publish this outlet name.';
}

function looksLikeOutletCode(value: string) {
  return /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
    value.trim(),
  );
}

function formatDeliveryAddress(order: CustomerOrderDetail, rtl: boolean) {
  const parts = [
    order.deliveryAddressLabel,
    order.deliveryAddressLine,
    order.deliveryDistrict,
    order.deliveryCity,
  ].filter(Boolean);
  return parts.length
    ? parts.join(', ')
    : rtl
      ? 'لم ينشر الخادم عنواناً لهذا الطلب.'
      : 'No delivery address was published for this order.';
}

function leaveOrder(justCreated: boolean) {
  if (justCreated) {
    router.replace('/home');
    return;
  }
  if (router.canGoBack()) {
    router.back();
    return;
  }
  router.replace('/orders');
}

export function localizedPaymentMethod(method: string, rtl: boolean): string {
  switch (method.toUpperCase()) {
    case 'CASH':
      return rtl ? 'نقداً' : 'Cash';
    case 'MADA':
      return rtl ? 'مدى' : 'Mada';
    case 'APPLE_PAY':
      return rtl ? 'Apple Pay' : 'Apple Pay';
    case 'CARD':
      return rtl ? 'بطاقة' : 'Card';
    default:
      return method;
  }
}

export function OrderDetailScreen() {
  const { isOnline } = useConnectivity();
  const { id, created } = useLocalSearchParams<{
    id: string;
    created?: string;
  }>();
  const locale = getLocale();
  const rtl = locale === 'ar';
  const { openSupport, supportHost } = useSupportComplaint();
  const queryClient = useQueryClient();
  const catalog = useCatalog();
  const outlets = useOutlets();
  const replaceCart = useCartStore((state) => state.replace);
  const selectOutlet = useCatalogContext((state) => state.selectOutlet);
  const justCreated = created === 'true';
  const [cancelConfirmationOpen, setCancelConfirmationOpen] = useState(false);
  const [receiptUnavailableOpen, setReceiptUnavailableOpen] = useState(false);
  const order = useQuery({
    queryKey: ['mobile', 'customer', 'order', id],
    queryFn: () => loadOrder(id),
    enabled: Boolean(id),
    retry: false,
    refetchInterval: (query) => orderPollingInterval(query.state.data?.status),
    refetchIntervalInBackground: false,
  });
  const payment = useQuery({
    queryKey: ['mobile', 'customer', 'payment', id],
    queryFn: () => loadPayment(id),
    enabled: Boolean(id),
    retry: false,
  });
  const paymentMethod = payment.data?.paymentMethod?.toUpperCase();
  const cancel = useMutation({
    mutationKey: ['mobile', 'customer', 'cancel-order'],
    mutationFn: () => requestOrderCancellation(id),
    onSuccess: async () =>
      queryClient.invalidateQueries({
        queryKey: ['mobile', 'customer', 'order', id],
      }),
  });
  const reorder = useMutation({
    mutationKey: ['mobile', 'customer', 'reorder'],
    mutationFn: () => loadReorderQuote(id),
    onSuccess: (quote) => {
      selectOutlet(quote.outletId);
      replaceCart(
        quote.outletId,
        quote.orderType === 'DELIVERY' ? 'MOBILE_DELIVERY' : 'MOBILE_PICKUP',
        quote.items.map((item, index) => ({
          key: `reorder:${id}:${index}`,
          menuItemId: item.menuItemId,
          quantity: item.quantity,
          modifierIds: item.modifierIds,
          selections: item.selections,
        })),
        quote.customerNote,
      );
      router.push('/checkout');
    },
  });
  const data = order.data;
  const branchMapUrl = data
    ? branchGoogleMapsUrl(data.outletLatitude, data.outletLongitude)
    : null;
  const receipt = useOrderReceipt(id, data?.status);
  const statusIndex = data ? timelineIndex(data.status) : 0;

  return (
    <ScreenBackground source={catalogAssets.orderBackground}>
      <View style={styles.root}>
        <ScrollView bounces={false} contentContainerStyle={styles.page}>
          <View
            testID="order-detail-header"
            style={[styles.header, !rtl && styles.englishPhysicalReverse]}
          >
            <Image source={catalogAssets.cart} style={styles.cart} />
            <Text style={styles.title}>
              {rtl ? 'تفاصيل الطلب' : 'Order details'}
            </Text>
            <Pressable
              accessibilityLabel={rtl ? 'رجوع' : 'Back'}
              accessibilityRole="button"
              onPress={() => leaveOrder(justCreated)}
              testID="order-detail-return"
            >
              <Image
                testID="order-detail-return-icon"
                source={catalogAssets.back}
                style={[styles.back, !rtl && styles.backEnglish]}
              />
            </Pressable>
          </View>
          {order.isLoading ? (
            <StateCard
              text={rtl ? 'جارٍ تحميل تفاصيل الطلب…' : 'Loading order details…'}
            />
          ) : null}
          {order.isError ? (
            <StateCard
              error
              text={orderLoadErrorMessage(order.error, rtl)}
              onRetry={() => void order.refetch()}
            />
          ) : null}
          {data ? (
            <>
              <InfoRow
                testID="order-detail-id-row"
                label={rtl ? 'رقم الطلب' : 'Order number'}
                value={customerOrderNumber(data)}
                rtl={rtl}
              />
              <InfoRow
                testID="order-detail-status-row"
                label={rtl ? 'حالة الطلب' : 'Order status'}
                value={statusLabel(data.status, rtl)}
                rtl={rtl}
              />
              {branchMapUrl ? (
                <BranchLocationRow mapUrl={branchMapUrl} rtl={rtl} />
              ) : null}
              {receipt.receipt ? (
                <InfoRow
                  testID="order-detail-invoice-row"
                  label={rtl ? 'رقم الفاتورة' : 'Invoice number'}
                  value={`${receipt.receipt.invoiceNumber} · ${new Date(receipt.receipt.issuedAt).toLocaleString(rtl ? 'ar-SA' : 'en-GB')}`}
                  rtl={rtl}
                />
              ) : null}
              <View
                testID="order-detail-split"
                style={[styles.split, !rtl && styles.englishPhysicalReverse]}
              >
                <View style={styles.timeline}>
                  {timeline.map((status, index) => (
                    <View
                      key={status}
                      testID={`order-detail-timeline-${status}`}
                      style={[
                        styles.timelineRow,
                        !rtl && styles.englishPhysicalReverse,
                      ]}
                    >
                      <View
                        style={[
                          styles.timelineLabel,
                          index <= statusIndex && styles.timelineActive,
                        ]}
                      >
                        <Text
                          style={[
                            styles.timelineText,
                            index > statusIndex && styles.muted,
                          ]}
                        >
                          {statusLabel(status, rtl)}
                        </Text>
                      </View>
                      <Image
                        source={catalogAssets.orderStatus[index]}
                        style={[
                          styles.timelineIcon,
                          index > statusIndex && styles.iconMuted,
                        ]}
                      />
                    </View>
                  ))}
                </View>
                <View testID="order-detail-card-t" style={styles.fulfilment}>
                  <InfoPill
                    testID="order-detail-date-card"
                    label={rtl ? 'التاريخ' : 'Placed'}
                    value={formatDate(data.placedAt, locale)}
                  />
                  <InfoPill
                    testID="order-detail-type-card"
                    label={rtl ? 'نوع الطلب' : 'Type'}
                    value={
                      data.orderType === 'DELIVERY'
                        ? rtl
                          ? 'توصيل'
                          : 'Delivery'
                        : rtl
                          ? 'إستلام'
                          : 'Pickup'
                    }
                  />
                  <InfoPill
                    testID="order-detail-location-card"
                    label={rtl ? 'الفرع' : 'Outlet'}
                    value={localizedOrderOutletName(data, outlets.data, rtl)}
                  />
                  <InfoPill
                    testID="order-detail-payment-card"
                    label={rtl ? 'طريقة الدفع' : 'Payment method'}
                    value={
                      payment.data && paymentMethod
                        ? `${localizedPaymentMethod(paymentMethod, rtl)}${payment.data.maskedPan ? `  ${payment.data.maskedPan}` : ''}`
                        : rtl
                          ? 'تفاصيل الدفع غير منشورة من الخادم.'
                          : 'Payment details are not published by the backend.'
                    }
                    alert={!payment.data || !paymentMethod}
                  />
                  {data.orderType === 'DELIVERY' ? (
                    <AddressInfoPill
                      testID="order-detail-address-card"
                      label={rtl ? 'العنوان' : 'Address'}
                      value={formatDeliveryAddress(data, rtl)}
                      rtl={rtl}
                    />
                  ) : null}
                </View>
              </View>
              <OrderItems
                order={data}
                rtl={rtl}
                catalog={catalog.data?.items ?? []}
              />
              <View style={styles.totals}>
                <TotalRow
                  testID="order-detail-subtotal-row"
                  label={rtl ? 'المجموع الفرعي' : 'Subtotal'}
                  value={data.subtotal}
                  currency={data.currency}
                  rtl={rtl}
                />
                <TotalRow
                  testID="order-detail-discount-row"
                  label={rtl ? 'الخصم' : 'Discount'}
                  value={data.discountTotal}
                  currency={data.currency}
                  rtl={rtl}
                />
                {data.appliedOffers?.map((offer) => (
                  <View
                    key={offer.id}
                    testID={`order-detail-offer-${offer.id}`}
                    style={styles.offerSnapshot}
                  >
                    <Text style={styles.offerSnapshotTitle}>
                      {rtl ? offer.titleAr : offer.titleEn}
                    </Text>
                    <Text style={styles.offerSnapshotText}>
                      {rtl ? offer.explanationAr : offer.explanationEn}
                    </Text>
                  </View>
                ))}
                <TotalRow
                  testID="order-detail-delivery-row"
                  label={rtl ? 'التوصيل' : 'Delivery'}
                  value={data.deliveryFee}
                  currency={data.currency}
                  rtl={rtl}
                />
                <TotalRow
                  testID="order-detail-tax-row"
                  label={vatLabel(rtl, data.taxRate)}
                  value={data.taxTotal}
                  currency={data.currency}
                  rtl={rtl}
                />
                <TotalRow
                  testID="order-detail-total-row"
                  label={rtl ? 'الإجمالي' : 'Total'}
                  value={data.grandTotal}
                  currency={data.currency}
                  rtl={rtl}
                  strong
                />
              </View>
              <View style={styles.actionsPanel}>
                <View
                  testID="order-detail-actions"
                  style={[
                    styles.actions,
                    !rtl && styles.englishPhysicalReverse,
                  ]}
                >
                  {rtl ? (
                    <Pressable
                      testID="reorder-order"
                      accessibilityRole="button"
                      disabled={!isOnline || reorder.isPending}
                      onPress={() => reorder.mutate()}
                      style={[
                        styles.action,
                        (!isOnline || reorder.isPending) &&
                          styles.actionDisabled,
                      ]}
                    >
                      <Image
                        source={catalogAssets.orderRepeat}
                        style={styles.actionIcon}
                      />
                      <Text style={styles.actionText}>
                        {reorder.isPending ? 'جارٍ التحقق…' : 'إعادة الطلب'}
                      </Text>
                    </Pressable>
                  ) : null}
                  <Pressable
                    testID="contact-order-support"
                    accessibilityRole="button"
                    onPress={() => openSupport({ orderId: id })}
                    style={styles.action}
                  >
                    <Image
                      source={catalogAssets.orderSupport}
                      style={styles.actionIcon}
                    />
                    <Text style={styles.actionText}>
                      {rtl ? 'التواصل مع الدعم' : 'Contact support'}
                    </Text>
                  </Pressable>
                  {!rtl ? (
                    <Pressable
                      testID="reorder-order"
                      accessibilityRole="button"
                      disabled={!isOnline || reorder.isPending}
                      onPress={() => reorder.mutate()}
                      style={[
                        styles.action,
                        (!isOnline || reorder.isPending) &&
                          styles.actionDisabled,
                      ]}
                    >
                      <Image
                        source={catalogAssets.orderRepeat}
                        style={styles.actionIcon}
                      />
                      <Text style={styles.actionText}>
                        {reorder.isPending ? 'Checking…' : 'Reorder'}
                      </Text>
                    </Pressable>
                  ) : null}
                  <Pressable
                    testID="download-receipt"
                    accessibilityLabel={
                      rtl
                        ? 'تحميل الفاتورة الضريبية المبسطة'
                        : 'Download receipt / tax invoice'
                    }
                    accessibilityRole="button"
                    disabled={!isOnline || receipt.pending}
                    onPress={() => {
                      if (!receipt.eligible) {
                        setReceiptUnavailableOpen(true);
                        return;
                      }
                      void receipt.open();
                    }}
                    style={[
                      styles.action,
                      receipt.pending && styles.actionDisabled,
                    ]}
                  >
                    <Image
                      source={catalogAssets.receipt}
                      style={styles.actionIcon}
                    />
                    <Text style={styles.actionText}>
                      {receipt.pending
                        ? rtl
                          ? 'جارٍ التحميل…'
                          : 'Downloading…'
                        : rtl
                          ? 'تحميل الإيصال'
                          : 'Download receipt'}
                    </Text>
                  </Pressable>
                </View>
                {receipt.error ? (
                  <Text
                    accessibilityRole="alert"
                    style={styles.error}
                    testID="download-receipt-error"
                  >
                    {receiptErrorMessage(receipt.error, rtl)}
                  </Text>
                ) : null}
                {receipt.saved && !receipt.error ? (
                  <Text
                    accessibilityRole="text"
                    style={styles.success}
                    testID="download-receipt-saved"
                  >
                    {rtl
                      ? 'تم حفظ الفاتورة في مجلد التنزيل.'
                      : 'The receipt was saved to your download folder.'}
                  </Text>
                ) : null}
                {reorder.isError ? (
                  <Text accessibilityRole="alert" style={styles.error}>
                    {rtl
                      ? 'تعذر إعادة الطلب. قد يكون أحد الأصناف أو الخيارات غير متاح حالياً.'
                      : 'This order cannot be reordered because an item or option is no longer available.'}
                  </Text>
                ) : null}
                {!terminalStatuses.has(data.status) ? (
                  <Pressable
                    testID="cancel-order"
                    disabled={!isOnline || cancel.isPending}
                    onPress={() => setCancelConfirmationOpen(true)}
                    style={styles.cancel}
                  >
                    <Text style={styles.cancelText}>
                      {cancel.isPending
                        ? rtl
                          ? 'جارٍ إرسال الطلب…'
                          : 'Sending request…'
                        : rtl
                          ? 'إلغاء الطلب'
                          : 'Request cancellation'}
                    </Text>
                  </Pressable>
                ) : null}
                {cancel.isError ? (
                  <Text accessibilityRole="alert" style={styles.error}>
                    {rtl
                      ? 'رفض الخادم طلب الإلغاء في حالة الطلب الحالية.'
                      : 'The backend rejected cancellation in the current order state.'}
                  </Text>
                ) : null}
              </View>
            </>
          ) : null}
        </ScrollView>
        <CommerceBottomNav active="orders" />
        <AuthNoticeModal
          locale={locale}
          message={
            rtl
              ? 'لا يمكنك تحميل إيصال للطلبات غير المكتملة.'
              : "You can't download a receipt for incompleted orders."
          }
          onClose={() => setReceiptUnavailableOpen(false)}
          title={rtl ? 'الإيصال غير متاح' : 'Receipt unavailable'}
          visible={receiptUnavailableOpen}
        />
        <Modal
          animationType="fade"
          hardwareAccelerated
          navigationBarTranslucent
          onRequestClose={receipt.cancelStoragePrompt}
          statusBarTranslucent
          transparent
          visible={receipt.storagePromptOpen}
        >
          <View
            style={[
              styles.cancelModalShade,
              !rtl && styles.cancelModalShadeEnglish,
            ]}
          >
            <Pressable
              accessibilityLabel={
                rtl
                  ? 'إغلاق طلب الوصول للتنزيلات'
                  : 'Close storage access request'
              }
              onPress={receipt.cancelStoragePrompt}
              style={StyleSheet.absoluteFill}
              testID="receipt-storage-backdrop"
            />
            <View
              accessibilityViewIsModal
              style={styles.cancelConfirmationCard}
              testID="receipt-storage-prompt"
            >
              <Image
                source={catalogAssets.receipt}
                style={styles.storagePromptIcon}
              />
              <View style={styles.storagePromptAccent} />
              <Text style={styles.cancelConfirmationTitle}>
                {rtl ? 'حفظ الفاتورة' : 'Save your receipt'}
              </Text>
              <Text style={styles.cancelConfirmationMessage}>
                {rtl
                  ? 'يحتاج هذا الجهاز إلى السماح للتطبيق بحفظ الفاتورة في مجلد التنزيل. لن يصل لقمة إلى ملفاتك الأخرى.'
                  : 'This device needs your approval to save the receipt in Downloads. Luqma will not access your other files.'}
              </Text>
              <View
                testID="receipt-storage-actions"
                style={[
                  styles.cancelConfirmationActions,
                  !rtl && styles.englishPhysicalReverse,
                ]}
              >
                <Pressable
                  accessibilityRole="button"
                  onPress={receipt.cancelStoragePrompt}
                  style={[
                    styles.cancelConfirmationButton,
                    styles.keepOrderButton,
                  ]}
                  testID="receipt-storage-cancel"
                >
                  <Text style={styles.keepOrderText}>
                    {rtl ? 'ليس الآن' : 'Not now'}
                  </Text>
                </Pressable>
                <Pressable
                  accessibilityRole="button"
                  onPress={receipt.confirmStoragePrompt}
                  style={[
                    styles.cancelConfirmationButton,
                    styles.storagePromptConfirm,
                  ]}
                  testID="receipt-storage-confirm"
                >
                  <Text style={styles.confirmCancellationText}>
                    {rtl ? 'السماح والحفظ' : 'Allow and save'}
                  </Text>
                </Pressable>
              </View>
            </View>
          </View>
        </Modal>
        <Modal
          animationType="fade"
          hardwareAccelerated
          navigationBarTranslucent
          onRequestClose={() => setCancelConfirmationOpen(false)}
          statusBarTranslucent
          transparent
          visible={cancelConfirmationOpen}
        >
          <View style={styles.cancelModalShade}>
            <Pressable
              accessibilityLabel={
                rtl
                  ? 'إغلاق نافذة تأكيد إلغاء الطلب'
                  : 'Close cancellation confirmation'
              }
              onPress={() => setCancelConfirmationOpen(false)}
              style={StyleSheet.absoluteFill}
              testID="cancel-order-confirmation-backdrop"
            />
            <View
              accessibilityRole="alert"
              accessibilityViewIsModal
              style={[
                styles.cancelConfirmationCard,
                !rtl && styles.cancelConfirmationCardEnglish,
              ]}
              testID="cancel-order-confirmation-card"
            >
              <View
                style={[
                  styles.cancelConfirmationAccent,
                  !rtl && styles.cancelConfirmationAccentEnglish,
                ]}
              />
              <Text
                style={[
                  styles.cancelConfirmationTitle,
                  !rtl && styles.cancelConfirmationTitleEnglish,
                ]}
              >
                {rtl ? 'هل تريد إلغاء الطلب؟' : 'Cancel this order?'}
              </Text>
              <Text
                style={[
                  styles.cancelConfirmationMessage,
                  !rtl && styles.cancelConfirmationMessageEnglish,
                ]}
              >
                {rtl
                  ? 'لن يتم إلغاء طلبك إلا بعد التأكيد.'
                  : 'Your order will not be cancelled unless you confirm.'}
              </Text>
              <View
                testID="cancel-order-confirmation-actions"
                style={[
                  styles.cancelConfirmationActions,
                  !rtl && styles.englishPhysicalReverse,
                ]}
              >
                <Pressable
                  accessibilityRole="button"
                  onPress={() => setCancelConfirmationOpen(false)}
                  style={[
                    styles.cancelConfirmationButton,
                    styles.keepOrderButton,
                    !rtl && styles.cancelConfirmationButtonEnglish,
                    !rtl && styles.keepOrderButtonEnglish,
                  ]}
                  testID="cancel-order-keep"
                >
                  <Text
                    style={[
                      styles.keepOrderText,
                      !rtl && styles.keepOrderTextEnglish,
                    ]}
                  >
                    {rtl ? 'الاحتفاظ بالطلب' : 'Keep order'}
                  </Text>
                </Pressable>
                <Pressable
                  accessibilityRole="button"
                  disabled={!isOnline || cancel.isPending}
                  onPress={() => {
                    setCancelConfirmationOpen(false);
                    cancel.mutate();
                  }}
                  style={[
                    styles.cancelConfirmationButton,
                    styles.confirmCancellationButton,
                    !rtl && styles.cancelConfirmationButtonEnglish,
                    (!isOnline || cancel.isPending) && styles.actionDisabled,
                  ]}
                  testID="cancel-order-confirm"
                >
                  <Text style={styles.confirmCancellationText}>
                    {rtl ? 'تأكيد الإلغاء' : 'Confirm cancellation'}
                  </Text>
                </Pressable>
              </View>
            </View>
          </View>
        </Modal>
        {supportHost}
      </View>
    </ScreenBackground>
  );
}

function OrderItems({
  order,
  rtl,
  catalog,
}: {
  order: CustomerOrderDetail;
  rtl: boolean;
  catalog: CatalogItem[];
}) {
  return (
    <View style={styles.items}>
      <Text style={styles.sectionTitle}>
        {rtl ? 'ملخص الطلب:' : 'Order summary'}
      </Text>
      {order.items.map((item, index) => {
        const entry = catalog.find(
          (value) => value.item.id === item.menuItemId,
        );
        return (
          <View
            key={item.id}
            testID={`order-detail-item-${item.id}`}
            style={[styles.itemRow, !rtl && styles.englishPhysicalReverse]}
          >
            <View
              testID={`order-detail-price-${item.id}`}
              style={[styles.itemPrice, !rtl && styles.englishPhysicalReverse]}
            >
              <Image source={catalogAssets.currency} style={styles.currency} />
              <Text style={styles.priceText}>{item.totalPrice}</Text>
            </View>
            <View
              testID={`order-detail-quantity-${item.id}`}
              style={[styles.quantity, !rtl && styles.englishPhysicalReverse]}
            >
              <Text style={styles.quantityButton}>＋</Text>
              <Text style={styles.quantityValue}>{item.quantity}</Text>
              <Text style={styles.quantityButton}>−</Text>
            </View>
            <Text style={styles.itemName}>
              {(rtl ? item.nameAr : item.nameEn) || item.menuItemId}
              {(item.specifications ?? []).map(
                (specification) =>
                  `\n${
                    (rtl
                      ? specification.specificationNameAr
                      : specification.specificationNameEn) ||
                    (rtl ? 'المواصفة' : 'Specification')
                  }: ${
                    (rtl
                      ? specification.optionNameAr
                      : specification.optionNameEn) || specification.optionId
                  } (${Number(specification.priceDelta) >= 0 ? '+' : ''}${specification.priceDelta} ${order.currency})`,
              )}
            </Text>
            <Pressable
              accessibilityLabel={
                rtl
                  ? `عرض ${item.nameAr || item.nameEn || item.menuItemId}`
                  : `View ${item.nameEn || item.nameAr || item.menuItemId}`
              }
              accessibilityRole="button"
              onPress={() => router.push(`/menu/items/${item.menuItemId}`)}
              style={styles.thumbLink}
              testID={`order-detail-item-image-${item.menuItemId}`}
            >
              {entry ? (
                <CatalogImage
                  item={entry.item}
                  fallbackIndex={index}
                  style={styles.thumb}
                  testID={`order-detail-thumb-${item.menuItemId}`}
                />
              ) : (
                <Image
                  source={catalogFallbackImage(index)}
                  style={styles.thumb}
                />
              )}
            </Pressable>
          </View>
        );
      })}
    </View>
  );
}

export function receiptErrorMessage(error: unknown, rtl: boolean): string {
  if (error instanceof ApiError && error.message.trim()) {
    return error.message;
  }
  return rtl
    ? 'تعذر تحميل الفاتورة. حاول مرة أخرى.'
    : 'The receipt could not be downloaded. Try again.';
}

export function orderLoadErrorMessage(error: unknown, rtl: boolean): string {
  if (error instanceof ApiError) {
    if (error.code === 'UNAUTHORIZED') {
      return rtl
        ? 'انتهت جلسة تسجيل الدخول. سجل الدخول مرة أخرى.'
        : 'Your sign-in session expired. Sign in again.';
    }
    if (error.code === 'FORBIDDEN' || error.code === 'NOT_FOUND') {
      return rtl
        ? 'هذا الطلب غير متاح لهذا الحساب.'
        : 'This order is not available for this account.';
    }
    if (error.code === 'OFFLINE') {
      return rtl
        ? 'لا يوجد اتصال بالإنترنت. تحقق من الاتصال وحاول مرة أخرى.'
        : 'There is no internet connection. Check it and try again.';
    }
    if (
      error.code === 'TIMEOUT' ||
      error.code === 'BACKEND_UNAVAILABLE' ||
      error.code === 'SERVER'
    ) {
      return rtl
        ? 'تعذر تحميل الطلب بسبب مشكلة تقنية. حاول مرة أخرى.'
        : 'The order could not be loaded because of a technical problem. Try again.';
    }
  }
  return rtl
    ? 'تعذر تحميل تفاصيل الطلب. حاول مرة أخرى.'
    : 'The order details could not be loaded. Try again.';
}

function timelineIndex(status: string): number {
  if (status === 'SENT_TO_KITCHEN' || status === 'READY')
    return status === 'READY' ? 2 : 1;
  if (status === 'CANCELLED' || status === 'REFUNDED') return 0;
  return Math.max(0, timeline.indexOf(status as (typeof timeline)[number]));
}
function statusLabel(status: string, rtl: boolean): string {
  const ar: Record<string, string> = {
    PLACED: 'تم إنشاء الطلب',
    ACCEPTED: 'تم تأكيد الطلب',
    SENT_TO_KITCHEN: 'أرسل للمطبخ',
    PREPARING: 'جاري التحضير',
    READY: 'جاهز',
    OUT_FOR_DELIVERY: 'خرج للتوصيل',
    COMPLETED: 'تم التوصيل',
    CANCELLED: 'ملغي',
    REFUND_REQUESTED: 'طلب استرداد',
    REFUNDED: 'تم الاسترداد',
  };
  return rtl
    ? (ar[status] ?? status)
    : status.replaceAll('_', ' ').toLowerCase();
}
function formatDate(value: string | undefined, locale: 'ar' | 'en'): string {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isNaN(date.valueOf())
    ? value
    : new Intl.DateTimeFormat(locale === 'ar' ? 'ar-SA' : 'en-GB', {
        dateStyle: 'medium',
        timeStyle: 'short',
        timeZone: 'Asia/Riyadh',
      }).format(date);
}
function InfoRow({
  label,
  value,
  rtl,
  testID,
}: {
  label: string;
  value: string;
  rtl: boolean;
  testID?: string;
}) {
  return (
    <View
      testID={testID}
      style={[styles.infoRow, !rtl && styles.englishPhysicalReverse]}
    >
      <Text
        numberOfLines={1}
        testID={testID ? `${testID}-value` : undefined}
        style={[styles.infoValue, rtl && styles.rtlCardValue]}
      >
        {value}
      </Text>
      <Text style={styles.infoLabel}>{label}</Text>
    </View>
  );
}
function BranchLocationRow({ mapUrl, rtl }: { mapUrl: string; rtl: boolean }) {
  const label = rtl ? 'موقع الفرع' : 'Branch Location';
  return (
    <View
      testID="order-detail-branch-location-row"
      style={[styles.infoRow, !rtl && styles.englishPhysicalReverse]}
    >
      <Pressable
        accessibilityHint={
          rtl
            ? 'يفتح موقع الفرع في خرائط Google'
            : 'Opens the branch location in Google Maps'
        }
        accessibilityLabel={label}
        accessibilityRole="link"
        hitSlop={10}
        onPress={() => void Linking.openURL(mapUrl)}
        testID="order-detail-branch-location-link"
      >
        <Image
          source={catalogAssets.locationTarget}
          style={styles.branchLocationIcon}
          testID="order-detail-branch-location-icon"
        />
      </Pressable>
      <Text style={styles.infoLabel}>{label}</Text>
    </View>
  );
}
function InfoPill({
  label,
  value,
  alert,
  testID,
}: {
  label: string;
  value: string;
  alert?: boolean;
  testID?: string;
}) {
  return (
    <View testID={testID} style={styles.infoPill}>
      <Text style={styles.pillLabel}>{label}:</Text>
      <Text
        testID={testID ? `${testID}-value` : undefined}
        accessibilityRole={alert ? 'alert' : undefined}
        numberOfLines={2}
        style={[styles.pillValue, alert && styles.integration]}
      >
        {value}
      </Text>
    </View>
  );
}

const ADDRESS_MARQUEE_GAP = 28;
const ADDRESS_MARQUEE_SPEED = 34;

export function addressMarqueeOffsets(cycleWidth: number, rtl: boolean) {
  return rtl ? { start: -cycleWidth, end: 0 } : { start: 0, end: -cycleWidth };
}

function AddressInfoPill({
  label,
  value,
  rtl,
  testID,
}: {
  label: string;
  value: string;
  rtl: boolean;
  testID: string;
}) {
  return (
    <View testID={testID} style={styles.infoPill}>
      <Text style={styles.pillLabel}>{label}:</Text>
      <AddressMarquee rtl={rtl} testID={`${testID}-value`} value={value} />
    </View>
  );
}

function AddressMarquee({
  value,
  rtl,
  testID,
}: {
  value: string;
  rtl: boolean;
  testID: string;
}) {
  const [offset] = useState(() => new Animated.Value(0));
  const [viewportWidth, setViewportWidth] = useState(0);
  const [textWidth, setTextWidth] = useState(0);
  const cycleWidth = textWidth + ADDRESS_MARQUEE_GAP;
  const copyCount =
    textWidth > 0 ? Math.max(3, Math.ceil(viewportWidth / cycleWidth) + 2) : 3;

  useEffect(() => {
    offset.stopAnimation();
    if (viewportWidth <= 0 || textWidth <= 0) {
      offset.setValue(0);
      return;
    }
    // Arabic travels left-to-right; English travels right-to-left.
    const { start, end } = addressMarqueeOffsets(cycleWidth, rtl);
    offset.setValue(start);
    const animation = Animated.loop(
      Animated.timing(offset, {
        toValue: end,
        duration: Math.max(
          4_000,
          Math.round((cycleWidth / ADDRESS_MARQUEE_SPEED) * 1_000),
        ),
        easing: Easing.linear,
        useNativeDriver: true,
      }),
    );
    animation.start();
    return () => animation.stop();
  }, [cycleWidth, offset, rtl, textWidth, viewportWidth]);

  const valueStyle = [
    styles.pillValue,
    rtl ? styles.addressTextRtl : styles.addressTextLtr,
  ];
  return (
    <View
      accessible
      accessibilityLabel={value}
      accessibilityHint={
        rtl
          ? 'يتحرك العنوان باستمرار من اليسار إلى اليمين'
          : 'Address scrolls continuously from right to left'
      }
      onLayout={(event) =>
        setViewportWidth(Math.ceil(event.nativeEvent.layout.width))
      }
      style={styles.addressViewport}
      testID={testID}
    >
      <Text
        accessible={false}
        numberOfLines={1}
        onTextLayout={(event) =>
          setTextWidth(Math.ceil(event.nativeEvent.lines[0]?.width ?? 0))
        }
        style={[valueStyle, styles.addressMeasure]}
        testID={`${testID}-measure`}
      >
        {value}
      </Text>
      <Animated.View
        renderToHardwareTextureAndroid
        shouldRasterizeIOS
        style={[
          styles.addressTrack,
          {
            width: cycleWidth * copyCount,
            transform: [{ translateX: offset }],
          },
        ]}
        testID={`${testID}-marquee`}
      >
        {Array.from({ length: copyCount }, (_, index) => (
          <View key={index} style={{ width: cycleWidth }}>
            <Text
              accessible={false}
              numberOfLines={1}
              style={[valueStyle, { width: textWidth }]}
            >
              {value}
            </Text>
          </View>
        ))}
      </Animated.View>
    </View>
  );
}
function TotalRow({
  label,
  value,
  currency,
  rtl,
  strong,
  testID,
}: {
  label: string;
  value: string;
  currency: string;
  rtl: boolean;
  strong?: boolean;
  testID?: string;
}) {
  return (
    <View
      testID={testID}
      style={[styles.totalRow, !rtl && styles.englishPhysicalReverse]}
    >
      <Text
        testID={testID ? `${testID}-value` : undefined}
        style={[
          styles.totalValue,
          rtl && styles.rtlCardValue,
          strong && styles.strong,
        ]}
      >
        {value} {currency}
      </Text>
      <Text style={[styles.totalLabel, strong && styles.strong]}>{label}</Text>
    </View>
  );
}
function StateCard({
  text,
  error,
  onRetry,
}: {
  text: string;
  error?: boolean;
  onRetry?: () => void;
}) {
  return (
    <View style={styles.state}>
      <Text
        accessibilityRole={error ? 'alert' : undefined}
        style={[styles.stateText, error && styles.error]}
      >
        {text}
      </Text>
      {onRetry ? (
        <Pressable onPress={onRetry} style={styles.retry}>
          <Text style={styles.retryText}>Retry / إعادة المحاولة</Text>
        </Pressable>
      ) : null}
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
// These rows are authored in their intended physical screen order. Pinning
// their direction prevents native RTL layout from mirroring the whole card a
// second time while the Arabic text itself remains right-aligned.
const fixedPhysicalRow = {
  direction: 'ltr' as const,
  flexDirection: 'row' as const,
};
const styles = StyleSheet.create({
  root: { flex: 1 },
  page: { padding: 16, paddingBottom: 35 },
  englishPhysicalReverse: {
    direction: 'ltr',
    flexDirection: 'row-reverse',
  },
  header: {
    height: 112,
    ...fixedPhysicalRow,
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  cart: { width: 62, height: 62 },
  back: { width: 54, height: 54 },
  backEnglish: { transform: [{ scaleX: -1 }] },
  title: { color: '#08764F', fontSize: 30 },
  infoRow: {
    minHeight: 66,
    marginBottom: 12,
    paddingHorizontal: 18,
    borderRadius: 27,
    backgroundColor: '#E4EEE8',
    ...fixedPhysicalRow,
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 15,
    ...shadow,
  },
  infoLabel: { color: '#08764F', fontSize: 22, textAlign: 'right' },
  infoValue: { flex: 1, color: '#FF6554', fontSize: 19, textAlign: 'left' },
  branchLocationIcon: { width: 38, height: 38, tintColor: '#FF6554' },
  rtlCardValue: { textAlign: 'right' },
  split: { ...fixedPhysicalRow, gap: 13 },
  timeline: {
    flex: 1,
    padding: 12,
    borderRadius: 28,
    backgroundColor: '#E4EEE8',
    ...shadow,
  },
  timelineRow: {
    minHeight: 57,
    ...fixedPhysicalRow,
    alignItems: 'center',
    gap: 9,
  },
  timelineLabel: {
    flex: 1,
    minHeight: 43,
    borderRadius: 20,
    backgroundColor: '#EAF2ED',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  timelineActive: { backgroundColor: '#EAF2ED' },
  timelineText: { color: '#FF6554', fontSize: 16, textAlign: 'center' },
  timelineIcon: { width: 39, height: 39 },
  muted: { color: '#08764F' },
  iconMuted: { opacity: 0.48 },
  fulfilment: {
    flex: 1,
    padding: 12,
    borderRadius: 28,
    backgroundColor: '#E4EEE8',
    ...shadow,
  },
  infoPill: {
    minHeight: 52,
    marginBottom: 9,
    padding: 8,
    borderRadius: 20,
    backgroundColor: '#EAF2ED',
    ...shadow,
  },
  pillLabel: { color: '#08764F', fontSize: 16, textAlign: 'right' },
  pillValue: { color: '#FF6554', fontSize: 14, textAlign: 'right' },
  addressViewport: { height: 22, overflow: 'hidden', justifyContent: 'center' },
  addressTrack: {
    position: 'absolute',
    left: 0,
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
  },
  addressMeasure: { position: 'absolute', width: 2_000, opacity: 0 },
  addressTextRtl: { writingDirection: 'rtl', textAlign: 'right' },
  addressTextLtr: { writingDirection: 'ltr', textAlign: 'left' },
  sectionTitle: {
    color: '#08764F',
    fontSize: 26,
    textAlign: 'right',
    marginBottom: 10,
  },
  integration: {
    color: '#8E453D',
    fontSize: 14,
    lineHeight: 21,
    textAlign: 'center',
  },
  items: {
    marginTop: 14,
    padding: 17,
    borderRadius: 30,
    backgroundColor: '#E4EEE8',
    ...shadow,
  },
  itemRow: {
    minHeight: 76,
    marginBottom: 10,
    padding: 8,
    borderRadius: 24,
    backgroundColor: '#EAF2ED',
    ...fixedPhysicalRow,
    alignItems: 'center',
    gap: 8,
    ...shadow,
  },
  itemPrice: { ...fixedPhysicalRow, alignItems: 'center' },
  currency: { width: 28, height: 28 },
  priceText: { color: '#FF6554', fontSize: 21 },
  quantity: {
    minWidth: 104,
    height: 42,
    borderRadius: 19,
    backgroundColor: '#DCE9E2',
    ...fixedPhysicalRow,
    alignItems: 'center',
    justifyContent: 'space-around',
    ...shadow,
  },
  quantityButton: { color: '#08764F', fontSize: 22 },
  quantityValue: { color: '#08764F', fontSize: 22 },
  itemName: { flex: 1, color: '#FF6554', fontSize: 18, textAlign: 'right' },
  thumbLink: { width: 61, height: 58, borderRadius: 14 },
  thumb: { width: 61, height: 58, borderRadius: 14 },
  totals: {
    marginTop: 14,
    padding: 18,
    borderRadius: 29,
    backgroundColor: '#E4EEE8',
    ...shadow,
  },
  totalRow: {
    minHeight: 42,
    ...fixedPhysicalRow,
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  totalLabel: { color: '#08764F', fontSize: 19, textAlign: 'right' },
  totalValue: { color: '#FF6554', fontSize: 18, textAlign: 'left' },
  strong: { fontSize: 23 },
  actionsPanel: {
    marginTop: 14,
    padding: 17,
    borderRadius: 30,
    backgroundColor: '#E4EEE8',
    ...shadow,
  },
  actions: {
    ...fixedPhysicalRow,
    alignItems: 'stretch',
    gap: 10,
  },
  action: {
    flex: 1,
    minWidth: 0,
    minHeight: 116,
    paddingHorizontal: 6,
    paddingVertical: 12,
    borderRadius: 26,
    backgroundColor: '#EAF2ED',
    ...fixedPhysicalRow,
    flexDirection: 'column',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 7,
    ...shadow,
  },
  actionDisabled: { opacity: 0.55 },
  actionIcon: { width: 37, height: 37, flexShrink: 0 },
  actionText: {
    width: '100%',
    flexShrink: 1,
    color: '#08764F',
    fontSize: 16,
    lineHeight: 21,
    textAlign: 'center',
  },
  cancel: {
    minHeight: 69,
    marginTop: 15,
    borderRadius: 31,
    backgroundColor: '#FF604F',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  cancelText: { color: 'white', fontSize: 27 },
  cancelModalShade: {
    flex: 1,
    padding: 24,
    backgroundColor: 'rgba(7, 54, 38, 0.48)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  cancelModalShadeEnglish: {
    backgroundColor: 'rgba(8, 50, 35, 0.42)',
  },
  cancelConfirmationCard: {
    width: '100%',
    maxWidth: 430,
    padding: 22,
    backgroundColor: 'transparent',
    alignItems: 'center',
  },
  cancelConfirmationCardEnglish: {
    maxWidth: 410,
    paddingHorizontal: 24,
    paddingTop: 26,
    paddingBottom: 22,
    borderRadius: 34,
    backgroundColor: '#E5F0EA',
    ...shadow,
    elevation: 14,
  },
  cancelConfirmationAccent: {
    width: 54,
    height: 6,
    marginBottom: 18,
    borderRadius: 3,
    backgroundColor: '#FF604F',
  },
  cancelConfirmationAccentEnglish: {
    width: 58,
    height: 8,
    borderRadius: 4,
  },
  storagePromptIcon: { width: 58, height: 58, marginBottom: 8 },
  storagePromptAccent: {
    width: 54,
    height: 6,
    marginBottom: 18,
    borderRadius: 3,
    backgroundColor: '#08764F',
  },
  storagePromptConfirm: { backgroundColor: '#08764F' },
  cancelConfirmationTitle: {
    color: '#FFFFFF',
    fontSize: 27,
    textAlign: 'center',
  },
  cancelConfirmationTitleEnglish: { color: '#FF6554', fontSize: 30 },
  cancelConfirmationMessage: {
    marginTop: 10,
    color: '#EAF2ED',
    fontSize: 17,
    lineHeight: 25,
    textAlign: 'center',
  },
  cancelConfirmationMessageEnglish: {
    color: '#08764F',
    fontSize: 19,
    lineHeight: 28,
  },
  cancelConfirmationActions: {
    width: '100%',
    marginTop: 22,
    ...fixedPhysicalRow,
    gap: 12,
  },
  cancelConfirmationButton: {
    flex: 1,
    minHeight: 58,
    paddingHorizontal: 12,
    borderRadius: 25,
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  cancelConfirmationButtonEnglish: {
    minHeight: 54,
    borderRadius: 27,
  },
  keepOrderButton: { backgroundColor: '#D8EADF' },
  keepOrderButtonEnglish: { backgroundColor: '#08764F' },
  confirmCancellationButton: { backgroundColor: '#FF604F' },
  keepOrderText: { color: '#08764F', fontSize: 17, textAlign: 'center' },
  keepOrderTextEnglish: { color: 'white', fontSize: 19 },
  confirmCancellationText: {
    color: 'white',
    fontSize: 17,
    textAlign: 'center',
  },
  error: { color: '#B32727', textAlign: 'center', marginTop: 9 },
  success: { color: '#08764F', textAlign: 'center', marginTop: 9 },
  state: {
    marginTop: 100,
    padding: 24,
    borderRadius: 28,
    backgroundColor: '#E4EEE8',
    alignItems: 'center',
    ...shadow,
  },
  stateText: { color: '#08764F', fontSize: 21, textAlign: 'center' },
  retry: {
    minHeight: 48,
    marginTop: 15,
    paddingHorizontal: 20,
    borderRadius: 24,
    backgroundColor: '#08764F',
    justifyContent: 'center',
  },
  retryText: { color: 'white', fontSize: 17 },
  offerSnapshot: {
    marginBottom: 9,
    padding: 11,
    borderRadius: 18,
    backgroundColor: '#D8EADF',
  },
  offerSnapshotTitle: { color: '#08764F', fontSize: 17, textAlign: 'right' },
  offerSnapshotText: { color: '#667D72', fontSize: 14, textAlign: 'right' },
});
