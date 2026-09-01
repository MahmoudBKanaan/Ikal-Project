import { useQuery } from '@tanstack/react-query';
import { router } from 'expo-router';
import { Image as ExpoImage } from 'expo-image';
import { Image, Pressable, ScrollView, StyleSheet, View } from 'react-native';
import Svg, { Circle, Path } from 'react-native-svg';
import { catalogAssets } from '@/features/catalog/assets';
import { cartKey } from '@/features/catalog/cart-actions';
import { CatalogImage } from '@/features/catalog/CatalogImage';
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
import { singleOfferMenuItemId } from './offer-targets';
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
  const walletBalance = loyalty?.walletBalance;
  const walletDisplay =
    walletBalance !== undefined
      ? formatWalletBalance(
          walletBalance,
          loyalty?.walletCurrency ?? 'SAR',
          rtl,
        )
      : undefined;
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
                      {walletBalance !== undefined ? (
                        <View
                          style={[
                            styles.walletCard,
                            !rtl && styles.walletCardEnglish,
                          ]}
                          testID="loyalty-wallet-card"
                        >
                          <View
                            style={styles.walletIconContainer}
                            testID="loyalty-wallet-icon"
                          >
                            <WalletIcon />
                          </View>
                          <View
                            style={[
                              styles.walletCopy,
                              rtl && styles.walletCopyRtl,
                            ]}
                          >
                            <Text
                              style={[
                                styles.walletLabel,
                                rtl ? styles.rtlText : styles.ltrText,
                              ]}
                              testID="loyalty-wallet-label"
                            >
                              {rtl ? 'رصيد المحفظة' : 'Wallet balance'}
                            </Text>
                            <View
                              accessibilityLabel={`${walletDisplay?.amount} ${walletDisplay?.currency}`}
                              style={[
                                styles.walletBalanceRow,
                                rtl && styles.walletBalanceRowRtl,
                              ]}
                              testID="loyalty-wallet-value"
                            >
                              {rtl ? (
                                <>
                                  <Text style={styles.walletBalance}>
                                    {walletDisplay?.amount}
                                  </Text>
                                  <Text style={styles.walletCurrency}>
                                    {walletDisplay?.currency}
                                  </Text>
                                </>
                              ) : (
                                <>
                                  <Text style={styles.walletCurrency}>
                                    {walletDisplay?.currency}
                                  </Text>
                                  <Text style={styles.walletBalance}>
                                    {walletDisplay?.amount}
                                  </Text>
                                </>
                              )}
                            </View>
                            <Text
                              style={[
                                styles.walletSupporting,
                                rtl ? styles.rtlText : styles.ltrText,
                              ]}
                            >
                              {rtl ? 'متاح للاستخدام' : 'Available to use'}
                            </Text>
                          </View>
                        </View>
                      ) : null}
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
                {rewards.data.offers?.content.map((offer, index) => {
                  const targetItemId = singleOfferMenuItemId(offer);
                  const targetEntry = catalog.data?.items.find(
                    (candidate) => candidate.item.id === targetItemId,
                  );
                  return (
                    <View
                      key={offer.id}
                      testID={`offer-row-${offer.id}`}
                      style={[styles.offer, rtl && styles.offerRtl]}
                    >
                      <Pressable
                        accessibilityRole="button"
                        accessibilityLabel={
                          targetItemId
                            ? rtl
                              ? 'فتح صفحة الصنف'
                              : 'Open item page'
                            : undefined
                        }
                        disabled={!targetItemId}
                        onPress={() => {
                          if (!targetItemId) return;
                          router.push(`/menu/items/${targetItemId}`);
                        }}
                        style={[
                          styles.offerImage,
                          !rtl && styles.offerImageEnglish,
                        ]}
                        testID={`offer-image-button-${offer.id}`}
                      >
                        {targetEntry ? (
                          <CatalogImage
                            item={targetEntry.item}
                            fallbackIndex={index}
                            style={styles.offerImageMedia}
                            testID={`offer-image-${offer.id}`}
                          />
                        ) : (
                          <ExpoImage
                            source={catalogAssets.rewards.defaultOffer}
                            recyclingKey={`offer:${offer.id}:default`}
                            cachePolicy="memory-disk"
                            contentFit="cover"
                            transition={0}
                            style={styles.offerImageMedia}
                            testID={`offer-image-${offer.id}`}
                          />
                        )}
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
                              <OfferDiscountTag
                                offer={offer}
                                entry={targetEntry}
                                outletId={outletId}
                                rtl={rtl}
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
                                  rtl
                                    ? styles.arabicOfferPrice
                                    : styles.ltrText,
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
                              entry={targetEntry}
                              outletId={outletId}
                              rtl={rtl}
                            />
                          ) : null}
                        </View>
                      </View>
                    </View>
                  );
                })}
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

function WalletIcon() {
  return (
    <Svg accessibilityElementsHidden height={42} viewBox="0 0 48 48" width={42}>
      <Path
        d="M8.5 13.5A5.5 5.5 0 0 1 14 8h21.5a4 4 0 0 1 4 4v4H13a4.5 4.5 0 0 0-4.5 4.5v-7Z"
        fill="#CDE9DD"
      />
      <Path
        d="M8.5 20.5A4.5 4.5 0 0 1 13 16h26.5v23A4.5 4.5 0 0 1 35 43H13a4.5 4.5 0 0 1-4.5-4.5v-18Z"
        fill="#FFF4EA"
      />
      <Path d="M39.5 24.5h-8a5.5 5.5 0 0 0 0 11h8v-11Z" fill="#FF8A73" />
      <Circle cx={32} cy={30} fill="#08764F" r={1.8} />
    </Svg>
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
  const targetItemId = singleOfferMenuItemId(offer);
  const key = targetItemId ? cartKey(targetItemId) : '';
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
    targetItemId && entry && price && effectiveOutletId && available,
  );

  const change = (nextQuantity: number) => {
    if (!enabled || !targetItemId || !effectiveOutletId) return;
    const next = Math.max(0, Math.min(99, nextQuantity));
    setContext(effectiveOutletId, 'MOBILE_PICKUP');
    if (quantity === 0 && next > 0) {
      add({
        key,
        menuItemId: targetItemId,
        quantity: next,
        selections: [],
      });
    } else {
      setQuantity(key, next);
    }
    if (next > 0) setCouponCode(offer.code);
    else if (couponCode === offer.code) setCouponCode(undefined);
  };

  if (!targetItemId) {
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

function OfferDiscountTag({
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
  const detail = offerDiscountTagDetail(offer, entry, outletId, rtl);
  if (!detail) return null;

  return (
    <View
      accessibilityLabel={`${detail.label} ${detail.value}`}
      style={styles.benefitIcon}
      testID={`offer-discount-tag-${offer.id}`}
    >
      <View pointerEvents="none" style={styles.discountTagGlow} />
      <View pointerEvents="none" style={styles.discountTagSpark} />
      <Text style={styles.discountTagLabel}>{detail.label}</Text>
      <Text
        numberOfLines={1}
        style={[
          styles.discountTagValue,
          detail.crossedOut && styles.discountTagPreviousValue,
        ]}
        testID={`offer-discount-tag-value-${offer.id}`}
      >
        {detail.value}
      </Text>
    </View>
  );
}

function offerDiscountTagDetail(
  offer: PublicOffer,
  entry?: CatalogItem,
  outletId?: string,
  rtl = false,
) {
  if (offer.discountType === 'FIXED_ITEM_PRICE') {
    const originalPrice = entry ? activePrice(entry, outletId)?.price : null;
    const value = formatCompactOfferValue(originalPrice);
    return value
      ? { value, label: rtl ? 'كان' : 'WAS', crossedOut: true }
      : null;
  }
  if (offer.discountType === 'PERCENTAGE') {
    const percentage = formatCompactOfferValue(offer.discountValue);
    return percentage
      ? {
          value: `${percentage}${rtl ? '٪' : '%'}`,
          label: rtl ? 'خصم' : 'OFF',
          crossedOut: false,
        }
      : null;
  }
  const value = formatCompactOfferValue(offer.discountValue);
  return value
    ? { value, label: rtl ? 'وفّر' : 'SAVE', crossedOut: false }
    : null;
}

function formatCompactOfferValue(value?: string | number | null) {
  if (value == null || value === '') return null;
  const numeric = Number(value);
  if (!Number.isFinite(numeric)) return null;
  return new Intl.NumberFormat('en-US', {
    maximumFractionDigits: 2,
    useGrouping: false,
  }).format(numeric);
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

function formatWalletBalance(value: string, currency: string, rtl: boolean) {
  const amount = Number(value);
  const formatted = new Intl.NumberFormat(rtl ? 'ar-SA' : 'en-SA', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(Number.isFinite(amount) ? amount : 0);
  const currencyLabel = currency === 'SAR' && rtl ? 'ر.س.' : currency;
  return { amount: formatted, currency: currencyLabel };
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
  walletCard: {
    minHeight: 108,
    marginTop: 13,
    paddingHorizontal: 17,
    paddingVertical: 14,
    borderRadius: 28,
    backgroundColor: '#EAF2ED',
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    gap: 15,
    ...shadow,
  },
  walletCardEnglish: { flexDirection: 'row-reverse' },
  walletIconContainer: {
    width: 68,
    height: 68,
    borderRadius: 24,
    backgroundColor: '#08764F',
    alignItems: 'center',
    justifyContent: 'center',
  },
  walletCopy: { flex: 1, minWidth: 0, alignItems: 'stretch' },
  walletCopyRtl: { alignItems: 'stretch' },
  walletLabel: { color: '#FF6554', fontSize: 18, lineHeight: 24 },
  walletBalanceRow: {
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'baseline',
    gap: 12,
  },
  walletBalanceRowRtl: { justifyContent: 'flex-end' },
  walletBalance: {
    color: '#08764F',
    fontSize: 32,
    lineHeight: 39,
    fontWeight: '700',
  },
  walletCurrency: {
    color: '#08764F',
    fontSize: 19,
    lineHeight: 26,
    fontWeight: '600',
  },
  walletSupporting: { color: '#667D72', fontSize: 13, lineHeight: 18 },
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
    top: -22,
    right: -8,
    width: 50.4,
    height: 36,
    paddingTop: 3,
    paddingBottom: 3.5,
    paddingHorizontal: 5.4,
    borderWidth: 0,
    borderRadius: 11.7,
    backgroundColor: '#EAC478',
    alignItems: 'center',
    justifyContent: 'center',
    transform: [{ translateX: 18 }, { translateY: -3.6 }, { rotate: '-4deg' }],
    shadowColor: '#7A5000',
    shadowOffset: { width: 0, height: 8 },
    shadowOpacity: 0.3,
    shadowRadius: 12,
    elevation: 12,
    overflow: 'hidden',
  },
  discountTagGlow: {
    position: 'absolute',
    top: -15,
    right: -9,
    width: 34,
    height: 34,
    borderRadius: 17,
    backgroundColor: '#FFF4EA52',
  },
  discountTagSpark: {
    position: 'absolute',
    top: 5,
    right: 6,
    width: 3,
    height: 3,
    borderRadius: 2,
    backgroundColor: '#FFF9EF',
  },
  discountTagLabel: {
    color: '#542018',
    fontSize: 8.25,
    lineHeight: 9.9,
    fontWeight: '800',
    letterSpacing: 0.8,
    textAlign: 'center',
  },
  discountTagValue: {
    maxWidth: 41.4,
    color: '#351410',
    fontSize: 15.4,
    lineHeight: 18.7,
    fontWeight: '800',
    textAlign: 'center',
  },
  discountTagPreviousValue: {
    color: '#4A1B15',
    textDecorationLine: 'line-through',
    textDecorationColor: '#FFF4EA',
    textDecorationStyle: 'solid',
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
