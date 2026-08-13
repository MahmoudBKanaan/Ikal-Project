import { router } from 'expo-router';
import { useEffect, useState } from 'react';
import { Animated, Easing, Image, Pressable, StyleSheet, View } from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { getLocale } from '@/shared/i18n';
import { useCartStore } from '@/features/cart/store';
import { activePrice, isAvailable, localizedItemName, menuItemImageUri, type CatalogItem } from './catalog-api';
import { catalogAssets } from './assets';
import { cartKey, quantityFor } from './cart-actions';
import { useCatalogContext } from './store';

const TITLE_LOOP_GAP = 32;
const TITLE_SCROLL_SPEED = 38;

export function getTitleMarqueeRange(cycleWidth: number, rtl: boolean) {
  return rtl ? { start: -cycleWidth, end: 0 } : { start: 0, end: -cycleWidth };
}

function LoopingItemTitle({ id, title, large, compact, rtl }: { id: string; title: string; large: boolean; compact: boolean; rtl: boolean }) {
  const [viewportWidth, setViewportWidth] = useState(0);
  const [textWidth, setTextWidth] = useState(0);
  const [offset] = useState(() => new Animated.Value(0));
  const overflowing = viewportWidth > 0 && textWidth > viewportWidth + 1;
  const cycleWidth = textWidth + TITLE_LOOP_GAP;

  useEffect(() => {
    offset.stopAnimation();
    const { start, end } = getTitleMarqueeRange(cycleWidth, rtl);
    offset.setValue(start);
    if (!overflowing) return;
    const animation = Animated.loop(Animated.timing(offset, {
      toValue: end,
      duration: Math.max(5_000, Math.round((cycleWidth / TITLE_SCROLL_SPEED) * 1_000)),
      easing: Easing.linear,
      useNativeDriver: true,
    }));
    animation.start();
    return () => animation.stop();
  }, [cycleWidth, offset, overflowing, rtl]);

  const titleStyle = [styles.name, large && styles.largeName, compact && styles.compactName, { writingDirection: rtl ? 'rtl' as const : 'ltr' as const }];
  return <View
    accessible
    accessibilityLabel={title}
    onLayout={event => setViewportWidth(event.nativeEvent.layout.width)}
    style={[styles.nameViewport, large && styles.largeNameViewport, compact && styles.compactNameViewport]}
    testID={`catalog-title-${id}`}
  >
    <Text accessible={false} onLayout={event => setTextWidth(event.nativeEvent.layout.width)} style={[titleStyle, styles.nameMeasure]} testID={`catalog-title-measure-${id}`}>{title}</Text>
    {overflowing ? <Animated.View testID={`catalog-title-track-${id}`} style={[styles.nameTrack, { transform: [{ translateX: offset }] }]}>
      <Text accessible={false} numberOfLines={1} style={titleStyle}>{title}</Text>
      <View style={{ width: TITLE_LOOP_GAP }} />
      <Text accessible={false} numberOfLines={1} style={titleStyle}>{title}</Text>
    </Animated.View> : <Text accessible={false} numberOfLines={1} style={titleStyle}>{title}</Text>}
  </View>;
}

export function CatalogCard({ entry, index, large = false, compact = false }: { entry: CatalogItem; index: number; large?: boolean; compact?: boolean }) {
  const locale = getLocale(); const outletId = useCatalogContext(state => state.outletId); const favorites = useCatalogContext(state => state.favorites); const toggleFavorite = useCatalogContext(state => state.toggleFavorite);
  const lines = useCartStore(state => state.lines); const add = useCartStore(state => state.add); const setQuantity = useCartStore(state => state.setQuantity); const setContext = useCartStore(state => state.setContext);
  const id = entry.item.id ?? ''; const quantity = quantityFor(lines, id); const price = activePrice(entry, outletId); const available = isAvailable(entry, outletId); const key = cartKey(id); const imageUri = menuItemImageUri(entry.item);
  const change = (next: number) => {
    if (!id || !available || !price?.outletId) return;
    setContext(price.outletId, 'MOBILE_PICKUP');
    if (quantity === 0 && next > 0) add({ key, menuItemId: id, quantity: next, selections: [] }); else setQuantity(key, next);
  };
  return <Pressable accessibilityRole="button" onPress={() => router.push(`/menu/items/${id}`)} style={[styles.card, large && styles.large, compact && styles.compact]}>
    <Image testID={`catalog-image-${id}`} source={imageUri ? { uri: imageUri } : catalogAssets.items[index % catalogAssets.items.length]} resizeMethod="resize" resizeMode="cover" style={[styles.image, large && styles.largeImage, compact && styles.compactImage]} />
    {!compact && <Pressable accessibilityLabel={locale === 'ar' ? 'المفضلة' : 'Favorite'} accessibilityRole="button" onPress={() => toggleFavorite(id)} style={styles.heart}><Text style={[styles.heartText, favorites.includes(id) && styles.favorite]}>♥</Text></Pressable>}
    <LoopingItemTitle id={id} title={localizedItemName(entry.item, locale)} large={large} compact={compact} rtl={locale === 'ar'} />
    <View style={[styles.meta, large && styles.largeMeta, compact && styles.compactMeta]}><View style={styles.calories}><Image source={catalogAssets.calorie} style={[styles.calorieIcon, compact && styles.compactCalorieIcon]} /><Text style={[styles.calorieText, compact && styles.compactMetaText]}>{entry.item.caloriesKcal ?? '—'}</Text></View><Text style={[styles.price, compact && styles.compactPrice]}>{price ? Number(price.price).toFixed(0) : '—'} {price?.currency ?? 'SAR'}</Text></View>
    <View style={[styles.controls, compact && styles.compactControls]}><Pressable accessibilityLabel="increase" accessibilityRole="button" disabled={!available} onPress={() => change(quantity + 1)} style={[styles.control, compact && styles.compactControl]}><Text style={[styles.controlText, compact && styles.compactControlText]}>+</Text></Pressable><Text testID={`quantity-${id}`} style={[styles.quantity, compact && styles.compactQuantity]}>{quantity}</Text><Pressable accessibilityLabel="decrease" accessibilityRole="button" onPress={() => change(quantity - 1)} style={[styles.control, compact && styles.compactControl]}><Text style={[styles.controlText, compact && styles.compactControlText]}>−</Text></Pressable></View>
    {!available && <Text style={styles.unavailable}>{locale === 'ar' ? 'غير متاح' : 'Unavailable'}</Text>}
  </Pressable>;
}

const shadow = { shadowColor: '#18251E', shadowOffset: { width: 0, height: 4 }, shadowOpacity: 0.25, shadowRadius: 6, elevation: 6 } as const;
const styles = StyleSheet.create({
  card: { width: 164, minHeight: 250, borderRadius: 20, overflow: 'hidden', backgroundColor: '#E7F0EA', ...shadow }, large: { width: '47%', minHeight: 330 }, compact: { width: 88, minHeight: 165, borderRadius: 14 }, image: { width: '100%', height: 130 }, largeImage: { height: 205 }, compactImage: { height: 82 }, heart: { position: 'absolute', top: 8, right: 8, width: 35, height: 35, borderRadius: 18, backgroundColor: '#E7F0EA', alignItems: 'center', justifyContent: 'center', ...shadow }, heartText: { color: '#C9D8D0', fontSize: 23 }, favorite: { color: '#FF6658' },
  nameViewport: { minHeight: 52, paddingHorizontal: 7, overflow: 'hidden', alignItems: 'center', justifyContent: 'center' }, largeNameViewport: { minHeight: 48, paddingHorizontal: 5 }, compactNameViewport: { minHeight: 34, paddingHorizontal: 3 }, name: { color: '#08764F', fontSize: 18, lineHeight: 24, textAlign: 'center' }, largeName: { fontSize: 42, lineHeight: 48 }, compactName: { fontSize: 13, lineHeight: 16 }, nameMeasure: { position: 'absolute', left: 0, opacity: 0, flexShrink: 0, alignSelf: 'flex-start' }, nameTrack: { position: 'absolute', left: 0, direction: 'ltr', flexDirection: 'row', alignItems: 'center' }, meta: { flexDirection: 'row', justifyContent: 'space-between', paddingHorizontal: 9, alignItems: 'center' }, largeMeta: { marginTop: -5 }, compactMeta: { paddingHorizontal: 4 }, calories: { flexDirection: 'row', alignItems: 'center' }, calorieIcon: { width: 21, height: 21 }, compactCalorieIcon: { width: 14, height: 14 }, calorieText: { color: '#C02733', fontSize: 14 }, compactMetaText: { fontSize: 10 }, price: { color: '#FF634F', fontSize: 19 }, compactPrice: { fontSize: 12 }, controls: { height: 42, margin: 7, borderRadius: 17, backgroundColor: '#E9F1EC', flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 6, ...shadow }, compactControls: { height: 30, margin: 4, paddingHorizontal: 3 }, control: { width: 34, height: 34, borderRadius: 17, backgroundColor: '#15765F', alignItems: 'center', justifyContent: 'center' }, compactControl: { width: 25, height: 25, borderRadius: 13 }, controlText: { color: 'white', fontSize: 28, lineHeight: 30 }, compactControlText: { fontSize: 21, lineHeight: 23 }, quantity: { color: '#111', fontSize: 24 }, compactQuantity: { fontSize: 18 }, unavailable: { position: 'absolute', top: 100, left: 10, right: 10, color: '#B32727', backgroundColor: '#FFF8', textAlign: 'center' },
});
