import { useQuery } from '@tanstack/react-query';
import { router } from 'expo-router';
import { Image as ExpoImage } from 'expo-image';
import { Image, Pressable, ScrollView, StyleSheet, View } from 'react-native';
import { catalogAssets, catalogFallbackImage } from '@/features/catalog/assets';
import { cartKey } from '@/features/catalog/cart-actions';
import {
  activePrice,
  cartOutletId as resolveCartOutletId,
  isAvailable,
  type CatalogItem,
} from '@/features/catalog/catalog-api';
import { CommerceBottomNav } from '@/features/catalog/CommerceChrome';
import { useCatalogContext } from '@/features/catalog/store';
import { useCatalog } from '@/features/catalog/use-catalog';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { loadSession } from '@/shared/auth/session-store';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import {
  loadLoyalty,
  loadPublicOffers,
  type PublicOffer,
} from './commerce-api';
import { GuestSignInCard } from './GuestSignInCard';
import { useCartStore } from '@/features/cart/store';

async function loadRewardsPageData() {
  const signedIn = Boolean(await loadSession());
  const [loyalty, offers] = await Promise.allSettled([
    signedIn ? loadLoyalty() : Promise.resolve(undefined),
    loadPublicOffers(),
  ]);
  return {
    signedIn,
    loyalty: loyalty.status === 'fulfilled' ? loyalty.value : undefined,
    offers: offers.status === 'fulfilled' ? offers.value : undefined,
    loyaltyFailed: loyalty.status === 'rejected',
    offersFailed: offers.status === 'rejected',
  };
}

function displayOfferTitle(offer: PublicOffer, rtl: boolean) {
  const title =
    (rtl ? offer.titleAr : offer.titleEn) || offer.title || offer.id;
  return rtl ? title : title.replace(/\s+offer[.!?]?$/i, '').trimEnd();
}

export function RewardsScreen() {
  const locale = getLocale();
  const rtl = locale === 'ar';
  const catalog = useCatalog();
  const outletId = useCatalogContext((state) => state.outletId);
  const rewards = useQuery({
    queryKey: ['mobile', 'customer', 'rewards-page'],
    queryFn: loadRewardsPageData,
    retry: false,
  });
  const loyalty = rewards.data?.loyalty;
  const points = loyalty?.availablePoints ?? loyalty?.pointsBalance;
  const number = new Intl.NumberFormat(rtl ? 'ar-SA' : 'en-SA');
  return (
    <ScreenBackground source={catalogAssets.rewardsBackground} mirror={rtl}>
      <View testID="rewards-root" style={[styles.root, rtl && styles.rtlPage]}>
        <ScrollView
          bounces={false}
          contentContainerStyle={[styles.page, rtl && styles.rtlPage]}
        >
          <View
            style={[styles.header, !rtl && styles.headerLtr]}
            testID="rewards-header"
          >
            <Pressable
              accessibilityRole="button"
              accessibilityLabel={rtl ? 'فتح السلة' : 'Open cart'}
              onPress={() => router.push('/cart')}
            >
              <Image source={catalogAssets.cart} style={styles.cart} />
            </Pressable>
            <Text style={[styles.title, rtl && styles.rtlText]}>
              {rtl ? 'ولاء وعروض' : 'Loyalty & offers'}
            </Text>
            <Pressable
              accessibilityRole="button"
              accessibilityLabel={rtl ? 'رجوع' : 'Back'}
              onPress={() => router.replace('/menu')}
              testID="rewards-return"
            >
              <Image
                source={catalogAssets.back}
                style={[styles.back, !rtl && styles.backLtr]}
                testID="rewards-back-icon"
              />
            </Pressable>
          </View>
          {rewards.isLoading ? (
            <Unavailable
              loading
              rtl={rtl}
              text={rtl ? 'جارٍ التحقق من حسابك…' : 'Checking your account…'}
            />
          ) : null}
          {rewards.data && !rewards.data.signedIn ? (
            <GuestSignInCard rtl={rtl} />
          ) : null}
          {rewards.isError ? (
            <Unavailable
              loading={false}
              rtl={rtl}
              text={
                rtl
                  ? 'تعذر تحميل بيانات حسابك من الخادم.'
                  : 'Your account data could not be loaded from the backend.'
              }
            />
          ) : null}
          {rewards.data ? (
            <>
              {rewards.data.signedIn ? (
                <View style={styles.loyaltyPanel}>
                  <View
                    style={[
                      styles.sectionTitleRow,
                      rtl && styles.sectionTitleRowRtl,
                    ]}
                    testID="loyalty-title-row"
                  >
                    <Text
                      style={[
                        styles.sectionTitle,
                        rtl ? styles.rtlText : styles.ltrText,
                      ]}
                      testID="loyalty-title"
                    >
                      {rtl ? 'برنامج ولاء:' : 'Loyalty program'}
                    </Text>
                  </View>
                  {points !== undefined ? (
                    <>
                      <View
                        style={[
                          styles.pointsCard,
                          !rtl && styles.pointsCardEnglish,
                        ]}
                        testID="loyalty-points-card"
                      >
                        <Pressable
                          accessibilityLabel={
                            rtl
                              ? 'عرض سياسة برنامج الولاء'
                              : 'View loyalty program policy'
                          }
                          accessibilityRole="button"
                          hitSlop={8}
                          onPress={() =>
                            router.push('/legal?type=LOYALTY_PROGRAM')
                          }
                          style={styles.loyaltyInfoButton}
                          testID="loyalty-policy-link"
                        >
                          <Image
                            source={catalogAssets.rewards.program}
                            style={styles.loyaltyIcon}
                            testID="loyalty-information-icon"
                          />
                        </Pressable>
                        <View
                          style={[
                            styles.pointsCopy,
                            rtl && styles.rtlPointsCopy,
                          ]}
                        >
                          <Text
                            style={[
                              styles.pointsLabel,
                              rtl ? styles.rtlCenteredText : styles.ltrText,
                            ]}
                            testID="loyalty-points-label"
                          >
                            {rtl ? 'نقاطك الحالية' : 'Current points'}
                          </Text>
                          <Text
                            style={[
                              styles.points,
                              rtl ? styles.rtlCenteredText : styles.ltrText,
                            ]}
                            testID="loyalty-points-value"
                          >
                            {number.format(points)}
                          </Text>
                          {loyalty?.tierName ? (
                            <Text
                              style={[
                                styles.tier,
                                rtl ? styles.rtlCenteredText : styles.ltrText,
                              ]}
                              testID="loyalty-tier"
                            >
                              {(rtl
                                ? loyalty.tierNameAr
                                : loyalty.tierNameEn) || loyalty.tierName}
                            </Text>
                          ) : null}
                        </View>
                        <Image
                          source={catalogAssets.rewards.points}
                          style={[styles.loyaltyIcon, styles.loyaltyPointsIcon]}
                          testID="loyalty-points-icon"
                        />
                      </View>
                    </>
                  ) : (
                    <Unavailable
                      loading={false}
                      rtl={rtl}
                      text={
                        rtl
                          ? 'تعذر تحميل رصيد الولاء. تحقق من الاتصال ثم أعد المحاولة.'
                          : 'The loyalty balance could not be loaded. Check your connection and try again.'
                      }
                      onRetry={() => rewards.refetch()}
                    />
                  )}
                </View>
              ) : null}
              <View testID="offers-panel" style={styles.offersPanel}>
                {rewards.data.offers?.content.map((offer, index) => (
                  <View
                    key={offer.id}
                    testID={`offer-row-${offer.id}`}
                    style={[styles.offer, rtl && styles.offerRtl]}
                  >
                    <Pressable
                      accessibilityRole="button"
                      accessibilityLabel={
                        offer.menuItemId
                          ? rtl
                            ? 'فتح صفحة الصنف'
                            : 'Open item page'
                          : undefined
                      }
                      disabled={!offer.menuItemId}
                      onPress={() => {
                        if (!offer.menuItemId) return;
                        router.push(`/menu/items/${offer.menuItemId}`);
                      }}
                      style={[
                        styles.offerImage,
                        !rtl && styles.offerImageEnglish,
                      ]}
                      testID={`offer-image-button-${offer.id}`}
                    >
                      <ExpoImage
                        source={
                          offer.imageUrl
                            ? {
                                uri: offer.imageUrl,
                                cacheKey: `offer:${offer.id}:${offer.imageUrl}`,
                              }
                            : catalogFallbackImage(index, 640)
                        }
                        recyclingKey={`offer:${offer.id}`}
                        cachePolicy="memory-disk"
                        contentFit="cover"
                        transition={0}
                        style={styles.offerImageMedia}
                        testID={`offer-image-${offer.id}`}
                      />
                    </Pressable>
                    <View style={styles.offerCopy}>
                      <Text
                        style={[
                          styles.offerTitle,
                          rtl ? styles.rtlText : styles.ltrText,
                          rtl && styles.rtlCardText,
                          !rtl && styles.englishOfferTitle,
                        ]}
                        testID={`offer-title-${offer.id}`}
                      >
                        {displayOfferTitle(offer, rtl)}
                      </Text>
                      <Text
                        numberOfLines={rtl ? undefined : 2}
                        ellipsizeMode="tail"
                        style={[
                          styles.offerDescription,
                          rtl ? styles.rtlText : styles.ltrText,
                          rtl && styles.rtlCardText,
                          !rtl && styles.englishOfferDescription,
                        ]}
                        testID={`offer-description-${offer.id}`}
                      >
                        {(rtl ? offer.descriptionAr : offer.descriptionEn) ||
                          offer.description ||
                          '—'}
                      </Text>
                      {offer.endsAt ? (
                        <Text
                          style={[
                            styles.validity,
                            rtl ? styles.rtlText : styles.ltrText,
                            rtl && styles.rtlCardText,
                          ]}
                        >
                          {rtl
                            ? `متاح حتى ${formatOfferDate(offer.endsAt, rtl)}`
                            : `Available until ${formatOfferDate(offer.endsAt, rtl)}`}
                        </Text>
                      ) : null}
                      <View style={styles.offerSpacer} />
                      <View
                        style={[
                          styles.offerActions,
                          !rtl && styles.offerActionsEnglish,
                        ]}
                        testID={`offer-actions-${offer.id}`}
                      >
                        {offer.discountType && offer.discountValue ? (
                          <View
                            style={[
                              styles.benefitBadge,
                              rtl
                                ? styles.arabicBenefitBadge
                                : styles.englishBenefitBadge,
                            ]}
                            testID={`offer-price-card-${offer.id}`}
                          >
                            <Image
                              source={catalogAssets.rewards.discount}
                              style={[
                                styles.benefitIcon,
                                rtl
                                  ? styles.arabicBenefitIcon
                                  : styles.englishBenefitIcon,
                              ]}
                              resizeMode="contain"
                              testID={`offer-discount-tag-${offer.id}`}
                            />
                            {offer.discountType !== 'PERCENTAGE' ? (
                              <Image
                                source={catalogAssets.sar}
                                style={[
                                  styles.offerCurrencyIcon,
                                  !rtl && styles.englishOfferCurrencyIcon,
                                ]}
                                resizeMode="contain"
                                testID={`offer-currency-${offer.id}`}
                              />
                            ) : null}
                            <Text
                              numberOfLines={1}
                              style={[
                                styles.offerPrice,
                                rtl ? styles.arabicOfferPrice : styles.ltrText,
                              ]}
                              testID={`offer-price-${offer.id}`}
                            >
                              {rtl
                                ? formatArabicOfferValue(
                                    offer.discountType,
                                    offer.discountValue,
                                  )
                                : formatEnglishOfferValue(
                                    offer.discountType,
                                    offer.discountValue,
                                  )}
                            </Text>
                          </View>
                        ) : null}
                        {offer.discountType ? (
                          <OfferCounter
                            offer={offer}
                            entry={catalog.data?.items.find(
                              (candidate) =>
                                candidate.item.id === offer.menuItemId,
                            )}
                            outletId={outletId}
                            rtl={rtl}
                          />
                        ) : null}
                      </View>
                    </View>
                  </View>
                ))}
                {rewards.data.offersFailed ? (
                  <Unavailable
                    loading={false}
                    rtl={rtl}
                    text={
                      rtl
                        ? 'تعذر تحميل العروض المنشورة. تحقق من الاتصال ثم أعد المحاولة.'
                        : 'Published offers could not be loaded. Check your connection and try again.'
                    }
                    onRetry={() => rewards.refetch()}
                  />
                ) : null}
                {rewards.data.offers && !rewards.data.offers.content.length ? (
                  <Text
                    style={[
                      styles.empty,
                      rtl ? styles.rtlText : styles.ltrText,
                      rtl && styles.rtlCardText,
                    ]}
                  >
                    {rtl
                      ? 'لا توجد عروض منشورة حالياً.'
                      : 'No offers are currently published.'}
                  </Text>
                ) : null}
              </View>
            </>
          ) : null}
        </ScrollView>
        <CommerceBottomNav active="offers" />
      </View>
    </ScreenBackground>
  );
}

function OfferCounter({
  offer,
  entry,
  outletId,
  rtl,
}: {
  offer: PublicOffer;
  entry?: CatalogItem;
  outletId?: string;
  rtl: boolean;
}) {
  const key = offer.menuItemId ? cartKey(offer.menuItemId) : '';
  const price = entry ? activePrice(entry, outletId) : undefined;
  const effectiveOutletId = entry
    ? resolveCartOutletId(entry, outletId)
    : undefined;
  const available = entry ? isAvailable(entry, outletId) : false;
  const cartOutletId = useCartStore((state) => state.outletId);
  const storedQuantity = useCartStore(
    (state) => state.lines.find((line) => line.key === key)?.quantity ?? 0,
  );
  const quantity =
    cartOutletId && effectiveOutletId && cartOutletId !== effectiveOutletId
      ? 0
      : storedQuantity;
  const add = useCartStore((state) => state.add);
  const setQuantity = useCartStore((state) => state.setQuantity);
  const setContext = useCartStore((state) => state.setContext);
  const couponCode = useCartStore((state) => state.couponCode);
  const setCouponCode = useCartStore((state) => state.setCouponCode);
  const enabled = Boolean(
    offer.menuItemId && entry && price && effectiveOutletId && available,
  );

  const change = (nextQuantity: number) => {
    if (!enabled || !offer.menuItemId || !effectiveOutletId) return;
    const next = Math.max(0, Math.min(99, nextQuantity));
    setContext(effectiveOutletId, 'MOBILE_PICKUP');
    if (quantity === 0 && next > 0) {
      add({
        key,
        menuItemId: offer.menuItemId,
        quantity: next,
        selections: [],
      });
    } else {
      setQuantity(key, next);
    }
    if (next > 0) setCouponCode(offer.code);
    else if (couponCode === offer.code) setCouponCode(undefined);
  };

  if (!offer.menuItemId) {
    return (
      <Pressable
        accessibilityRole="button"
        accessibilityLabel={rtl ? 'استخدام العرض' : 'Use offer'}
        onPress={() => {
          setCouponCode(offer.code);
          router.push('/cart');
        }}
        style={styles.offerControl}
        testID={`apply-offer-${offer.id}`}
      >
        <Text style={styles.genericOfferAction}>
          {rtl ? 'استخدام' : 'Apply'}
        </Text>
      </Pressable>
    );
  }

  return (
    <View
      style={[styles.offerControl, !rtl && styles.englishCounterOrder]}
      testID={`offer-counter-${offer.id}`}
    >
      <Pressable
        accessibilityRole="button"
        accessibilityLabel={rtl ? 'إضافة صنف العرض' : 'Add offered item'}
        accessibilityState={{ disabled: !enabled || quantity >= 99 }}
        disabled={!enabled || quantity >= 99}
        onPress={() => change(quantity + 1)}
        style={[
          styles.offerPlus,
          (!enabled || quantity >= 99) && styles.disabled,
        ]}
        testID={`apply-offer-${offer.id}`}
      >
        <Text
          style={styles.offerPlusText}
          testID={`offer-plus-symbol-${offer.id}`}
        >
          +
        </Text>
      </Pressable>
      <Text style={styles.offerQuantity} testID={`offer-quantity-${offer.id}`}>
        {quantity}
      </Text>
      <Pressable
        accessibilityRole="button"
        accessibilityLabel={rtl ? 'إزالة صنف العرض' : 'Remove offered item'}
        accessibilityState={{ disabled: !enabled || quantity === 0 }}
        disabled={!enabled || quantity === 0}
        onPress={() => change(quantity - 1)}
        style={styles.offerMinusButton}
        testID={`remove-offer-${offer.id}`}
      >
        <Text
          style={styles.offerMinus}
          testID={`offer-minus-symbol-${offer.id}`}
        >
          −
        </Text>
      </Pressable>
    </View>
  );
}

function formatOfferDate(value: string, rtl: boolean) {
  return new Intl.DateTimeFormat(rtl ? 'ar-SA' : 'en-SA', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  }).format(new Date(value));
}

function formatEnglishOfferValue(type: string, rawValue: string | number) {
  const value = String(rawValue).replace(/\.0+$/, '');
  return type === 'PERCENTAGE' ? `${value}%` : value;
}

function formatArabicOfferValue(type: string, rawValue: string | number) {
  const value = String(rawValue).replace(/\.0+$/, '');
  return type === 'PERCENTAGE' ? `${value}٪` : value;
}

function Unavailable({
  loading,
  text,
  rtl,
  onRetry,
}: {
  loading: boolean;
  text: string;
  rtl: boolean;
  onRetry?: () => void;
}) {
  return (
    <View style={[styles.unavailable, rtl && styles.rtlPage]}>
      <Image source={catalogAssets.rewards.discount} style={styles.discount} />
      <Text
        accessibilityRole="alert"
        style={[
          styles.unavailableText,
          rtl && styles.rtlText,
          rtl && styles.rtlCardText,
        ]}
      >
        {loading ? (rtl ? 'جارٍ التحميل…' : 'Loading…') : text}
      </Text>
      {onRetry ? (
        <Pressable
          accessibilityRole="button"
          onPress={onRetry}
          style={styles.retry}
        >
          <Text
            style={[styles.retryText, rtl ? styles.rtlText : styles.ltrText]}
          >
            {rtl ? 'إعادة المحاولة' : 'Try again'}
          </Text>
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
const styles = StyleSheet.create({
  root: { flex: 1 },
  rtlPage: { direction: 'rtl' },
  rtlText: { textAlign: 'right', writingDirection: 'rtl' },
  rtlCenteredText: {
    width: '100%',
    textAlign: 'center',
    writingDirection: 'rtl',
    alignSelf: 'stretch',
  },
  ltrText: { textAlign: 'left', writingDirection: 'ltr' },
  // Give Arabic copy the full card width so textAlign resolves against the
  // physical right edge even inside offer rows that use a fixed LTR layout.
  rtlCardText: { width: '100%', maxWidth: '100%', alignSelf: 'stretch' },
  page: { paddingHorizontal: 16, paddingBottom: 108 },
  header: {
    height: 94,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  headerLtr: { flexDirection: 'row-reverse' },
  cart: { width: 58, height: 58 },
  title: { color: '#08764F', fontSize: 29 },
  back: { width: 52, height: 52 },
  backLtr: { transform: [{ scaleX: -1 }] },
  loyaltyPanel: {
    padding: 17,
    borderRadius: 31,
    backgroundColor: '#E4EEE8',
    ...shadow,
  },
  sectionTitle: {
    color: '#08764F',
    fontSize: 26,
    marginBottom: 10,
  },
  sectionTitleRow: {
    width: '100%',
    flexDirection: 'row',
    direction: 'ltr',
    justifyContent: 'flex-start',
  },
  sectionTitleRowRtl: { justifyContent: 'flex-end' },
  pointsCard: {
    minHeight: 116,
    paddingHorizontal: 13,
    paddingVertical: 9,
    borderRadius: 28,
    backgroundColor: '#EAF2ED',
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'space-around',
    ...shadow,
  },
  pointsCardEnglish: { flexDirection: 'row-reverse' },
  loyaltyIcon: { width: 79, height: 79, resizeMode: 'contain' },
  loyaltyPointsIcon: { width: 90.85, height: 90.85 },
  loyaltyInfoButton: {
    width: 79,
    height: 79,
    alignItems: 'center',
    justifyContent: 'center',
  },
  pointsCopy: { flex: 1, alignItems: 'center' },
  rtlPointsCopy: { alignItems: 'stretch' },
  pointsLabel: { color: '#FF6554', fontSize: 20 },
  points: { color: '#FF6554', fontSize: 47, lineHeight: 52 },
  tier: { color: '#08764F', fontSize: 16 },
  offersPanel: {
    marginTop: 17,
  },
  offer: {
    marginBottom: 16,
    padding: 13,
    borderRadius: 28,
    backgroundColor: '#E4EEE8',
    flexDirection: 'row',
    alignItems: 'flex-end',
    gap: 12,
    ...shadow,
  },
  offerRtl: { flexDirection: 'row-reverse', direction: 'ltr' },
  offerCopy: { flex: 1, minWidth: 0 },
  offerTitle: { color: '#FF6554', fontSize: 29, lineHeight: 38 },
  englishOfferTitle: { fontSize: 19.8, lineHeight: 29 },
  offerDescription: {
    color: '#08764F',
    fontSize: 15,
    lineHeight: 23,
    marginTop: 5,
  },
  englishOfferDescription: {
    height: 46,
    textAlignVertical: 'top',
    overflow: 'hidden',
  },
  offerSpacer: { flex: 1, minHeight: 6 },
  validity: { color: '#08764F', fontSize: 12, marginTop: 6 },
  offerActions: {
    minHeight: 88,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'flex-end',
    justifyContent: 'space-between',
    gap: 7,
    paddingTop: 8,
  },
  offerActionsEnglish: {
    minHeight: 69,
    flexDirection: 'row-reverse',
  },
  benefitBadge: {
    width: 84,
    height: 54.6,
    borderRadius: 34,
    backgroundColor: '#EAF2ED',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  arabicBenefitBadge: {
    flexDirection: 'row',
    direction: 'ltr',
    gap: 3,
  },
  englishBenefitBadge: {
    flexDirection: 'row-reverse',
    direction: 'ltr',
    gap: 3,
  },
  benefitIcon: {
    position: 'absolute',
    top: -26.3,
    right: -6.3,
    width: 34.4,
    height: 34.4,
    transform: [{ translateX: 10.32 }, { translateY: 6.88 }],
  },
  englishBenefitIcon: {
    transform: [{ translateX: 3.44 }, { translateY: 6.88 }],
  },
  arabicBenefitIcon: {
    top: -33.7,
    right: -7,
    width: 40.8,
    height: 40.8,
    transform: [{ translateX: 12.24 }, { translateY: 8.16 }],
  },
  offerPrice: {
    maxWidth: 68,
    color: '#FF6554',
    fontSize: 25,
    lineHeight: 30,
    textAlign: 'center',
  },
  arabicOfferPrice: {
    maxWidth: 46,
    color: '#FF6554',
    fontSize: 31,
    lineHeight: 36,
    textAlign: 'center',
    writingDirection: 'rtl',
  },
  offerCurrencyIcon: { width: 27, height: 27 },
  englishOfferCurrencyIcon: { width: 21.6, height: 21.6 },
  offerControl: {
    flex: 1,
    minWidth: 84.8,
    maxWidth: 100.8,
    height: 35.84,
    paddingHorizontal: 4.8,
    borderRadius: 14.08,
    backgroundColor: '#EAF2ED',
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'space-between',
    ...shadow,
  },
  englishCounterOrder: { flexDirection: 'row-reverse' },
  offerPlus: {
    width: 28.16,
    height: 28.16,
    borderRadius: 14.08,
    backgroundColor: '#08764F',
    alignItems: 'center',
    justifyContent: 'center',
  },
  offerPlusText: { color: '#FFFFFF', fontSize: 24.96, lineHeight: 27.52 },
  offerQuantity: { color: '#08764F', fontSize: 25.6, lineHeight: 30.4 },
  offerMinus: { color: '#08764F', fontSize: 20.48, lineHeight: 24.32 },
  offerMinusButton: {
    width: 28.16,
    height: 28.16,
    alignItems: 'center',
    justifyContent: 'center',
  },
  genericOfferAction: {
    flex: 1,
    color: '#08764F',
    fontSize: 18,
    textAlign: 'center',
  },
  disabled: { opacity: 0.4 },
  offerImage: {
    width: '43%',
    aspectRatio: 1,
    alignSelf: 'flex-end',
    borderRadius: 25,
    overflow: 'hidden',
  },
  offerImageEnglish: { alignSelf: 'center' },
  offerImageMedia: {
    width: '100%',
    height: '100%',
    borderRadius: 25,
  },
  unavailable: {
    minHeight: 150,
    padding: 18,
    borderRadius: 29,
    backgroundColor: '#EAF2ED',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  discount: { width: 75, height: 75 },
  unavailableText: {
    color: '#8E453D',
    fontSize: 17,
    lineHeight: 24,
    textAlign: 'center',
  },
  retry: {
    marginTop: 14,
    borderRadius: 18,
    backgroundColor: '#08764F',
    paddingHorizontal: 20,
    paddingVertical: 10,
  },
  retryText: { color: '#FFFFFF', fontSize: 16 },
  empty: { color: '#08764F', fontSize: 18, textAlign: 'center', padding: 25 },
});
