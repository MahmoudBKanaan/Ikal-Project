import { useQuery } from '@tanstack/react-query';
import { router, useLocalSearchParams } from 'expo-router';
import { type ReactNode, useMemo, useState } from 'react';
import {
  Image,
  Pressable,
  ScrollView,
  StyleSheet,
  type StyleProp,
  type TextStyle,
  useWindowDimensions,
  View,
} from 'react-native';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { useCartStore } from '@/features/cart/store';
import { cartKey } from '@/features/catalog/cart-actions';
import {
  activePrice,
  cartOutletId,
  isAvailable,
  localizedItemName,
} from '@/features/catalog/catalog-api';
import { catalogAssets } from '@/features/catalog/assets';
import { CatalogImage } from '@/features/catalog/CatalogImage';
import {
  CommerceBottomNav,
  CommerceStatus,
} from '@/features/catalog/CommerceChrome';
import { useCatalogContext } from '@/features/catalog/store';
import { useCatalog } from '@/features/catalog/use-catalog';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { FavoriteHeart } from '@/shared/ui/FavoriteHeart';
import { calculateItemOfferPrice, selectItemOffer } from './item-offers';
import { usePublicOffers } from './use-public-offers';
import { getItemCartCardBottom } from './item-cart-card-layout';
import { formatItemRatingCard, itemRatingQueryKey } from './item-rating';
import { loadRatings } from './commerce-api';

const GREEN = '#08764F';
const CORAL = '#FF6554';
const PALE = '#E5EFE8';
const CHIP = '#EAF2ED';
const YELLOW = '#FFD45B';

const label = (
  value: { nameAr?: string; nameEn?: string; displayName?: string },
  locale: 'ar' | 'en',
) =>
  (locale === 'ar' ? value.nameAr : value.nameEn) ||
  value.displayName ||
  (locale === 'ar' ? 'خيار' : 'Option');

export function ItemDetailScreen() {
  const { id, returnTo } = useLocalSearchParams<{
    id: string;
    returnTo?: string | string[];
  }>();
  const locale = getLocale();
  const rtl = locale === 'ar';
  const { height } = useWindowDimensions();
  const catalog = useCatalog();
  const offers = usePublicOffers();
  const ratings = useQuery({
    queryKey: itemRatingQueryKey(id, locale),
    queryFn: () => loadRatings(id ?? ''),
    enabled: Boolean(id),
    retry: false,
  });
  const outletId = useCatalogContext((state) => state.outletId);
  const favorites = useCatalogContext((state) => state.favorites);
  const toggleFavorite = useCatalogContext((state) => state.toggleFavorite);
  const add = useCartStore((state) => state.add);
  const setContext = useCartStore((state) => state.setContext);
  const setCouponCode = useCartStore((state) => state.setCouponCode);
  const cartLines = useCartStore((state) => state.lines);
  const [quantityDraft, setQuantityDraft] = useState<{
    key: string;
    quantity: number;
  }>();
  const [selected, setSelected] = useState<Record<string, string[]>>({});
  const [selectedModifiers, setSelectedModifiers] = useState<string[]>([]);
  const requestedReturnTo = Array.isArray(returnTo) ? returnTo[0] : returnTo;
  const configuredLineKey = useMemo(() => {
    const configuration = [
      ...Object.values(selected).flat(),
      ...selectedModifiers,
    ].sort();
    const baseKey = cartKey(id ?? '');
    return configuration.length
      ? `${baseKey}:${configuration.join(',')}`
      : baseKey;
  }, [id, selected, selectedModifiers]);
  const storedQuantity = cartLines.find(
    (line) => line.key === configuredLineKey,
  )?.quantity;
  const quantity =
    quantityDraft?.key === configuredLineKey
      ? quantityDraft.quantity
      : (storedQuantity ?? 1);
  const changeQuantity = (next: (current: number) => number) =>
    setQuantityDraft({ key: configuredLineKey, quantity: next(quantity) });
  const leaveItem = () => {
    if (requestedReturnTo === 'menu') {
      router.replace('/menu');
      return;
    }
    router.back();
  };

  const entry = useMemo(
    () => catalog.data?.items.find((value) => value.item.id === id),
    [catalog.data?.items, id],
  );
  const index = Math.max(
    0,
    catalog.data?.items.findIndex((value) => value.item.id === id) ?? 0,
  );

  if (!catalog.isLoading && !entry) {
    return (
      <ScreenBackground source={catalogAssets.menuBackground}>
        <View style={styles.center}>
          <Text accessibilityRole="alert" style={styles.error}>
            {rtl
              ? 'الصنف غير موجود في قائمة الخادم.'
              : 'This item is not in the server menu.'}
          </Text>
          <Pressable onPress={leaveItem} style={styles.backText}>
            <Text>{rtl ? 'رجوع' : 'Back'}</Text>
          </Pressable>
        </View>
      </ScreenBackground>
    );
  }

  const price = entry ? activePrice(entry, outletId) : undefined;
  const effectiveOutletId = entry ? cartOutletId(entry, outletId) : undefined;
  const available = entry ? isAvailable(entry, outletId) : false;
  const item = entry?.item;
  const detail = entry?.detail;
  const specifications = detail?.specifications ?? [];
  const modifierGroups = detail?.modifierGroups ?? [];
  const modifiers = detail?.modifiers ?? [];
  const requiredSpecificationsComplete = specifications
    .filter((spec) => spec.id)
    .every((spec) => {
      const count = selected[spec.id!]?.length ?? 0;
      const minimum = spec.minSelections ?? (spec.required ? 1 : 0);
      const maximum = spec.maxSelections ?? 1;
      return count >= minimum && count <= maximum;
    });
  const modifierGroupsComplete = modifierGroups.every((group) => {
    if (!group.id) return true;
    const minimum = group.minSelections ?? (group.required ? 1 : 0);
    if (minimum === 0) return true;
    return (
      modifiers.filter(
        (modifier) =>
          modifier.modifierGroupId === group.id &&
          modifier.id &&
          selectedModifiers.includes(modifier.id),
      ).length >= minimum
    );
  });
  const requiredComplete =
    requiredSpecificationsComplete && modifierGroupsComplete;
  const optionDelta = Object.values(selected)
    .flat()
    .reduce((sum, optionId) => {
      const delta = detail?.specificationOptions?.find(
        (option) => option.id === optionId,
      )?.priceDelta;
      return sum + Number(delta ?? 0);
    }, 0);
  const modifierDelta = selectedModifiers.reduce((sum, modifierId) => {
    const delta = modifiers.find(
      (modifier) => modifier.id === modifierId,
    )?.priceDelta;
    return sum + Number(delta ?? 0);
  }, 0);
  const unitPrice = price
    ? Number(price.price) + optionDelta + modifierDelta
    : null;
  const itemOffer =
    item?.id && price
      ? selectItemOffer(
          offers.data?.content ?? [],
          item.id,
          Number(price.price),
        )
      : undefined;
  const effectiveUnitPrice =
    unitPrice === null
      ? null
      : itemOffer
        ? calculateItemOfferPrice(itemOffer.offer, unitPrice)
        : unitPrice;
  const total =
    effectiveUnitPrice === null ? null : effectiveUnitPrice * quantity;

  const addToCart = () => {
    if (
      !entry?.item.id ||
      !price ||
      !effectiveOutletId ||
      !requiredComplete ||
      !available
    )
      return;
    const selections = Object.entries(selected)
      .filter(([, optionIds]) => optionIds.length > 0)
      .map(([specificationId, optionIds]) => ({
        specificationId,
        optionIds,
      }));
    setContext(effectiveOutletId, 'MOBILE_PICKUP');
    if (itemOffer) setCouponCode(itemOffer.offer.code);
    add({
      key: configuredLineKey,
      menuItemId: entry.item.id,
      quantity,
      selections,
      modifierIds: selectedModifiers,
    });
  };

  return (
    <ScreenBackground source={catalogAssets.menuBackground}>
      <View style={styles.root}>
        <CommerceStatus
          loading={catalog.isLoading}
          error={catalog.isError}
          onRetry={() => void catalog.refetch()}
        >
          <ScrollView
            bounces={false}
            showsVerticalScrollIndicator={false}
            contentContainerStyle={styles.content}
          >
            <View
              testID="item-detail-header"
              style={[styles.top, !rtl && styles.topEnglish]}
            >
              <Pressable
                accessibilityLabel={rtl ? 'السلة' : 'Cart'}
                accessibilityRole="button"
                onPress={() => router.push('/cart')}
                style={styles.headerButton}
              >
                <Image
                  source={catalogAssets.cart}
                  style={styles.cart}
                  resizeMode="contain"
                />
              </Pressable>
              <Image
                testID="item-detail-logo"
                source={rtl ? catalogAssets.logo : catalogAssets.logoEnglish}
                style={styles.logo}
                resizeMode="contain"
              />
              <Pressable
                accessibilityLabel={rtl ? 'رجوع' : 'Back'}
                accessibilityRole="button"
                onPress={leaveItem}
                style={styles.headerButton}
              >
                <Image
                  source={catalogAssets.back}
                  style={[styles.back, !rtl && styles.backEnglish]}
                  resizeMode="contain"
                  testID="item-detail-back-icon"
                />
              </Pressable>
            </View>

            <View testID="item-photo-container" style={styles.photoCard}>
              {item && (
                <CatalogImage
                  item={item}
                  fallbackIndex={index}
                  detail
                  style={styles.photo}
                />
              )}
              <Pressable
                testID="item-favorite-button"
                accessibilityRole="button"
                accessibilityLabel={rtl ? 'المفضلة' : 'Favorite'}
                accessibilityState={{
                  checked: Boolean(item?.id && favorites.includes(item.id)),
                }}
                onPress={() => item?.id && toggleFavorite(item.id)}
                style={[styles.heart, !rtl && styles.heartEnglish]}
              >
                <FavoriteHeart
                  selected={Boolean(item?.id && favorites.includes(item.id))}
                  size={36}
                />
              </Pressable>
            </View>

            <View
              style={[styles.summary, rtl && styles.rtlCardContainer]}
              testID="item-summary-card"
            >
              <CardTitle
                numberOfLines={1}
                rtl={rtl}
                style={styles.name}
                testID="item-name-title"
              >
                {item ? localizedItemName(item, locale) : ''}
              </CardTitle>
              {itemOffer ? (
                <View testID="item-offer-banner" style={styles.itemOfferBanner}>
                  <Text
                    style={[
                      styles.itemOfferTitle,
                      rtl ? styles.rtlInlineText : styles.ltrInlineText,
                    ]}
                  >
                    {(rtl
                      ? itemOffer.offer.titleAr
                      : itemOffer.offer.titleEn) ||
                      (rtl ? 'عرض خاص' : 'Special offer')}
                  </Text>
                  <View style={styles.itemOfferPrices}>
                    <Text
                      testID="item-offer-price"
                      style={styles.itemOfferPrice}
                    >
                      {itemOffer.offerPrice.toFixed(0)} {rtl ? 'ر.س' : 'SAR'}
                    </Text>
                    <Text
                      testID="item-regular-price"
                      style={styles.itemRegularPrice}
                    >
                      {itemOffer.regularPrice.toFixed(0)}
                    </Text>
                  </View>
                </View>
              ) : null}
              <View
                testID="item-description-row"
                style={[
                  styles.itemDescriptionRow,
                  rtl
                    ? styles.itemDescriptionRowArabic
                    : styles.itemDescriptionRowEnglish,
                ]}
              >
                <Text
                  numberOfLines={2}
                  testID="item-description"
                  style={[
                    styles.description,
                    rtl
                      ? styles.itemDescriptionArabic
                      : styles.itemDescriptionEnglish,
                  ]}
                >
                  {(rtl ? item?.descriptionAr : item?.descriptionEn) ||
                    item?.displayDescription ||
                    (rtl
                      ? 'لم ينشر الخادم وصفاً لهذا الصنف.'
                      : 'The server has not published an item description.')}
                </Text>
              </View>
              <View style={styles.facts}>
                <Fact
                  icon={catalogAssets.currency}
                  value={
                    itemOffer
                      ? itemOffer.offerPrice.toFixed(0)
                      : price
                        ? Number(price.price).toFixed(0)
                        : '—'
                  }
                  label={rtl ? 'السعر' : 'Price'}
                />
                <Fact
                  icon={catalogAssets.item.rating}
                  value={formatItemRatingCard(ratings.data)}
                  label={rtl ? 'التقييم' : 'Rating'}
                  testID="item-rating-card"
                  onPress={() =>
                    item?.id && router.push(`/menu/items/${item.id}/reviews`)
                  }
                />
                <Fact
                  icon={catalogAssets.item.clock}
                  value={String(item?.estimatedPrepMinutes ?? '—')}
                  label={rtl ? 'التجهيز' : 'Prep'}
                />
                <Fact
                  icon={catalogAssets.item.calories}
                  value={String(item?.caloriesKcal ?? '—')}
                  label={rtl ? 'السعرات' : 'Calories'}
                />
                <AvailabilityFact available={available} rtl={rtl} />
              </View>
            </View>

            <View
              style={[styles.customize, rtl && styles.rtlCardContainer]}
              testID="item-customize-card"
            >
              <CardTitle
                rtl={rtl}
                style={styles.sectionTitle}
                testID="item-customize-title"
              >
                {rtl ? 'تخصيص:' : 'Customize:'}
              </CardTitle>
              <View style={styles.groupsRow} testID="item-customization-groups">
                {specifications.map((spec) => (
                  <View
                    key={spec.id}
                    style={[styles.groupCard, rtl && styles.rtlCardContainer]}
                    testID={`item-specification-card-${spec.id}`}
                  >
                    <CardTitle
                      rtl={rtl}
                      style={styles.groupTitle}
                      testID={`item-specification-title-${spec.id}`}
                    >
                      {label(spec, locale)}
                      {spec.required ? ':' : ''}
                    </CardTitle>
                    <View style={styles.groupOptions}>
                      {(detail?.specificationOptions ?? [])
                        .filter((option) => option.specificationId === spec.id)
                        .map((option) => {
                          const active = Boolean(
                            spec.id &&
                            option.id &&
                            selected[spec.id]?.includes(option.id),
                          );
                          return (
                            <Pressable
                              key={option.id}
                              accessibilityRole="button"
                              accessibilityState={{ selected: active }}
                              onPress={() =>
                                spec.id &&
                                option.id &&
                                setSelected((value) => {
                                  const current = value[spec.id!] ?? [];
                                  const maximum = spec.maxSelections ?? 1;
                                  const next = current.includes(option.id!)
                                    ? current.filter((id) => id !== option.id)
                                    : maximum === 1
                                      ? [option.id!]
                                      : current.length < maximum
                                        ? [...current, option.id!]
                                        : current;
                                  return { ...value, [spec.id!]: next };
                                })
                              }
                              style={[
                                styles.option,
                                styles.groupOption,
                                active && styles.optionSelected,
                              ]}
                              testID={`item-specification-option-${option.id}`}
                            >
                              <Text numberOfLines={1} style={styles.optionText}>
                                {label(option, locale)}
                              </Text>
                              {Number(option.priceDelta ?? 0) !== 0 ? (
                                <Text style={styles.modifierOptionPrice}>
                                  +{option.priceDelta}
                                </Text>
                              ) : null}
                            </Pressable>
                          );
                        })}
                    </View>
                  </View>
                ))}
                {modifierGroups.map((group) => {
                  if (!group.id) return null;
                  const groupModifiers = modifiers.filter(
                    (modifier) => modifier.modifierGroupId === group.id,
                  );
                  const selectedInGroup = groupModifiers
                    .filter(
                      (modifier) =>
                        modifier.id && selectedModifiers.includes(modifier.id),
                    )
                    .map((modifier) => modifier.id!);
                  const minimum =
                    group.minSelections ?? (group.required ? 1 : 0);
                  const maximum = Math.max(
                    minimum,
                    group.maxSelections ?? groupModifiers.length,
                  );
                  return (
                    <View
                      key={group.id}
                      style={[styles.groupCard, rtl && styles.rtlCardContainer]}
                      testID={`item-modifier-group-${group.id}`}
                    >
                      <CardTitle
                        rtl={rtl}
                        style={styles.groupTitle}
                        testID={`item-modifier-group-title-${group.id}`}
                      >
                        {label(group, locale)}
                        {group.required ? ':' : ''}
                      </CardTitle>
                      <View style={styles.groupOptions}>
                        {groupModifiers.map((modifier) => {
                          if (!modifier.id) return null;
                          const active = selectedInGroup.includes(modifier.id);
                          return (
                            <Pressable
                              key={modifier.id}
                              accessibilityLabel={label(modifier, locale)}
                              accessibilityRole="button"
                              accessibilityState={{ selected: active }}
                              onPress={() =>
                                setSelectedModifiers((value) => {
                                  const otherGroups = value.filter(
                                    (idValue) =>
                                      !groupModifiers.some(
                                        (candidate) => candidate.id === idValue,
                                      ),
                                  );
                                  if (active) {
                                    return selectedInGroup.length > minimum
                                      ? [
                                          ...otherGroups,
                                          ...selectedInGroup.filter(
                                            (idValue) =>
                                              idValue !== modifier.id,
                                          ),
                                        ]
                                      : value;
                                  }
                                  if (maximum === 1) {
                                    return [...otherGroups, modifier.id!];
                                  }
                                  if (selectedInGroup.length >= maximum)
                                    return value;
                                  return [
                                    ...otherGroups,
                                    ...selectedInGroup,
                                    modifier.id!,
                                  ];
                                })
                              }
                              style={[
                                styles.option,
                                styles.groupOption,
                                active && styles.optionSelected,
                              ]}
                              testID={`item-modifier-option-${modifier.id}`}
                            >
                              <Text numberOfLines={1} style={styles.optionText}>
                                {label(modifier, locale)}
                              </Text>
                              {Number(modifier.priceDelta ?? 0) !== 0 ? (
                                <Text style={styles.modifierOptionPrice}>
                                  +{modifier.priceDelta}
                                </Text>
                              ) : null}
                            </Pressable>
                          );
                        })}
                      </View>
                    </View>
                  );
                })}
              </View>
              {!specifications.length && !modifierGroups.length && (
                <Text style={styles.integration}>
                  {rtl
                    ? 'لم ينشر الخادم خيارات تخصيص لهذا الصنف.'
                    : 'No customization options were published for this item.'}
                </Text>
              )}
            </View>
          </ScrollView>
        </CommerceStatus>

        <View
          testID="item-cart-card"
          style={[
            styles.addBar,
            !rtl && styles.addBarEnglish,
            { bottom: getItemCartCardBottom(height) },
          ]}
        >
          <View style={styles.addPriceWrap}>
            <Image
              source={catalogAssets.currency}
              style={styles.addCurrency}
              resizeMode="contain"
            />
            <Text testID="item-cart-total" style={styles.addPrice}>
              {total === null ? '—' : total.toFixed(0)}
            </Text>
          </View>
          <View
            testID="item-quantity-counter"
            style={[styles.quantity, !rtl && styles.englishCounterOrder]}
          >
            <Pressable
              accessibilityLabel="increase item quantity"
              hitSlop={8}
              onPress={() => changeQuantity((value) => value + 1)}
            >
              <Text style={styles.qButton}>+</Text>
            </Pressable>
            <Text testID="item-cart-quantity" style={styles.qValue}>
              {quantity}
            </Text>
            <Pressable
              accessibilityLabel="decrease item quantity"
              hitSlop={8}
              onPress={() => changeQuantity((value) => Math.max(1, value - 1))}
            >
              <Text style={styles.qButton}>−</Text>
            </Pressable>
          </View>
          <Pressable
            testID="add-item-to-cart"
            accessibilityRole="button"
            accessibilityState={{ disabled: !available || !requiredComplete }}
            disabled={!available || !requiredComplete}
            onPress={addToCart}
            style={styles.addAction}
          >
            <Text
              numberOfLines={1}
              style={[
                styles.addText,
                (!available || !requiredComplete) && styles.disabled,
              ]}
            >
              {storedQuantity
                ? rtl
                  ? 'حدّث السلة'
                  : 'Update cart'
                : rtl
                  ? 'أضف للسلة'
                  : 'Add to cart'}
            </Text>
          </Pressable>
        </View>
        <CommerceBottomNav active="menu" />
      </View>
    </ScreenBackground>
  );
}

function CardTitle({
  children,
  numberOfLines,
  rtl,
  style,
  testID,
}: {
  children: ReactNode;
  numberOfLines?: number;
  rtl: boolean;
  style: StyleProp<TextStyle>;
  testID: string;
}) {
  return (
    <View
      style={[
        styles.cardTitleRow,
        rtl ? styles.cardTitleRowArabic : styles.cardTitleRowEnglish,
      ]}
      testID={`${testID}-row`}
    >
      <Text
        numberOfLines={numberOfLines}
        style={[style, rtl ? styles.cardTitleArabic : styles.cardTitleEnglish]}
        testID={testID}
      >
        {children}
      </Text>
    </View>
  );
}

function Fact({
  icon,
  value,
  label: factLabel,
  onPress,
  testID,
}: {
  icon: number;
  value: string;
  label: string;
  onPress?: () => void;
  testID?: string;
}) {
  return (
    <Pressable
      accessibilityRole={onPress ? 'button' : undefined}
      onPress={onPress}
      style={styles.fact}
      testID={testID}
    >
      <View style={styles.factPrimary}>
        <Image source={icon} style={styles.factIcon} resizeMode="contain" />
        <Text
          numberOfLines={1}
          style={styles.factValue}
          testID={testID ? `${testID}-value` : undefined}
        >
          {value}
        </Text>
      </View>
      <Text numberOfLines={1} style={styles.factLabel}>
        {factLabel}
      </Text>
    </Pressable>
  );
}

function AvailabilityFact({
  available,
  rtl,
}: {
  available: boolean;
  rtl: boolean;
}) {
  const label = available
    ? rtl
      ? 'متوفر'
      : 'Available'
    : rtl
      ? 'غير متاح'
      : 'Unavailable';
  return (
    <View
      accessibilityLabel={label}
      accessibilityRole="image"
      style={styles.fact}
      testID="item-availability-card"
    >
      {available ? (
        <Image
          source={catalogAssets.item.available}
          style={styles.availabilityIcon}
          testID="item-availability-check-icon"
        />
      ) : (
        <View
          style={[styles.availabilityIcon, styles.unavailableIcon]}
          testID="item-availability-x-icon"
        >
          <View
            style={[
              styles.unavailableIconBar,
              styles.unavailableIconBarForward,
            ]}
          />
          <View
            style={[
              styles.unavailableIconBar,
              styles.unavailableIconBarBackward,
            ]}
          />
        </View>
      )}
      <Text numberOfLines={1} style={styles.factLabel}>
        {label}
      </Text>
    </View>
  );
}

const shadow = {
  shadowColor: '#18251E',
  shadowOffset: { width: 0, height: 4 },
  shadowOpacity: 0.28,
  shadowRadius: 6,
  elevation: 7,
} as const;

const styles = StyleSheet.create({
  root: { flex: 1 },
  content: { paddingHorizontal: 18, paddingBottom: 178 },
  top: {
    height: 92,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 1,
  },
  topEnglish: { flexDirection: 'row-reverse' },
  headerButton: {
    width: 58,
    height: 58,
    alignItems: 'center',
    justifyContent: 'center',
  },
  back: { width: 55, height: 55 },
  backEnglish: { transform: [{ scaleX: -1 }] },
  logo: { width: 145, height: 82 },
  cart: { width: 58, height: 58 },
  photoCard: {
    width: '100%',
    aspectRatio: 1,
    borderRadius: 31,
    overflow: 'hidden',
    backgroundColor: PALE,
    ...shadow,
  },
  photo: { width: '100%', height: '100%' },
  heart: {
    position: 'absolute',
    top: 13,
    left: 13,
    width: 52,
    height: 52,
    borderRadius: 26,
    backgroundColor: CHIP,
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  heartEnglish: { left: undefined, right: 13 },
  summary: {
    marginTop: 14,
    paddingHorizontal: 13,
    paddingTop: 14,
    paddingBottom: 13,
    borderRadius: 31,
    backgroundColor: PALE,
    ...shadow,
  },
  itemOfferBanner: {
    marginTop: 10,
    paddingHorizontal: 14,
    paddingVertical: 9,
    borderRadius: 18,
    backgroundColor: '#FFF0EC',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 10,
  },
  itemOfferTitle: { flex: 1, color: CORAL, fontSize: 19, lineHeight: 24 },
  itemOfferPrices: {
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
  },
  itemOfferPrice: { color: CORAL, fontSize: 21, lineHeight: 26 },
  itemRegularPrice: {
    color: '#75827B',
    fontSize: 15,
    textDecorationLine: 'line-through',
  },
  name: { color: CORAL, fontSize: 30, lineHeight: 39 },
  description: {
    color: GREEN,
    fontSize: 16,
    lineHeight: 25,
  },
  itemDescriptionRow: {
    direction: 'ltr',
    flexDirection: 'row',
    width: '100%',
  },
  itemDescriptionRowArabic: { justifyContent: 'flex-end' },
  itemDescriptionRowEnglish: { justifyContent: 'flex-start' },
  itemDescriptionArabic: {
    maxWidth: '100%',
    textAlign: 'right',
    writingDirection: 'rtl',
  },
  rtlCardContainer: { direction: 'rtl', alignItems: 'stretch' },
  itemDescriptionEnglish: {
    width: '100%',
    textAlign: 'left',
    writingDirection: 'ltr',
  },
  rtlInlineText: { textAlign: 'right', writingDirection: 'rtl' },
  ltrInlineText: { textAlign: 'left', writingDirection: 'ltr' },
  cardTitleRow: {
    width: '100%',
    direction: 'ltr',
    flexDirection: 'row',
  },
  cardTitleRowArabic: { justifyContent: 'flex-end' },
  cardTitleRowEnglish: { justifyContent: 'flex-start' },
  cardTitleArabic: {
    width: '100%',
    alignSelf: 'flex-end',
    textAlign: 'right',
    writingDirection: 'rtl',
  },
  cardTitleEnglish: {
    width: '100%',
    alignSelf: 'flex-start',
    textAlign: 'left',
    writingDirection: 'ltr',
  },
  rtlCompactCardTitle: {
    textAlign: 'right',
    writingDirection: 'rtl',
  },
  facts: {
    marginTop: 10,
    flexDirection: 'row',
    direction: 'ltr',
    justifyContent: 'space-between',
    gap: 6,
  },
  fact: {
    flex: 1,
    minWidth: 0,
    height: 61,
    paddingHorizontal: 3,
    borderRadius: 22,
    backgroundColor: CHIP,
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  factPrimary: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 2,
  },
  factIcon: { width: 23, height: 23 },
  availabilityIcon: { width: 29, height: 29 },
  unavailableIcon: {
    borderRadius: 15,
    backgroundColor: '#D73535',
    alignItems: 'center',
    justifyContent: 'center',
  },
  unavailableIconBar: {
    position: 'absolute',
    width: 16,
    height: 2.5,
    borderRadius: 2,
    backgroundColor: '#FFFFFF',
  },
  unavailableIconBarForward: { transform: [{ rotate: '45deg' }] },
  unavailableIconBarBackward: { transform: [{ rotate: '-45deg' }] },
  factValue: { color: CORAL, fontSize: 17, lineHeight: 23 },
  factLabel: { color: GREEN, fontSize: 10, lineHeight: 15 },
  customize: {
    marginTop: 14,
    padding: 14,
    borderRadius: 31,
    backgroundColor: PALE,
    ...shadow,
  },
  sectionTitle: {
    color: CORAL,
    fontSize: 25,
    lineHeight: 32,
  },
  groupsRow: {
    width: '100%',
    flexDirection: 'column',
    alignItems: 'stretch',
    gap: 10,
  },
  groupCard: {
    width: '100%',
    flexGrow: 0,
    maxWidth: '100%',
    marginTop: 8,
    padding: 10,
    borderRadius: 24,
    backgroundColor: CHIP,
    ...shadow,
  },
  groupTitle: {
    color: CORAL,
    fontSize: 18,
    lineHeight: 24,
  },
  groupOptions: {
    width: '100%',
    flexDirection: 'column',
    alignItems: 'stretch',
    gap: 7,
    marginTop: 6,
  },
  option: {
    flexGrow: 1,
    minWidth: 48,
    minHeight: 39,
    paddingHorizontal: 8,
    borderRadius: 20,
    backgroundColor: CHIP,
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  groupOption: {
    width: '100%',
    flexGrow: 0,
    alignSelf: 'stretch',
  },
  optionSelected: { backgroundColor: YELLOW },
  optionText: { color: GREEN, fontSize: 14 },
  integration: { color: GREEN, fontSize: 15, textAlign: 'center', padding: 16 },
  modifierOptionPrice: {
    color: CORAL,
    fontSize: 12,
    lineHeight: 17,
    textAlign: 'center',
  },
  addBar: {
    position: 'absolute',
    left: 21,
    right: 21,
    height: 84,
    borderRadius: 39,
    backgroundColor: GREEN,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    paddingHorizontal: 14,
    gap: 10,
    ...shadow,
  },
  addBarEnglish: { flexDirection: 'row-reverse' },
  addPriceWrap: { flexDirection: 'row', alignItems: 'center', gap: 3 },
  addCurrency: { width: 27, height: 27, tintColor: '#F4F6E9' },
  addPrice: { color: YELLOW, fontSize: 26, lineHeight: 32 },
  quantity: {
    minWidth: 103,
    height: 47,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-around',
    borderRadius: 20,
    backgroundColor: CHIP,
    paddingHorizontal: 8,
  },
  englishCounterOrder: { flexDirection: 'row-reverse' },
  qButton: { color: GREEN, fontSize: 29, lineHeight: 34 },
  qValue: { color: GREEN, fontSize: 25, lineHeight: 31 },
  addAction: { flex: 1, alignItems: 'center', justifyContent: 'center' },
  addText: { color: '#F8F8EC', fontSize: 25, lineHeight: 34 },
  disabled: { opacity: 0.45 },
  center: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    padding: 30,
  },
  error: { color: '#B32727', fontSize: 20, textAlign: 'center' },
  backText: {
    marginTop: 20,
    padding: 15,
    backgroundColor: PALE,
    borderRadius: 20,
  },
});
