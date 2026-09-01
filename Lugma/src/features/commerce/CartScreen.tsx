import { useQuery } from '@tanstack/react-query';
import { router } from 'expo-router';
import { useEffect, useMemo, useState } from 'react';
import {
  Image,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  View,
} from 'react-native';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { useCartStore, type CartLineInput } from '@/features/cart/store';
import {
  localizedItemName,
  type CatalogItem,
} from '@/features/catalog/catalog-api';
import { catalogAssets, catalogFallbackImage } from '@/features/catalog/assets';
import { CatalogImage } from '@/features/catalog/CatalogImage';
import {
  BranchSelectorCard,
  SelectorChevron,
} from '@/features/catalog/CommerceChrome';
import {
  formatBranchLabel,
  localizedOutletName,
} from '@/features/catalog/outlet-api';
import { useCatalogContext } from '@/features/catalog/store';
import { useCatalog } from '@/features/catalog/use-catalog';
import { useOutlets } from '@/features/catalog/use-outlets';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { loadPublicOffers, type PublicOffer } from './commerce-api';
import {
  applicableDiscounts,
  meetsOfferMinimum,
  previewOfferDiscount,
} from './discount-eligibility';
import { configuredLinePricing } from './configured-line-pricing';
import { offerTargetsMenuItem } from './offer-targets';

export function CartScreen() {
  const locale = getLocale();
  const rtl = locale === 'ar';
  const catalog = useCatalog();
  const outlets = useOutlets();
  const outletId = useCatalogContext((state) => state.outletId);
  const selectOutlet = useCatalogContext((state) => state.selectOutlet);
  const lines = useCartStore((state) => state.lines);
  const cartChannel = useCartStore((state) => state.channel);
  const setCartContext = useCartStore((state) => state.setContext);
  const setQuantity = useCartStore((state) => state.setQuantity);
  const remove = useCartStore((state) => state.remove);
  const couponCode = useCartStore((state) => state.couponCode);
  const setCouponCode = useCartStore((state) => state.setCouponCode);
  const [discountsOpen, setDiscountsOpen] = useState(false);
  const [outletsOpen, setOutletsOpen] = useState(false);
  const cartMenuItemIds = useMemo(
    () => [...new Set(lines.map((line) => line.menuItemId))].sort(),
    [lines],
  );
  const offers = useQuery({
    queryKey: ['mobile', 'public-offers', 'cart', cartMenuItemIds],
    queryFn: () => loadPublicOffers(cartMenuItemIds),
    retry: false,
  });
  const availableDiscounts = useMemo(
    () => applicableDiscounts(offers.data?.content ?? [], cartMenuItemIds),
    [cartMenuItemIds, offers.data?.content],
  );
  const selectedDiscount = availableDiscounts.find(
    (offer) => offer.code === couponCode,
  );
  useEffect(() => {
    if (
      offers.isSuccess &&
      couponCode &&
      lines.length > 0 &&
      !selectedDiscount
    ) {
      setCouponCode(undefined);
    }
  }, [
    couponCode,
    lines.length,
    offers.isSuccess,
    selectedDiscount,
    setCouponCode,
  ]);
  const rows = lines.map((line, index) => ({
    line,
    index,
    entry: catalog.data?.items.find(
      (value) => value.item.id === line.menuItemId,
    ),
  }));
  const discountLines = rows.flatMap((row) => {
    const configured = row.entry
      ? configuredLinePricing(row.entry, row.line, outletId)
      : null;
    return configured
      ? [
          {
            menuItemId: row.line.menuItemId,
            quantity: row.line.quantity,
            unitPrice: configured.unitPrice,
          },
        ]
      : [];
  });
  const subtotal = discountLines.reduce(
    (sum, line) => sum + line.unitPrice * line.quantity,
    0,
  );
  const discountEligible =
    selectedDiscount != null && meetsOfferMinimum(selectedDiscount, subtotal);
  const discountPreview =
    selectedDiscount && discountEligible
      ? previewOfferDiscount(selectedDiscount, discountLines)
      : 0;
  const estimatedTotal = Math.max(0, subtotal - discountPreview);
  const outlet = outlets.data?.find((value) => value.id === outletId);
  const outletLabel = formatBranchLabel(outlet, locale);

  return (
    <ScreenBackground source={catalogAssets.cartBackground} mirror>
      <View style={styles.root}>
        <View
          testID="cart-header"
          style={[styles.header, !rtl && styles.englishPhysicalReverse]}
        >
          <View testID="cart-branch-selector" style={styles.branchSelectorWrap}>
            <BranchSelectorCard
              expanded={outletsOpen}
              label={outletLabel}
              locale={locale}
              compactEnglish
              onPress={() => setOutletsOpen((value) => !value)}
            />
            {outletsOpen && (
              <View
                style={[styles.outletMenu, !rtl && styles.outletMenuEnglish]}
                testID="order-details-outlet-menu"
              >
                {outlets.data?.length ? (
                  outlets.data.map((availableOutlet) => (
                    <Pressable
                      accessibilityRole="button"
                      accessibilityState={{
                        selected: availableOutlet.id === outletId,
                      }}
                      key={availableOutlet.id}
                      onPress={() => {
                        selectOutlet(availableOutlet.id);
                        setCartContext(availableOutlet.id, cartChannel);
                        setOutletsOpen(false);
                      }}
                      style={styles.outletOption}
                      testID={`order-details-outlet-${availableOutlet.id}`}
                    >
                      <Text
                        style={[
                          styles.outletOptionText,
                          availableOutlet.id === outletId &&
                            styles.outletOptionSelected,
                        ]}
                      >
                        {localizedOutletName(availableOutlet, locale)}
                      </Text>
                    </Pressable>
                  ))
                ) : (
                  <Text style={styles.outletMenuEmpty}>
                    {rtl
                      ? 'لم ينشر الخادم فروعاً متاحة'
                      : 'No outlets published by the server'}
                  </Text>
                )}
              </View>
            )}
          </View>
          <Text
            adjustsFontSizeToFit
            minimumFontScale={0.75}
            numberOfLines={1}
            style={styles.title}
          >
            {rtl ? 'تفاصيل الطلب' : 'Order details'}
          </Text>
          <Pressable
            accessibilityLabel={rtl ? 'رجوع' : 'Back'}
            accessibilityRole="button"
            onPress={() => router.back()}
            style={styles.backButton}
          >
            <Image
              source={catalogAssets.back}
              resizeMode="contain"
              style={[styles.back, !rtl && styles.backEnglish]}
              testID="cart-back-icon"
            />
          </Pressable>
        </View>

        <ScrollView
          bounces={false}
          contentContainerStyle={[
            styles.content,
            rows.length > 0 && styles.contentWithSummary,
          ]}
        >
          {!rows.length && (
            <View style={styles.empty}>
              <Image
                source={catalogAssets.cartBig}
                resizeMode="contain"
                style={styles.emptyIcon}
              />
              <Text style={styles.emptyTitle}>
                {rtl ? 'سلتك فارغة' : 'Your cart is empty'}
              </Text>
              <Pressable
                onPress={() => router.replace('/menu')}
                style={styles.browse}
              >
                <Text style={styles.browseText}>
                  {rtl ? 'تصفح القائمة' : 'Browse menu'}
                </Text>
              </Pressable>
            </View>
          )}
          {rows.map((row) => (
            <CartLineCard
              key={row.line.key}
              {...row}
              outletId={outletId}
              selectedOffer={discountEligible ? selectedDiscount : undefined}
              rtl={rtl}
              locale={locale}
              setQuantity={setQuantity}
              remove={remove}
            />
          ))}
        </ScrollView>

        {rows.length > 0 && (
          <View style={styles.summary}>
            <SummaryRow
              testID="cart-subtotal-row"
              label={rtl ? 'المجموع الفرعي' : 'Subtotal'}
              value={subtotal.toFixed(0)}
              rtl={rtl}
            />
            <View style={[styles.couponRow, !rtl && styles.englishPhysicalRow]}>
              <Text style={styles.summaryLabel}>
                {rtl ? 'تطبيق كود الخصم' : 'Apply coupon code'}
              </Text>
              <Pressable
                testID="discount-list-trigger"
                accessibilityRole="button"
                accessibilityState={{ expanded: discountsOpen }}
                accessibilityLabel={
                  rtl ? 'عرض الخصومات المتاحة' : 'Show available discounts'
                }
                onPress={() => setDiscountsOpen((value) => !value)}
                style={styles.couponPill}
              >
                <View
                  pointerEvents="none"
                  style={styles.couponChevronSlot}
                  testID="discount-selector-icon-slot"
                >
                  <SelectorChevron
                    expanded={discountsOpen}
                    testID="discount-selector-icon"
                  />
                </View>
                <Text numberOfLines={1} style={styles.couponSelection}>
                  {selectedDiscount
                    ? localizedOfferTitle(selectedDiscount, rtl)
                    : rtl
                      ? 'الخصومات المتاحة'
                      : 'Available discounts'}
                </Text>
              </Pressable>
            </View>
            {discountsOpen && (
              <DiscountList
                discounts={availableDiscounts}
                loading={offers.isLoading}
                error={offers.isError}
                selectedId={couponCode}
                rtl={rtl}
                onSelect={(value) => {
                  setCouponCode(value);
                  setDiscountsOpen(false);
                }}
              />
            )}
            {selectedDiscount && !discountEligible ? (
              <Text accessibilityRole="alert" style={styles.discountWarning}>
                {rtl
                  ? `أضف أصنافاً حتى ${Number(selectedDiscount.minimumSubtotal).toFixed(0)} ر.س لاستخدام هذا العرض.`
                  : `Add items to reach SAR ${Number(selectedDiscount.minimumSubtotal).toFixed(0)} to use this offer.`}
              </Text>
            ) : null}
            <SummaryRow
              testID="cart-discount-row"
              label={rtl ? 'الخصم' : 'Discount'}
              value={
                selectedDiscount && discountEligible
                  ? discountPreview.toFixed(0)
                  : '—'
              }
              muted={!discountEligible}
              rtl={rtl}
            />
            <SummaryRow
              label={rtl ? 'التوصيل' : 'Delivery'}
              value="—"
              muted
              rtl={rtl}
            />
            <SummaryRow
              testID="cart-estimated-total-row"
              label={rtl ? 'الإجمالي التقديري' : 'Estimated total'}
              value={estimatedTotal.toFixed(0)}
              rtl={rtl}
            />
            <Pressable
              testID="continue-checkout"
              accessibilityRole="button"
              onPress={() => router.push('/checkout')}
              style={[styles.checkout, !rtl && styles.checkoutEnglish]}
            >
              <Text style={styles.checkoutText}>
                {rtl ? 'خلينا نطلب الآن' : 'Continue to checkout'}
              </Text>
            </Pressable>
          </View>
        )}
      </View>
    </ScreenBackground>
  );
}

function localizedOfferTitle(offer: PublicOffer, rtl: boolean) {
  return (
    (rtl ? offer.titleAr : offer.titleEn) ||
    offer.title ||
    (rtl ? 'خصم متاح' : 'Available discount')
  );
}

function DiscountList({
  discounts,
  loading,
  error,
  selectedId,
  rtl,
  onSelect,
}: {
  discounts: PublicOffer[];
  loading: boolean;
  error: boolean;
  selectedId?: string;
  rtl: boolean;
  onSelect(value?: string): void;
}) {
  return (
    <ScrollView
      testID="discount-list"
      accessibilityRole="menu"
      nestedScrollEnabled
      showsVerticalScrollIndicator={false}
      style={styles.discountList}
      contentContainerStyle={styles.discountListContent}
    >
      <Pressable
        accessibilityRole="menuitem"
        onPress={() => onSelect(undefined)}
        style={[
          styles.discountOption,
          !selectedId && styles.discountOptionSelected,
        ]}
      >
        <Text
          style={[
            styles.discountOptionText,
            { textAlign: rtl ? 'right' : 'left' },
          ]}
        >
          {rtl ? 'بدون خصم' : 'No discount'}
        </Text>
        {!selectedId && <Text style={styles.discountCheck}>✓</Text>}
      </Pressable>
      {loading && (
        <Text style={styles.discountState}>
          {rtl ? 'جارٍ تحميل الخصومات…' : 'Loading discounts…'}
        </Text>
      )}
      {error && (
        <Text accessibilityRole="alert" style={styles.discountState}>
          {rtl
            ? 'تعذر تحميل الخصومات المتاحة.'
            : 'Available discounts could not be loaded.'}
        </Text>
      )}
      {!loading && !error && discounts.length === 0 && (
        <Text style={styles.discountState}>
          {rtl
            ? 'لا توجد خصومات متاحة الآن.'
            : 'No discounts are currently available.'}
        </Text>
      )}
      {discounts.map((offer) => (
        <Pressable
          key={offer.id}
          testID={`discount-option-${offer.id}`}
          accessibilityRole="menuitem"
          onPress={() => onSelect(offer.code)}
          style={[
            styles.discountOption,
            selectedId === offer.code && styles.discountOptionSelected,
          ]}
        >
          <View style={styles.discountOptionCopy}>
            <Text
              numberOfLines={1}
              style={[
                styles.discountOptionText,
                { textAlign: rtl ? 'right' : 'left' },
              ]}
            >
              {localizedOfferTitle(offer, rtl)}
            </Text>
            {!!(rtl ? offer.descriptionAr : offer.descriptionEn) && (
              <Text
                numberOfLines={2}
                style={[
                  styles.discountDescription,
                  { textAlign: rtl ? 'right' : 'left' },
                ]}
              >
                {rtl ? offer.descriptionAr : offer.descriptionEn}
              </Text>
            )}
          </View>
          {selectedId === offer.code && (
            <Text style={styles.discountCheck}>✓</Text>
          )}
        </Pressable>
      ))}
    </ScrollView>
  );
}

function CartLineCard({
  line,
  index,
  entry,
  outletId,
  selectedOffer,
  rtl,
  locale,
  setQuantity,
  remove,
}: {
  line: CartLineInput;
  index: number;
  entry?: CatalogItem;
  outletId?: string;
  selectedOffer?: PublicOffer;
  rtl: boolean;
  locale: 'ar' | 'en';
  setQuantity(key: string, quantity: number): void;
  remove(key: string): void;
}) {
  const configured = entry
    ? configuredLinePricing(entry, line, outletId)
    : null;
  const lineOfferPrice =
    selectedOffer &&
    configured &&
    offerTargetsMenuItem(selectedOffer, line.menuItemId) &&
    selectedOffer.discountType === 'FIXED_ITEM_PRICE'
      ? Number(selectedOffer.discountValue)
      : undefined;
  const description = entry
    ? (rtl ? entry.item.descriptionAr : entry.item.descriptionEn) ||
      entry.item.displayDescription ||
      ''
    : '';
  return (
    <View
      testID={`cart-line-${index}`}
      style={[styles.line, !rtl && styles.englishPhysicalReverse]}
    >
      <View style={styles.lineCopy}>
        <Text
          numberOfLines={2}
          style={[
            styles.lineName,
            !rtl && styles.lineNameEnglish,
            {
              textAlign: rtl ? 'right' : 'left',
              writingDirection: rtl ? 'rtl' : 'ltr',
            },
          ]}
        >
          {entry
            ? localizedItemName(entry.item, locale)
            : rtl
              ? 'صنف غير منشور'
              : 'Unavailable item'}
        </Text>
        <Text
          numberOfLines={3}
          style={[
            styles.description,
            {
              textAlign: rtl ? 'right' : 'left',
              writingDirection: rtl ? 'rtl' : 'ltr',
            },
          ]}
        >
          {description}
        </Text>
        <View
          testID={`cart-line-actions-${index}`}
          style={[styles.lineActions, !rtl && styles.englishPhysicalReverse]}
        >
          <View style={styles.pricePill}>
            <Image
              source={catalogAssets.currency}
              resizeMode="contain"
              style={styles.currency}
            />
            <Text style={styles.priceText}>
              {lineOfferPrice != null
                ? lineOfferPrice.toFixed(0)
                : configured
                  ? configured.unitPrice.toFixed(0)
                  : '—'}
            </Text>
            <Text style={styles.priceLabel}>{rtl ? 'السعر' : 'Price'}</Text>
          </View>
          <View
            testID={`cart-line-quantity-${index}`}
            style={[styles.quantity, !rtl && styles.englishCounterOrder]}
          >
            <Pressable
              accessibilityLabel="increase cart quantity"
              onPress={() => setQuantity(line.key, line.quantity + 1)}
              style={styles.quantityButton}
            >
              <Text style={styles.q}>+</Text>
            </Pressable>
            <Text style={styles.qValue}>{line.quantity}</Text>
            <Pressable
              accessibilityLabel="decrease cart quantity"
              onPress={() => setQuantity(line.key, line.quantity - 1)}
              style={styles.quantityMinusButton}
            >
              <Text style={styles.qMinus}>−</Text>
            </Pressable>
          </View>
          <Pressable
            accessibilityLabel="remove cart item"
            onPress={() => remove(line.key)}
            style={styles.deleteButton}
          >
            <Image
              source={catalogAssets.recycleBin}
              resizeMode="contain"
              style={styles.recycleBinIcon}
              testID="order-details-recycle-bin-icon"
            />
          </Pressable>
        </View>
      </View>
      <Pressable
        accessibilityLabel={
          entry
            ? rtl
              ? `عرض ${localizedItemName(entry.item, locale)}`
              : `View ${localizedItemName(entry.item, locale)}`
            : rtl
              ? 'عرض الصنف غير المنشور'
              : 'View unavailable item'
        }
        accessibilityRole="button"
        onPress={() => router.push(`/menu/items/${line.menuItemId}`)}
        style={styles.image}
        testID={`cart-line-image-${index}`}
      >
        {entry ? (
          <CatalogImage
            item={entry.item}
            fallbackIndex={index}
            style={styles.imageContent}
          />
        ) : (
          <Image
            source={catalogFallbackImage(index)}
            resizeMode="cover"
            style={styles.imageContent}
          />
        )}
      </Pressable>
    </View>
  );
}

function SummaryRow({
  label,
  value,
  rtl,
  muted = false,
  testID,
}: {
  label: string;
  value: string;
  rtl: boolean;
  muted?: boolean;
  testID?: string;
}) {
  return (
    <View
      testID={testID}
      style={[styles.summaryRow, !rtl && styles.englishPhysicalReverse]}
    >
      <View style={styles.summaryAmount}>
        <Image
          source={catalogAssets.currency}
          resizeMode="contain"
          style={styles.summaryCurrency}
        />
        <Text style={[styles.summaryValue, muted && styles.summaryMuted]}>
          {value}
        </Text>
      </View>
      <Text style={styles.summaryLabel}>{label}</Text>
    </View>
  );
}

const shadow = {
  shadowColor: '#18251E',
  shadowOffset: { width: 0, height: 4 },
  shadowOpacity: 0.28,
  shadowRadius: 7,
  elevation: 7,
} as const;

// Arabic copy stays RTL, while the reference artwork keeps these visual groups
// in a fixed physical order. Native Yoga inherits the app-wide RTL direction,
// so isolate the groups as LTR; web already renders physical LTR rows.
const fixedRow = Platform.select({
  web: { flexDirection: 'row' as const },
  default: { direction: 'ltr' as const, flexDirection: 'row' as const },
});
const fixedRowReverse = Platform.select({
  web: { flexDirection: 'row-reverse' as const },
  default: {
    direction: 'ltr' as const,
    flexDirection: 'row-reverse' as const,
  },
});
const CART_HORIZONTAL_INSET = 16;

const styles = StyleSheet.create({
  root: { flex: 1 },
  englishPhysicalReverse: { flexDirection: 'row-reverse' },
  englishPhysicalRow: { flexDirection: 'row' },
  header: {
    height: 94,
    paddingHorizontal: CART_HORIZONTAL_INSET,
    ...fixedRow,
    alignItems: 'center',
    gap: 4,
    zIndex: 80,
  },
  branchSelectorWrap: { marginLeft: '5%', zIndex: 90 },
  outletMenu: {
    position: 'absolute',
    top: 54,
    left: -20,
    width: 190,
    padding: 10,
    borderRadius: 22,
    backgroundColor: '#EAF2ED',
    zIndex: 100,
    ...shadow,
  },
  outletMenuEnglish: { left: undefined, right: 0 },
  outletOption: {
    minHeight: 44,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderColor: '#75A390',
    justifyContent: 'center',
  },
  outletOptionText: { color: '#FF624F', fontSize: 16, textAlign: 'center' },
  outletOptionSelected: { color: '#08764F' },
  outletMenuEmpty: { color: '#08764F', fontSize: 14, textAlign: 'center' },
  title: {
    flex: 1,
    minWidth: 0,
    color: '#08764F',
    fontSize: 27,
    textAlign: 'center',
  },
  backButton: {
    width: 48,
    height: 48,
    borderRadius: 24,
    backgroundColor: '#E7F0EB',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  back: { width: 37, height: 37 },
  backEnglish: { transform: [{ scaleX: -1 }] },
  content: {
    paddingHorizontal: CART_HORIZONTAL_INSET,
    paddingBottom: 30,
    gap: 14,
  },
  contentWithSummary: { paddingBottom: 300 },
  line: {
    height: 166,
    padding: 12,
    borderRadius: 28,
    backgroundColor: '#E4EEE8',
    ...fixedRow,
    gap: 12,
    ...shadow,
  },
  lineCopy: { flex: 1, minWidth: 0 },
  lineName: { color: '#FF6150', fontSize: 29.7, lineHeight: 34.1 },
  lineNameEnglish: { fontSize: 23.76, lineHeight: 27.28 },
  description: {
    flex: 1,
    color: '#08764F',
    fontSize: 14.3,
    lineHeight: 20.9,
  },
  image: {
    width: '41%',
    height: 142,
    borderRadius: 24,
    overflow: 'hidden',
  },
  imageContent: { width: '100%', height: '100%' },
  lineActions: {
    height: 51,
    ...fixedRow,
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 3,
  },
  pricePill: {
    width: 60,
    height: 53,
    paddingHorizontal: 5,
    borderRadius: 24,
    backgroundColor: '#EAF2ED',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  currency: { position: 'absolute', left: 3, top: 6, width: 23, height: 23 },
  priceText: {
    color: '#FF6150',
    fontSize: 25,
    lineHeight: 27,
    transform: [{ translateX: 10 }],
  },
  priceLabel: { color: '#08764F', fontSize: 12, lineHeight: 14 },
  quantity: {
    width: 80,
    height: 40.8,
    paddingHorizontal: 4,
    borderRadius: 17.6,
    backgroundColor: '#EAF2ED',
    ...fixedRow,
    alignItems: 'center',
    justifyContent: 'space-between',
    ...shadow,
  },
  englishCounterOrder: { flexDirection: 'row-reverse' },
  quantityButton: {
    width: 23.1,
    height: 23.1,
    borderRadius: 11.9,
    backgroundColor: '#08764F',
    alignItems: 'center',
    justifyContent: 'center',
  },
  quantityMinusButton: {
    width: 28,
    height: 33,
    alignItems: 'center',
    justifyContent: 'center',
  },
  q: { color: 'white', fontSize: 18.2, lineHeight: 19.6 },
  qMinus: { color: '#08764F', fontSize: 27, lineHeight: 29 },
  qValue: { color: '#08764F', fontSize: 24 },
  deleteButton: {
    width: 35.1,
    height: 35.1,
    borderRadius: 17.55,
    backgroundColor: '#EAF2ED',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  recycleBinIcon: { width: 29.5, height: 29.5 },
  summary: {
    position: 'absolute',
    left: 38,
    right: 38,
    bottom: 12,
    padding: 18,
    borderRadius: 32,
    backgroundColor: '#E4EEE8F8',
    gap: 8,
    ...shadow,
  },
  summaryRow: {
    height: 35,
    paddingHorizontal: 15,
    borderRadius: 18,
    backgroundColor: '#EAF2ED',
    ...fixedRow,
    alignItems: 'center',
    justifyContent: 'space-between',
    ...shadow,
  },
  summaryAmount: {
    ...fixedRow,
    alignItems: 'center',
    gap: 4,
  },
  summaryCurrency: { width: 23, height: 23 },
  summaryValue: { color: '#FF6150', fontSize: 20 },
  summaryMuted: { color: '#719385' },
  summaryLabel: { color: '#08764F', fontSize: 16 },
  couponRow: {
    height: 38,
    paddingHorizontal: 12,
    borderRadius: 19,
    backgroundColor: '#EAF2ED',
    ...fixedRowReverse,
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 8,
    ...shadow,
  },
  couponPill: {
    width: '51%',
    height: 32,
    paddingHorizontal: 35,
    borderRadius: 16,
    backgroundColor: '#E4EEE8',
    ...fixedRow,
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  couponChevronSlot: {
    position: 'absolute',
    left: 9,
    top: '50%',
    width: 22,
    height: 14,
    marginTop: -7,
    alignItems: 'center',
    justifyContent: 'center',
  },
  couponSelection: {
    flex: 1,
    minWidth: 0,
    color: '#FF6150',
    fontSize: 14,
    textAlign: 'center',
  },
  discountList: {
    maxHeight: 185,
    borderRadius: 22,
    backgroundColor: '#DCEAE2',
    ...shadow,
  },
  discountListContent: { padding: 6 },
  discountOption: {
    minHeight: 42,
    marginBottom: 5,
    paddingHorizontal: 12,
    borderRadius: 18,
    backgroundColor: '#EAF2ED',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  discountOptionSelected: { borderWidth: 2, borderColor: '#08764F' },
  discountOptionCopy: { flex: 1, minWidth: 0 },
  discountOptionText: { flex: 1, color: '#08764F', fontSize: 16 },
  discountDescription: { color: '#667D72', fontSize: 12, lineHeight: 15 },
  discountCheck: { color: '#FF6150', fontSize: 19 },
  discountState: {
    color: '#667D72',
    fontSize: 14,
    padding: 10,
    textAlign: 'center',
  },
  discountWarning: {
    color: '#8E453D',
    fontSize: 13,
    lineHeight: 18,
    textAlign: 'center',
    paddingHorizontal: 6,
  },
  checkout: {
    height: 44,
    borderRadius: 22,
    backgroundColor: '#FF6150',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  checkoutEnglish: { height: 52.8 },
  checkoutText: { color: 'white', fontSize: 24 },
  empty: {
    marginTop: 90,
    padding: 30,
    borderRadius: 30,
    backgroundColor: '#E4EEE8',
    alignItems: 'center',
    ...shadow,
  },
  emptyIcon: { width: 95, height: 95 },
  emptyTitle: { color: '#08764F', fontSize: 30 },
  browse: {
    marginTop: 20,
    paddingHorizontal: 28,
    minHeight: 57,
    borderRadius: 27,
    backgroundColor: '#08764F',
    justifyContent: 'center',
  },
  browseText: { color: 'white', fontSize: 21 },
});
