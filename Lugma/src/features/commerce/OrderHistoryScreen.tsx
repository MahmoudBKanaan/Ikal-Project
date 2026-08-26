import { useQuery } from '@tanstack/react-query';
import { router } from 'expo-router';
import { useEffect, useMemo, useRef, useState } from 'react';
import {
  Image,
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  View,
} from 'react-native';
import { useCartStore } from '@/features/cart/store';
import { catalogAssets } from '@/features/catalog/assets';
import { CatalogImage } from '@/features/catalog/CatalogImage';
import { CommerceBottomNav } from '@/features/catalog/CommerceChrome';
import { useCatalogContext } from '@/features/catalog/store';
import { useCatalog } from '@/features/catalog/use-catalog';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { loadSession } from '@/shared/auth/session-store';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { AppTextInput as TextInput } from '@/shared/ui/AppTextInput';
import {
  loadOrder,
  loadOrderHistory,
  loadReorderQuote,
  type CustomerOrderItem,
  type CustomerOrderSummary,
} from './commerce-api';
import { GuestSignInCard } from './GuestSignInCard';
import { useSupportComplaint } from './use-support-complaint';
import { customerOrderNumber } from './order-number';
import { orderHistoryCatalogItem } from './order-history-image';
import {
  canRateOrder,
  ratingItemRoute,
  ratingPickerRows,
} from './order-rating-picker';

type Filter = 'ALL' | 'COMPLETED' | 'CURRENT' | 'CANCELLED';
const currentStatuses = new Set([
  'DRAFT',
  'PLACED',
  'ACCEPTED',
  'SENT_TO_KITCHEN',
  'PREPARING',
  'READY',
  'OUT_FOR_DELIVERY',
]);
const cancelledStatuses = new Set([
  'CANCELLED',
  'REFUND_REQUESTED',
  'REFUNDED',
]);
type RatingPickerState = {
  orderId: string;
  items?: CustomerOrderItem[];
  loading: boolean;
  error: boolean;
  blocked?: boolean;
};

export function OrderHistoryScreen() {
  const locale = getLocale();
  const rtl = locale === 'ar';
  const { openSupport, supportHost } = useSupportComplaint();
  const [filter, setFilter] = useState<Filter>('ALL');
  const [search, setSearch] = useState('');
  const [notice, setNotice] = useState<string>();
  const [reorderingId, setReorderingId] = useState<string>();
  const [ratingPicker, setRatingPicker] = useState<RatingPickerState>();
  const [ratingBackdropReady, setRatingBackdropReady] = useState(false);
  const ratingRequestId = useRef(0);
  const replaceCart = useCartStore((state) => state.replace);
  const selectOutlet = useCatalogContext((state) => state.selectOutlet);
  const catalog = useCatalog();
  const orders = useQuery({
    queryKey: ['mobile', 'customer', 'orders', 'history'],
    queryFn: async () => ((await loadSession()) ? loadOrderHistory() : null),
    retry: false,
    refetchInterval: 15_000,
    refetchIntervalInBackground: false,
  });
  const visible = useMemo(
    () =>
      (orders.data?.content ?? []).filter((order) => {
        const matchesFilter =
          filter === 'ALL' ||
          (filter === 'COMPLETED'
            ? order.status === 'COMPLETED'
            : filter === 'CURRENT'
              ? currentStatuses.has(order.status)
              : cancelledStatuses.has(order.status));
        return (
          matchesFilter &&
          (!search.trim() ||
            customerOrderNumber(order)
              .toLowerCase()
              .includes(search.trim().toLowerCase()))
        );
      }),
    [filter, orders.data?.content, search],
  );

  useEffect(() => {
    if (!ratingPicker) return;
    const timer = setTimeout(() => setRatingBackdropReady(true), 320);
    return () => clearTimeout(timer);
  }, [ratingPicker]);

  const closeRatingPicker = () => {
    ratingRequestId.current += 1;
    setRatingBackdropReady(false);
    setRatingPicker(undefined);
  };

  const loadRatingItems = async (orderId: string) => {
    const requestId = ++ratingRequestId.current;
    setRatingPicker({ orderId, loading: true, error: false });
    try {
      const detail = await loadOrder(orderId);
      if (requestId !== ratingRequestId.current) return;
      if (!ratingPickerRows(detail.items, catalog.data?.items, locale).length) {
        setRatingPicker({ orderId, loading: false, error: true });
        return;
      }
      setRatingPicker({
        orderId,
        items: detail.items,
        loading: false,
        error: false,
      });
    } catch {
      if (requestId !== ratingRequestId.current) return;
      setRatingPicker({ orderId, loading: false, error: true });
    }
  };

  const openRating = (order: CustomerOrderSummary) => {
    setNotice(undefined);
    if (!canRateOrder(order.status)) {
      setRatingPicker({
        orderId: order.id,
        loading: false,
        error: false,
        blocked: true,
      });
      return;
    }
    void loadRatingItems(order.id);
  };

  const rateItem = (menuItemId: string) => {
    if (!ratingPicker) return;
    const orderId = ratingPicker.orderId;
    closeRatingPicker();
    router.push(ratingItemRoute(orderId, menuItemId) as never);
  };

  const reorder = async (order: CustomerOrderSummary) => {
    setNotice(undefined);
    setReorderingId(order.id);
    try {
      const quote = await loadReorderQuote(order.id);
      selectOutlet(quote.outletId);
      replaceCart(
        quote.outletId,
        quote.orderType === 'DELIVERY' ? 'MOBILE_DELIVERY' : 'MOBILE_PICKUP',
        quote.items.map((item, index) => ({
          key: `reorder:${order.id}:${index}`,
          menuItemId: item.menuItemId,
          quantity: item.quantity,
          modifierIds: item.modifierIds,
          selections: item.selections,
        })),
        quote.customerNote,
      );
      router.push('/checkout');
    } catch {
      setNotice(
        rtl
          ? 'تعذر إعادة الطلب. قد يكون أحد الأصناف أو الخيارات غير متاح حالياً.'
          : 'This order cannot be reordered because an item or option is no longer available.',
      );
    } finally {
      setReorderingId(undefined);
    }
  };

  return (
    <ScreenBackground source={catalogAssets.historyBackground}>
      <View style={styles.root}>
        <ScrollView
          testID="order-history-scroll"
          bounces={false}
          contentContainerStyle={styles.page}
        >
          <View
            testID="order-history-header"
            style={[styles.header, !rtl && styles.headerEnglish]}
          >
            <Pressable
              testID="order-history-cart"
              accessibilityRole="button"
              accessibilityLabel={rtl ? 'فتح السلة' : 'Open cart'}
              hitSlop={8}
              onPress={() => router.push('/cart')}
            >
              <Image source={catalogAssets.cart} style={styles.cart} />
            </Pressable>
            <Text style={styles.title}>{rtl ? 'طلباتي' : 'My orders'}</Text>
            <Image
              testID="order-history-logo"
              source={rtl ? catalogAssets.logo : catalogAssets.logoEnglish}
              resizeMode="contain"
              style={styles.logo}
            />
          </View>
          {orders.data === null ? <GuestSignInCard rtl={rtl} /> : null}
          {orders.data !== null ? (
            <>
              <View
                testID="order-history-search-bar"
                style={[styles.search, !rtl && styles.englishPhysicalReverse]}
              >
                <Image
                  source={catalogAssets.history.search}
                  style={styles.searchIcon}
                />
                <TextInput
                  testID="order-search"
                  value={search}
                  onChangeText={setSearch}
                  placeholder={rtl ? 'ابحث عن طلب قديم' : 'Search by order ID'}
                  placeholderTextColor="#08764F"
                  style={[
                    styles.searchInput,
                    {
                      fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks',
                      textAlign: rtl ? 'right' : 'left',
                    },
                  ]}
                />
              </View>
              <ScrollView
                horizontal
                showsHorizontalScrollIndicator={false}
                style={styles.filterScroller}
                contentContainerStyle={styles.filterScrollerContent}
                testID="order-history-filter-scroller"
              >
                <View testID="order-history-filters" style={styles.filters}>
                  {(
                    ['ALL', 'COMPLETED', 'CURRENT', 'CANCELLED'] as Filter[]
                  ).map((value, index) => (
                    <Pressable
                      key={value}
                      testID={`orders-${value.toLowerCase()}`}
                      onPress={() => setFilter(value)}
                      style={[
                        styles.filter,
                        !rtl && styles.englishPhysicalReverse,
                        filter === value && styles.filterActive,
                      ]}
                    >
                      {index === 0 ? (
                        <Image
                          source={catalogAssets.history.all}
                          style={styles.filterIcon}
                        />
                      ) : (
                        <View
                          style={[
                            styles.dot,
                            {
                              backgroundColor:
                                index === 1
                                  ? '#07913D'
                                  : index === 2
                                    ? '#FFC31A'
                                    : '#FF654D',
                            },
                          ]}
                        />
                      )}
                      <Text style={styles.filterText}>
                        {labelFilter(value, rtl)}
                      </Text>
                    </Pressable>
                  ))}
                </View>
              </ScrollView>
              {orders.isLoading ? (
                <State text={rtl ? 'جارٍ تحميل الطلبات…' : 'Loading orders…'} />
              ) : null}
              {orders.isError ? (
                <State
                  error
                  text={
                    rtl
                      ? 'تعذر تحميل طلباتك من الخادم.'
                      : 'Your orders could not be loaded from the backend.'
                  }
                />
              ) : null}
              {!orders.isLoading && !orders.isError && !visible.length ? (
                <State
                  text={rtl ? 'لا توجد طلبات مطابقة.' : 'No matching orders.'}
                />
              ) : null}
              {visible.map((order, index) => {
                const imageItem = orderHistoryCatalogItem(
                  order,
                  catalog.data?.items,
                );
                return (
                  <View
                    key={order.id}
                    style={styles.orderCard}
                    testID={`order-history-card-${order.id}`}
                  >
                    <View
                      style={[
                        styles.orderTop,
                        !rtl && styles.englishPhysicalReverse,
                      ]}
                      testID={`order-history-top-${order.id}`}
                    >
                      <View style={styles.orderCopy}>
                        <Text style={styles.date}>
                          {rtl ? 'التاريخ: ' : 'Date: '}
                          {formatDate(order.placedAt, locale)}
                        </Text>
                        <Text style={styles.status}>
                          {statusLabel(order.status, rtl)}
                        </Text>
                        <Text style={styles.meta}>
                          {customerOrderNumber(order)}
                        </Text>
                        <Text
                          style={styles.total}
                          testID={`order-history-total-${order.id}`}
                        >
                          {rtl ? 'الإجمالي: ' : 'Total: '}
                          {order.grandTotal} {order.currency}
                        </Text>
                      </View>
                      <Pressable
                        accessibilityHint={
                          rtl
                            ? 'يفتح تفاصيل هذا الطلب'
                            : 'Opens this order’s details'
                        }
                        accessibilityLabel={
                          rtl
                            ? `عرض تفاصيل الطلب ${customerOrderNumber(order)}`
                            : `View details for order ${customerOrderNumber(order)}`
                        }
                        accessibilityRole="button"
                        onPress={() => router.push(`/orders/${order.id}`)}
                        style={styles.foodLink}
                        testID={`order-history-image-link-${order.id}`}
                      >
                        {imageItem ? (
                          <CatalogImage
                            item={imageItem}
                            fallbackIndex={index}
                            style={styles.food}
                            testID={`order-history-image-${order.id}`}
                          />
                        ) : (
                          <View
                            style={[styles.food, styles.foodUnavailable]}
                            testID={`order-history-image-unavailable-${order.id}`}
                          />
                        )}
                      </Pressable>
                    </View>
                    <View
                      style={[
                        styles.actions,
                        !rtl && styles.englishPhysicalReverse,
                      ]}
                      testID={`order-history-actions-${order.id}`}
                    >
                      <Pressable
                        accessibilityLabel={rtl ? 'الإيصال' : 'Receipt'}
                        onPress={() => router.push(`/orders/${order.id}`)}
                        style={styles.action}
                      >
                        <Image
                          source={catalogAssets.history.receipt}
                          style={styles.actionIcon}
                        />
                      </Pressable>
                      <Pressable
                        accessibilityLabel={rtl ? 'الدعم' : 'Support'}
                        onPress={() => openSupport({ orderId: order.id })}
                        style={styles.action}
                      >
                        <Image
                          source={catalogAssets.history.support}
                          style={styles.actionIcon}
                        />
                      </Pressable>
                      <Pressable
                        accessibilityRole="button"
                        accessibilityLabel={rtl ? 'التقييم' : 'Rate'}
                        onPress={() => openRating(order)}
                        style={styles.action}
                        testID={`rate-order-${order.id}`}
                      >
                        <Image
                          source={catalogAssets.history.rating}
                          style={styles.actionIcon}
                        />
                      </Pressable>
                      <Pressable
                        testID={`reorder-order-${order.id}`}
                        accessibilityLabel={rtl ? 'إعادة الطلب' : 'Reorder'}
                        accessibilityRole="button"
                        disabled={reorderingId !== undefined}
                        onPress={() => void reorder(order)}
                        style={[
                          styles.action,
                          reorderingId !== undefined && styles.disabled,
                        ]}
                      >
                        <Image
                          source={catalogAssets.history.reorder}
                          style={styles.actionIcon}
                        />
                      </Pressable>
                    </View>
                    {reorderingId === order.id ? (
                      <Text style={styles.reorderNote}>
                        {rtl
                          ? 'جارٍ التحقق من الأسعار والتوفر…'
                          : 'Checking current prices and availability…'}
                      </Text>
                    ) : null}
                  </View>
                );
              })}
              {notice ? (
                <Text accessibilityRole="alert" style={styles.notice}>
                  {notice}
                </Text>
              ) : null}
            </>
          ) : null}
        </ScrollView>
        <CommerceBottomNav active="orders" />
        <Modal
          animationType="fade"
          onRequestClose={closeRatingPicker}
          presentationStyle="overFullScreen"
          statusBarTranslucent
          transparent
          visible={Boolean(ratingPicker)}
        >
          {ratingPicker ? (
            <View
              accessibilityViewIsModal
              style={styles.ratingOverlay}
              testID="rating-picker-layer"
            >
              <Pressable
                accessibilityLabel={
                  rtl ? 'إغلاق قائمة أصناف التقييم' : 'Close rating item list'
                }
                accessibilityRole="button"
                onPress={closeRatingPicker}
                pointerEvents={ratingBackdropReady ? 'auto' : 'none'}
                style={StyleSheet.absoluteFill}
                testID="rating-picker-backdrop"
              />
              <View
                accessibilityViewIsModal
                style={styles.ratingPickerCard}
                testID="rating-picker-card"
              >
                <View style={styles.ratingPickerAccent} />
                <Text style={styles.ratingPickerTitle}>
                  {rtl ? 'اختر صنفاً لتقييمه' : 'Choose an item to rate'}
                </Text>
                <Text style={styles.ratingPickerHint}>
                  {rtl
                    ? 'تعرض هذه القائمة الأصناف الموجودة في طلبك.'
                    : 'This list contains the items from your order.'}
                </Text>
                {ratingPicker?.loading ? (
                  <Text
                    testID="rating-picker-loading"
                    style={styles.ratingPickerState}
                  >
                    {rtl ? 'جارٍ تحميل أصناف الطلب…' : 'Loading order items…'}
                  </Text>
                ) : null}
                {ratingPicker?.blocked ? (
                  <Text
                    accessibilityRole="alert"
                    style={styles.ratingPickerState}
                    testID="rating-picker-blocked"
                  >
                    {rtl
                      ? 'يمكن تقييم الطلبات المكتملة فقط.'
                      : 'Only completed orders can be rated.'}
                  </Text>
                ) : null}
                {ratingPicker?.error ? (
                  <View style={styles.ratingPickerError}>
                    <Text
                      accessibilityRole="alert"
                      style={styles.ratingPickerState}
                    >
                      {rtl
                        ? 'تعذر تحميل أصناف هذا الطلب من الخادم.'
                        : 'The order items could not be loaded from the backend.'}
                    </Text>
                    <Pressable
                      accessibilityRole="button"
                      onPress={() => void loadRatingItems(ratingPicker.orderId)}
                      style={styles.ratingRetry}
                      testID="rating-picker-retry"
                    >
                      <Text style={styles.ratingRetryText}>
                        {rtl ? 'إعادة المحاولة' : 'Try again'}
                      </Text>
                    </Pressable>
                  </View>
                ) : null}
                {ratingPicker?.items ? (
                  <ScrollView
                    contentContainerStyle={styles.ratingItemList}
                    showsVerticalScrollIndicator={false}
                    testID="rating-picker-items"
                  >
                    {ratingPickerRows(
                      ratingPicker.items,
                      catalog.data?.items,
                      locale,
                    ).map((item, index) => (
                      <Pressable
                        accessibilityLabel={
                          rtl ? `تقييم ${item.name}` : `Rate ${item.name}`
                        }
                        accessibilityRole="button"
                        key={item.menuItemId}
                        onPress={() => rateItem(item.menuItemId)}
                        style={[styles.ratingItem, rtl && styles.ratingItemRtl]}
                        testID={`rate-item-${item.menuItemId}`}
                      >
                        <CatalogImage
                          item={item.catalogItem}
                          fallbackIndex={index}
                          style={styles.ratingItemImage}
                          testID={`rate-item-image-${item.menuItemId}`}
                        />
                        <View style={styles.ratingItemCopy}>
                          <Text
                            numberOfLines={2}
                            style={[
                              styles.ratingItemName,
                              rtl && styles.ratingItemTextRtl,
                            ]}
                          >
                            {item.name}
                          </Text>
                          <Text
                            style={[
                              styles.ratingItemQuantity,
                              rtl && styles.ratingItemTextRtl,
                            ]}
                          >
                            {rtl
                              ? `الكمية: ${item.quantity}`
                              : `Quantity: ${item.quantity}`}
                          </Text>
                        </View>
                        <Image
                          source={catalogAssets.history.rating}
                          style={styles.ratingItemAffordance}
                        />
                      </Pressable>
                    ))}
                  </ScrollView>
                ) : null}
                <Pressable
                  accessibilityRole="button"
                  onPress={closeRatingPicker}
                  style={styles.ratingPickerClose}
                  testID="rating-picker-close"
                >
                  <Text style={styles.ratingPickerCloseText}>
                    {rtl ? 'إغلاق' : 'Close'}
                  </Text>
                </Pressable>
              </View>
            </View>
          ) : null}
        </Modal>
        {supportHost}
      </View>
    </ScreenBackground>
  );
}

function labelFilter(value: Filter, rtl: boolean) {
  const en = {
    ALL: 'All',
    COMPLETED: 'Completed',
    CURRENT: 'Current',
    CANCELLED: 'Cancelled',
  };
  const ar = {
    ALL: 'كل الطلبات',
    COMPLETED: 'المكتملة',
    CURRENT: 'الجارية',
    CANCELLED: 'الملغاة',
  };
  return (rtl ? ar : en)[value];
}
function statusLabel(value: string, rtl: boolean) {
  const ar: Record<string, string> = {
    PLACED: 'تم إنشاء الطلب',
    ACCEPTED: 'تم تأكيد الطلب',
    SENT_TO_KITCHEN: 'أرسل للمطبخ',
    PREPARING: 'جاري التحضير',
    READY: 'جاهز',
    OUT_FOR_DELIVERY: 'خرج للتوصيل',
    COMPLETED: 'تم توصيل الطلب',
    CANCELLED: 'ملغي',
    REFUND_REQUESTED: 'طلب استرداد',
    REFUNDED: 'تم الاسترداد',
  };
  return rtl ? (ar[value] ?? value) : value.replaceAll('_', ' ').toLowerCase();
}
function formatDate(value: string | undefined, locale: 'ar' | 'en') {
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
function State({ text, error }: { text: string; error?: boolean }) {
  return (
    <View style={styles.state}>
      <Text
        accessibilityRole={error ? 'alert' : undefined}
        style={[styles.stateText, error && styles.error]}
      >
        {text}
      </Text>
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
const fixedPhysicalRow = {
  direction: 'ltr' as const,
  flexDirection: 'row' as const,
};
const styles = StyleSheet.create({
  root: { flex: 1 },
  page: {
    paddingHorizontal: 16,
    paddingTop: 8,
    paddingBottom: 110,
  },
  header: {
    height: 112,
    ...fixedPhysicalRow,
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  headerEnglish: { flexDirection: 'row-reverse' },
  englishPhysicalReverse: {
    direction: 'ltr',
    flexDirection: 'row-reverse',
  },
  cart: { width: 60, height: 60 },
  title: { color: '#08764F', fontSize: 30 },
  logo: { width: 135, height: 92 },
  search: {
    marginTop: -3,
    minHeight: 68,
    paddingHorizontal: 16,
    borderRadius: 30,
    backgroundColor: '#E4EEE8',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    ...shadow,
  },
  searchIcon: { width: 48, height: 48 },
  searchInput: { flex: 1, color: '#08764F', fontSize: 20 },
  filterScroller: { marginVertical: 2 },
  filterScrollerContent: {
    flexGrow: 1,
    paddingHorizontal: 12,
    paddingVertical: 12,
  },
  filters: { flexDirection: 'row', gap: 12 },
  filter: {
    minHeight: 49,
    paddingHorizontal: 14,
    borderRadius: 22,
    backgroundColor: '#E4EEE8',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 10,
    ...shadow,
  },
  filterActive: { backgroundColor: '#FFD45B' },
  filterIcon: { width: 32, height: 32 },
  dot: { width: 22, height: 22, borderRadius: 11 },
  filterText: { color: '#08764F', fontSize: 14, textAlign: 'center' },
  orderCard: {
    marginBottom: 17,
    padding: 16,
    borderRadius: 31,
    backgroundColor: '#E4EEE8',
    ...shadow,
  },
  orderTop: { flexDirection: 'row', alignItems: 'center', gap: 13 },
  orderCopy: { flex: 1, justifyContent: 'center' },
  date: { color: '#08764F', fontSize: 16, textAlign: 'center' },
  status: {
    color: '#FF6554',
    fontSize: 28,
    textAlign: 'center',
    marginVertical: 12,
  },
  meta: { color: '#08764F', fontSize: 17, textAlign: 'center' },
  total: {
    marginTop: 7,
    color: '#FF6554',
    fontSize: 20,
    textAlign: 'center',
  },
  food: {
    width: 145,
    height: 145,
    borderRadius: 24,
    flexShrink: 0,
    overflow: 'hidden',
    backgroundColor: '#D6E4DC',
  },
  foodLink: { borderRadius: 24, flexShrink: 0 },
  foodUnavailable: { backgroundColor: '#D6E4DC' },
  actions: { marginTop: 14, flexDirection: 'row', gap: 11 },
  action: {
    flex: 1,
    height: 76,
    borderRadius: 22,
    backgroundColor: '#EAF2ED',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  actionIcon: { width: 58, height: 58, resizeMode: 'contain' },
  disabled: { opacity: 0.45 },
  reorderNote: {
    color: '#8E453D',
    fontSize: 13,
    textAlign: 'center',
    marginTop: 10,
  },
  notice: { color: '#8E453D', fontSize: 15, textAlign: 'center', padding: 10 },
  ratingOverlay: {
    position: 'absolute',
    top: 0,
    right: 0,
    bottom: 0,
    left: 0,
    zIndex: 200,
    elevation: 24,
    padding: 22,
    backgroundColor: 'transparent',
    alignItems: 'center',
    justifyContent: 'center',
  },
  ratingPickerCard: {
    width: '100%',
    maxWidth: 460,
    maxHeight: '82%',
    padding: 20,
    borderRadius: 36,
    backgroundColor: '#E4EEE8',
    alignItems: 'center',
    zIndex: 1,
    ...shadow,
  },
  ratingPickerAccent: {
    width: 54,
    height: 6,
    marginBottom: 14,
    borderRadius: 3,
    backgroundColor: '#FF6554',
  },
  ratingPickerTitle: {
    color: '#08764F',
    fontSize: 26,
    textAlign: 'center',
  },
  ratingPickerHint: {
    marginTop: 7,
    color: '#315F50',
    fontSize: 15,
    textAlign: 'center',
  },
  ratingPickerState: {
    marginVertical: 24,
    color: '#08764F',
    fontSize: 17,
    textAlign: 'center',
  },
  ratingPickerError: { width: '100%', alignItems: 'center' },
  ratingRetry: {
    minHeight: 48,
    paddingHorizontal: 24,
    borderRadius: 22,
    backgroundColor: '#08764F',
    alignItems: 'center',
    justifyContent: 'center',
  },
  ratingRetryText: { color: 'white', fontSize: 16 },
  ratingItemList: {
    width: '100%',
    paddingHorizontal: 14,
    paddingVertical: 18,
    gap: 16,
  },
  ratingItem: {
    width: '100%',
    minHeight: 82,
    padding: 10,
    borderRadius: 24,
    backgroundColor: '#EAF2ED',
    ...fixedPhysicalRow,
    alignItems: 'center',
    gap: 13,
    ...shadow,
  },
  ratingItemRtl: { flexDirection: 'row-reverse' },
  ratingItemImage: {
    width: 64,
    height: 64,
    borderRadius: 18,
    flexShrink: 0,
    overflow: 'hidden',
    backgroundColor: '#D6E4DC',
  },
  ratingItemAffordance: { width: 36, height: 36, resizeMode: 'contain' },
  ratingItemCopy: { flex: 1 },
  ratingItemName: { color: '#FF6554', fontSize: 19, textAlign: 'left' },
  ratingItemQuantity: {
    marginTop: 4,
    color: '#08764F',
    fontSize: 14,
    textAlign: 'left',
  },
  ratingItemTextRtl: { textAlign: 'right', writingDirection: 'rtl' },
  ratingPickerClose: {
    minWidth: 150,
    minHeight: 50,
    paddingHorizontal: 22,
    borderRadius: 23,
    backgroundColor: '#D8EADF',
    alignItems: 'center',
    justifyContent: 'center',
  },
  ratingPickerCloseText: { color: '#08764F', fontSize: 17 },
  state: {
    padding: 25,
    borderRadius: 28,
    backgroundColor: '#E4EEE8',
    ...shadow,
  },
  stateText: { color: '#08764F', fontSize: 20, textAlign: 'center' },
  error: { color: '#B32727' },
});
