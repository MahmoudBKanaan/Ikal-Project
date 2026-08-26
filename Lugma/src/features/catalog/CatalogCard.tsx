import { router } from 'expo-router';
import { memo, useEffect, useState } from 'react';
import { Image, Pressable, StyleSheet, View } from 'react-native';
import Animated, {
  cancelAnimation,
  Easing,
  useAnimatedStyle,
  useSharedValue,
  withRepeat,
  withTiming,
} from 'react-native-reanimated';
import { AppText as Text } from '@/shared/ui/AppText';
import { FavoriteHeart } from '@/shared/ui/FavoriteHeart';
import { getLocale } from '@/shared/i18n';
import { useCartStore } from '@/features/cart/store';
import type { ItemOfferPricing } from '@/features/commerce/item-offers';
import { useShallow } from 'zustand/react/shallow';
import {
  activePrice,
  cartOutletId,
  isAvailable,
  localizedItemName,
  type CatalogItem,
} from './catalog-api';
import { catalogAssets } from './assets';
import { CatalogImage } from './CatalogImage';
import { cartKey } from './cart-actions';
import { useCatalogContext } from './store';

const TITLE_LOOP_GAP = 32;
const TITLE_SCROLL_SPEED = 38;

export function getTitleMarqueeRange(cycleWidth: number, rtl: boolean) {
  return rtl ? { start: 0, end: -cycleWidth } : { start: -cycleWidth, end: 0 };
}

export function getTitleMarqueeDuration(cycleWidth: number) {
  return Math.max(5_000, Math.round((cycleWidth / TITLE_SCROLL_SPEED) * 1_000));
}

export function getTitleAvailableWidth(
  viewportWidth: number,
  large: boolean,
  compact: boolean,
) {
  const horizontalPadding = compact ? 3 : large ? 5 : 7;
  return Math.max(0, viewportWidth - horizontalPadding * 2);
}

type LoopingItemTitleProps = {
  id: string;
  title: string;
  large: boolean;
  compact: boolean;
  rtl: boolean;
  animate: boolean;
  titleScale: number;
};

function staticTitleStyle({
  large,
  compact,
  rtl,
  titleScale,
}: Pick<LoopingItemTitleProps, 'large' | 'compact' | 'rtl' | 'titleScale'>) {
  return [
    styles.name,
    large && styles.largeName,
    compact && styles.compactName,
    titleScale !== 1 && {
      fontSize: (compact ? 23.4 : large ? 25 : 18) * titleScale,
      lineHeight: (compact ? 28.8 : large ? 32 : 24) * titleScale,
    },
    { writingDirection: rtl ? ('rtl' as const) : ('ltr' as const) },
  ];
}

function StaticItemTitle(
  props: LoopingItemTitleProps & {
    onViewportWidth(width: number): void;
    onTextWidth(width: number): void;
  },
) {
  const { id, title, large, compact } = props;
  const titleStyle = staticTitleStyle(props);
  return (
    <View
      accessible
      accessibilityLabel={title}
      onLayout={(event) =>
        props.onViewportWidth(event.nativeEvent.layout.width)
      }
      style={[
        styles.nameViewport,
        large && styles.largeNameViewport,
        compact && styles.compactNameViewport,
      ]}
      testID={`catalog-title-${id}`}
    >
      <Text
        accessible={false}
        pointerEvents="none"
        numberOfLines={1}
        onTextLayout={(event) =>
          props.onTextWidth(Math.ceil(event.nativeEvent.lines[0]?.width ?? 0))
        }
        style={[titleStyle, styles.nameMeasure]}
        testID={`catalog-title-measure-${id}`}
      >
        {title}
      </Text>
      <Text
        accessible={false}
        ellipsizeMode="tail"
        numberOfLines={1}
        style={titleStyle}
        testID={`catalog-title-static-${id}`}
      >
        {title}
      </Text>
    </View>
  );
}

function AnimatedItemTitle({
  id,
  title,
  large,
  compact,
  rtl,
  titleScale,
  viewportWidth,
  textWidth,
  onViewportWidth,
  onTextWidth,
}: LoopingItemTitleProps & {
  viewportWidth: number;
  textWidth: number;
  onViewportWidth(width: number): void;
  onTextWidth(width: number): void;
}) {
  const offset = useSharedValue(0);
  const availableWidth = getTitleAvailableWidth(viewportWidth, large, compact);
  const overflowing = viewportWidth > 0 && textWidth > availableWidth + 1;
  const marqueeEnabled = overflowing;
  const marqueeMovesRightToLeft = compact ? !rtl : rtl;
  const cycleWidth = textWidth + TITLE_LOOP_GAP;
  const animatedStyle = useAnimatedStyle(() => ({
    transform: [{ translateX: offset.value }],
  }));

  useEffect(() => {
    cancelAnimation(offset);
    const { start, end } = getTitleMarqueeRange(
      cycleWidth,
      marqueeMovesRightToLeft,
    );
    // Reanimated SharedValue mutation is the library's animation API.
    // eslint-disable-next-line react-hooks/immutability
    offset.value = start;
    if (!marqueeEnabled) return;
    offset.value = withRepeat(
      withTiming(end, {
        duration: getTitleMarqueeDuration(cycleWidth),
        easing: Easing.linear,
      }),
      -1,
      false,
    );
    return () => cancelAnimation(offset);
  }, [cycleWidth, marqueeEnabled, marqueeMovesRightToLeft, offset]);

  const titleStyle = [
    styles.name,
    large && styles.largeName,
    compact && styles.compactName,
    titleScale !== 1 && {
      fontSize: (compact ? 23.4 : large ? 25 : 18) * titleScale,
      lineHeight: (compact ? 28.8 : large ? 32 : 24) * titleScale,
    },
    { writingDirection: rtl ? ('rtl' as const) : ('ltr' as const) },
  ];
  return (
    <View
      accessible
      accessibilityLabel={title}
      accessibilityHint={
        marqueeEnabled
          ? marqueeMovesRightToLeft
            ? 'Scrolls continuously from right to left'
            : 'Scrolls continuously from left to right'
          : undefined
      }
      onLayout={(event) => onViewportWidth(event.nativeEvent.layout.width)}
      style={[
        styles.nameViewport,
        large && styles.largeNameViewport,
        compact && styles.compactNameViewport,
      ]}
      testID={`catalog-title-${id}`}
    >
      <Text
        accessible={false}
        pointerEvents="none"
        numberOfLines={1}
        onTextLayout={(event) =>
          onTextWidth(Math.ceil(event.nativeEvent.lines[0]?.width ?? 0))
        }
        style={[titleStyle, styles.nameMeasure]}
        testID={`catalog-title-measure-${id}`}
      >
        {title}
      </Text>
      {marqueeEnabled ? (
        <Animated.View
          testID={`catalog-title-track-${id}`}
          style={[styles.nameTrack, animatedStyle]}
        >
          <Text accessible={false} numberOfLines={1} style={titleStyle}>
            {title}
          </Text>
          <View style={{ width: TITLE_LOOP_GAP }} />
          <Text accessible={false} numberOfLines={1} style={titleStyle}>
            {title}
          </Text>
        </Animated.View>
      ) : (
        <Text
          accessible={false}
          ellipsizeMode="tail"
          numberOfLines={1}
          style={titleStyle}
          testID={`catalog-title-static-${id}`}
        >
          {title}
        </Text>
      )}
    </View>
  );
}

function LoopingItemTitle(props: LoopingItemTitleProps) {
  const [viewportWidth, setViewportWidth] = useState(0);
  const [textWidth, setTextWidth] = useState(0);
  return props.animate ? (
    <AnimatedItemTitle
      {...props}
      viewportWidth={viewportWidth}
      textWidth={textWidth}
      onViewportWidth={setViewportWidth}
      onTextWidth={setTextWidth}
    />
  ) : (
    <StaticItemTitle
      {...props}
      onViewportWidth={setViewportWidth}
      onTextWidth={setTextWidth}
    />
  );
}

export const CatalogCard = memo(function CatalogCard({
  entry,
  index,
  large = false,
  compact = false,
  animateTitle = false,
  titleScale = 1,
  controlButtonScale = 1,
  compactTitleScale = 1,
  reducedElevation = false,
  itemOffer,
}: {
  entry: CatalogItem;
  index: number;
  large?: boolean;
  compact?: boolean;
  animateTitle?: boolean;
  titleScale?: number;
  controlButtonScale?: number;
  compactTitleScale?: number;
  reducedElevation?: boolean;
  itemOffer?: ItemOfferPricing;
}) {
  const locale = getLocale();
  const id = entry.item.id ?? '';
  const outletId = useCatalogContext((state) => state.outletId);
  const favorite = useCatalogContext((state) => state.favorites.includes(id));
  const toggleFavorite = useCatalogContext((state) => state.toggleFavorite);
  const quantity = useCartStore((state) => state.quantitiesByItemId[id] ?? 0);
  const { add, setQuantity, setContext, setCouponCode } = useCartStore(
    useShallow((state) => ({
      add: state.add,
      setQuantity: state.setQuantity,
      setContext: state.setContext,
      setCouponCode: state.setCouponCode,
    })),
  );
  const price = activePrice(entry, outletId);
  const effectiveOutletId = cartOutletId(entry, outletId);
  const available = isAvailable(entry, outletId);
  const key = cartKey(id);
  const rtl = locale === 'ar';
  const change = (next: number) => {
    if (!id || !available || !price || !effectiveOutletId) return;
    setContext(effectiveOutletId, 'MOBILE_PICKUP');
    if (itemOffer && next > 0) setCouponCode(itemOffer.offer.code);
    if (quantity === 0 && next > 0)
      add({ key, menuItemId: id, quantity: next, selections: [] });
    else setQuantity(key, next);
  };
  return (
    <Pressable
      accessibilityRole="button"
      onPress={() => router.push(`/menu/items/${id}`)}
      style={[
        styles.card,
        large && styles.large,
        compact && styles.compact,
        reducedElevation && styles.reducedElevation,
      ]}
      testID={`catalog-card-${id}`}
    >
      <CatalogImage
        testID={`catalog-image-${id}`}
        item={entry.item}
        fallbackIndex={index}
        compact={compact}
        style={[
          styles.image,
          large && styles.largeImage,
          compact && styles.compactImage,
        ]}
      />
      {!compact && (
        <Pressable
          accessibilityLabel={
            favorite
              ? locale === 'ar'
                ? 'إزالة من المفضلة'
                : 'Remove from favorites'
              : locale === 'ar'
                ? 'إضافة إلى المفضلة'
                : 'Add to favorites'
          }
          accessibilityRole="button"
          accessibilityState={{ checked: favorite }}
          onPress={() => toggleFavorite(id)}
          style={[styles.heart, rtl ? styles.heartRtl : styles.heartLtr]}
          testID={`favorite-toggle-${id}`}
        >
          <FavoriteHeart
            selected={favorite}
            size={25}
            testID={`favorite-heart-${id}`}
          />
        </Pressable>
      )}
      {itemOffer && !compact ? (
        <View
          testID={`catalog-offer-badge-${id}`}
          style={[
            styles.offerBadge,
            rtl ? styles.offerBadgeRtl : styles.offerBadgeLtr,
          ]}
        >
          <Text style={styles.offerBadgeText}>{rtl ? 'عرض' : 'OFFER'}</Text>
        </View>
      ) : null}
      <LoopingItemTitle
        id={id}
        title={localizedItemName(entry.item, locale)}
        large={large}
        compact={compact}
        rtl={locale === 'ar'}
        animate={animateTitle}
        titleScale={compact ? compactTitleScale : titleScale}
      />
      <View
        testID={`catalog-meta-${id}`}
        style={[
          styles.meta,
          large && styles.largeMeta,
          compact && styles.compactMeta,
        ]}
      >
        <View style={styles.calories}>
          <Image
            source={catalogAssets.calorie}
            style={[styles.calorieIcon, compact && styles.compactCalorieIcon]}
          />
          <Text style={[styles.calorieText, compact && styles.compactMetaText]}>
            {entry.item.caloriesKcal ?? '—'}
          </Text>
        </View>
        <View testID={`catalog-price-${id}`} style={styles.priceGroup}>
          <Image
            source={catalogAssets.sar}
            resizeMode="contain"
            style={[styles.sarIcon, compact && styles.compactSarIcon]}
          />
          <Text style={[styles.price, compact && styles.compactPrice]}>
            {itemOffer
              ? itemOffer.offerPrice.toFixed(0)
              : price
                ? Number(price.price).toFixed(0)
                : '—'}
          </Text>
          {itemOffer ? (
            <Text
              testID={`catalog-regular-price-${id}`}
              style={styles.regularPrice}
            >
              {itemOffer.regularPrice.toFixed(0)}
            </Text>
          ) : null}
        </View>
      </View>
      <View
        testID={`catalog-controls-${id}`}
        style={[
          styles.controls,
          compact && styles.compactControls,
          reducedElevation && styles.reducedElevation,
          !rtl && styles.englishCounterOrder,
        ]}
      >
        <Pressable
          accessibilityLabel="increase"
          accessibilityRole="button"
          disabled={!available}
          onPress={() => change(quantity + 1)}
          style={[
            styles.control,
            compact && styles.compactControl,
            controlButtonScale !== 1 && {
              transform: [{ scale: controlButtonScale }],
            },
          ]}
        >
          <Text
            style={[styles.controlText, compact && styles.compactControlText]}
          >
            +
          </Text>
        </Pressable>
        <Text
          testID={`quantity-${id}`}
          style={[styles.quantity, compact && styles.compactQuantity]}
        >
          {quantity}
        </Text>
        <Pressable
          accessibilityLabel="decrease"
          accessibilityRole="button"
          onPress={() => change(quantity - 1)}
          style={[
            styles.control,
            compact && styles.compactControl,
            controlButtonScale !== 1 && {
              transform: [{ scale: controlButtonScale }],
            },
          ]}
        >
          <Text
            style={[styles.controlText, compact && styles.compactControlText]}
          >
            −
          </Text>
        </Pressable>
      </View>
      {!available && (
        <Text style={styles.unavailable}>
          {locale === 'ar' ? 'غير متاح' : 'Unavailable'}
        </Text>
      )}
    </Pressable>
  );
});

const shadow = {
  shadowColor: '#18251E',
  shadowOffset: { width: 0, height: 4 },
  shadowOpacity: 0.25,
  shadowRadius: 6,
  elevation: 6,
} as const;
const styles = StyleSheet.create({
  card: {
    width: 164,
    minHeight: 250,
    borderRadius: 20,
    overflow: 'hidden',
    backgroundColor: '#E7F0EA',
    ...shadow,
  },
  large: { width: '46.5%', minHeight: 250 },
  compact: { width: 88, minHeight: 165, borderRadius: 14 },
  reducedElevation: {
    shadowOpacity: 0.1,
    shadowRadius: 2,
    elevation: 2,
  },
  image: { width: '100%', height: 130 },
  largeImage: { height: 140 },
  compactImage: { height: 82 },
  heart: {
    position: 'absolute',
    top: 8,
    width: 30,
    height: 30,
    borderRadius: 15,
    backgroundColor: '#E7F0EA',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  heartRtl: { start: 8 },
  heartLtr: { right: 8 },
  offerBadge: {
    position: 'absolute',
    top: 9,
    minWidth: 52,
    height: 27,
    paddingHorizontal: 8,
    borderRadius: 14,
    backgroundColor: '#FF6554',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  // React Native mirrors physical left/right declarations in RTL. Logical end
  // is the physical left edge for Arabic and does not get mirrored back.
  offerBadgeRtl: { end: 8 },
  offerBadgeLtr: { left: 8 },
  offerBadgeText: { color: '#FFFFFF', fontSize: 13, lineHeight: 17 },
  nameViewport: {
    minHeight: 52,
    paddingHorizontal: 7,
    overflow: 'hidden',
    alignItems: 'center',
    justifyContent: 'center',
  },
  largeNameViewport: { minHeight: 38, paddingHorizontal: 5 },
  compactNameViewport: { minHeight: 34, paddingHorizontal: 3 },
  name: { color: '#08764F', fontSize: 18, lineHeight: 24, textAlign: 'center' },
  largeName: { fontSize: 25, lineHeight: 32 },
  compactName: { fontSize: 23.4, lineHeight: 28.8 },
  nameMeasure: { position: 'absolute', left: 0, width: 10_000, opacity: 0 },
  nameTrack: {
    position: 'absolute',
    left: 0,
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
  },
  meta: {
    direction: 'ltr',
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingHorizontal: 9,
    alignItems: 'center',
  },
  largeMeta: { minHeight: 34, marginTop: -2 },
  compactMeta: { paddingHorizontal: 4 },
  calories: { flexDirection: 'row', alignItems: 'center' },
  calorieIcon: { width: 18, height: 18 },
  compactCalorieIcon: { width: 14, height: 14 },
  calorieText: { color: '#C02733', fontSize: 17 },
  compactMetaText: { fontSize: 10 },
  priceGroup: { flexDirection: 'row', alignItems: 'center', gap: 4 },
  sarIcon: { width: 27, height: 27 },
  compactSarIcon: { width: 15, height: 15 },
  price: { color: '#FF634F', fontSize: 26 },
  regularPrice: {
    color: '#75827B',
    fontSize: 14,
    textDecorationLine: 'line-through',
  },
  compactPrice: { fontSize: 12 },
  controls: {
    height: 41.14,
    marginHorizontal: 7,
    marginTop: 1,
    marginBottom: 7,
    borderRadius: 15,
    backgroundColor: '#E9F1EC',
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 6,
    ...shadow,
  },
  compactControls: {
    height: 30,
    marginHorizontal: 2,
    marginVertical: 4,
    paddingHorizontal: 3,
  },
  englishCounterOrder: { flexDirection: 'row-reverse' },
  control: {
    width: 39.204,
    height: 39.204,
    borderRadius: 19.602,
    backgroundColor: '#15765F',
    alignItems: 'center',
    justifyContent: 'center',
  },
  compactControl: { width: 20, height: 20, borderRadius: 10 },
  controlText: { color: 'white', fontSize: 29.04, lineHeight: 31.46 },
  compactControlText: {
    fontSize: 15.2,
    lineHeight: 16.5,
  },
  quantity: { color: '#111', fontSize: 22 },
  compactQuantity: { fontSize: 18 },
  unavailable: {
    position: 'absolute',
    top: 100,
    left: 10,
    right: 10,
    color: '#B32727',
    backgroundColor: '#FFF8',
    textAlign: 'center',
  },
});
