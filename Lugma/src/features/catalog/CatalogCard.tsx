import { router } from 'expo-router';
import { Image, Pressable, StyleSheet, View } from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { getLocale } from '@/shared/i18n';
import { useCartStore } from '@/features/cart/store';
import { activePrice, isAvailable, localizedItemName, type CatalogItem } from './catalog-api';
import { catalogAssets } from './assets';
import { cartKey, quantityFor } from './cart-actions';
import { useCatalogContext } from './store';

export function CatalogCard({ entry, index, large = false }: { entry: CatalogItem; index: number; large?: boolean }) {
  const locale = getLocale(); const outletId = useCatalogContext(state => state.outletId); const favorites = useCatalogContext(state => state.favorites); const toggleFavorite = useCatalogContext(state => state.toggleFavorite);
  const lines = useCartStore(state => state.lines); const add = useCartStore(state => state.add); const setQuantity = useCartStore(state => state.setQuantity); const setContext = useCartStore(state => state.setContext);
  const id = entry.item.id ?? ''; const quantity = quantityFor(lines, id); const price = activePrice(entry, outletId); const available = isAvailable(entry, outletId); const key = cartKey(id);
  const change = (next: number) => {
    if (!id || !available || !price?.outletId) return;
    setContext(price.outletId, 'MOBILE_PICKUP');
    if (quantity === 0 && next > 0) add({ key, menuItemId: id, quantity: next, selections: [] }); else setQuantity(key, next);
  };
  return <Pressable accessibilityRole="button" onPress={() => router.push(`/menu/items/${id}`)} style={[styles.card, large && styles.large]}>
    <Image source={catalogAssets.items[index % catalogAssets.items.length]} resizeMode="cover" style={[styles.image, large && styles.largeImage]} />
    <Pressable accessibilityLabel={locale === 'ar' ? 'المفضلة' : 'Favorite'} accessibilityRole="button" onPress={() => toggleFavorite(id)} style={styles.heart}><Text style={[styles.heartText, favorites.includes(id) && styles.favorite]}>♥</Text></Pressable>
    <Text numberOfLines={2} style={[styles.name, large && styles.largeName]}>{localizedItemName(entry.item, locale)}</Text>
    <View style={styles.meta}><View style={styles.calories}><Image source={catalogAssets.calorie} style={styles.calorieIcon} /><Text style={styles.calorieText}>{entry.item.estimatedPrepMinutes ?? '—'}m</Text></View><Text style={styles.price}>{price ? Number(price.price).toFixed(0) : '—'} {price?.currency ?? 'SAR'}</Text></View>
    <View style={styles.controls}><Pressable accessibilityLabel="increase" accessibilityRole="button" disabled={!available} onPress={() => change(quantity + 1)} style={styles.control}><Text style={styles.controlText}>+</Text></Pressable><Text testID={`quantity-${id}`} style={styles.quantity}>{quantity}</Text><Pressable accessibilityLabel="decrease" accessibilityRole="button" onPress={() => change(quantity - 1)} style={styles.control}><Text style={styles.controlText}>−</Text></Pressable></View>
    {!available && <Text style={styles.unavailable}>{locale === 'ar' ? 'غير متاح' : 'Unavailable'}</Text>}
  </Pressable>;
}

const shadow = { shadowColor: '#18251E', shadowOffset: { width: 0, height: 4 }, shadowOpacity: 0.25, shadowRadius: 6, elevation: 6 } as const;
const styles = StyleSheet.create({
  card: { width: 164, minHeight: 250, borderRadius: 20, overflow: 'hidden', backgroundColor: '#E7F0EA', ...shadow }, large: { width: '47%', minHeight: 330 }, image: { width: '100%', height: 130 }, largeImage: { height: 205 }, heart: { position: 'absolute', top: 8, right: 8, width: 35, height: 35, borderRadius: 18, backgroundColor: '#E7F0EA', alignItems: 'center', justifyContent: 'center', ...shadow }, heartText: { color: '#C9D8D0', fontSize: 23 }, favorite: { color: '#FF6658' },
  name: { minHeight: 52, paddingHorizontal: 7, color: '#08764F', fontSize: 18, textAlign: 'center' }, largeName: { fontSize: 21 }, meta: { flexDirection: 'row', justifyContent: 'space-between', paddingHorizontal: 9, alignItems: 'center' }, calories: { flexDirection: 'row', alignItems: 'center' }, calorieIcon: { width: 21, height: 21 }, calorieText: { color: '#C02733', fontSize: 14 }, price: { color: '#FF634F', fontSize: 19 }, controls: { height: 42, margin: 7, borderRadius: 17, backgroundColor: '#E9F1EC', flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 6, ...shadow }, control: { width: 34, height: 34, borderRadius: 17, backgroundColor: '#15765F', alignItems: 'center', justifyContent: 'center' }, controlText: { color: 'white', fontSize: 28, lineHeight: 30 }, quantity: { color: '#111', fontSize: 24 }, unavailable: { position: 'absolute', top: 100, left: 10, right: 10, color: '#B32727', backgroundColor: '#FFF8', textAlign: 'center' },
});
