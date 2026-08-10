import { router } from 'expo-router';
import { useEffect, useMemo, useState } from 'react';
import { Image, Pressable, ScrollView, StyleSheet, TextInput, View } from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { getLocale } from '@/shared/i18n';
import { useCartStore } from '@/features/cart/store';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { CatalogCard } from './CatalogCard';
import { CommerceBottomNav, CommerceHeader, CommerceStatus } from './CommerceChrome';
import { localizedCategoryName, localizedItemName } from './catalog-api';
import { catalogAssets } from './assets';
import { useCatalogContext } from './store';
import { useCatalog } from './use-catalog';

export function HomeScreen() {
  const locale = getLocale(); const rtl = locale === 'ar'; const catalog = useCatalog(); const [outletsOpen, setOutletsOpen] = useState(false); const [search, setSearch] = useState(''); const [categoryId, setCategoryId] = useState<string | null>(null);
  const outletId = useCatalogContext(state => state.outletId); const selectOutlet = useCatalogContext(state => state.selectOutlet); const lines = useCartStore(state => state.lines);
  useEffect(() => { if (catalog.data?.outletIds[0] && !outletId) selectOutlet(catalog.data.outletIds[0]); }, [catalog.data?.outletIds, outletId, selectOutlet]);
  const visibleItems = useMemo(() => (catalog.data?.items ?? []).filter(entry => (!categoryId || entry.item.menuCategoryId === categoryId) && localizedItemName(entry.item, locale).toLowerCase().includes(search.trim().toLowerCase())), [catalog.data?.items, categoryId, locale, search]);
  const count = lines.reduce((sum, line) => sum + line.quantity, 0);
  return <ScreenBackground source={catalogAssets.homeBackground}>
    <View style={styles.root}>
      <CommerceHeader outletIds={catalog.data?.outletIds ?? []} expanded={outletsOpen} onToggleOutlet={() => setOutletsOpen(value => !value)} />
      <CommerceStatus loading={catalog.isLoading} error={catalog.isError} onRetry={() => void catalog.refetch()}>
        <ScrollView bounces={false} contentContainerStyle={[styles.content, count > 0 && styles.withCart]}>
          <View style={styles.search}><Image source={catalogAssets.search} style={styles.searchIcon} /><TextInput testID="catalog-search" value={search} onChangeText={setSearch} placeholder={rtl ? 'لا تتعب نفسك، اكتب اللي تحتاجه واطلب.' : 'Search the menu and order.'} placeholderTextColor="#08764F" style={[styles.searchInput, { fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks', textAlign: rtl ? 'right' : 'left' }]} /></View>
          <Pressable accessibilityRole="button" onPress={() => visibleItems[0]?.item.id && router.push(`/menu/items/${visibleItems[0].item.id}`)} style={styles.heroWrap}><Image source={catalogAssets.hero[0]} resizeMode="cover" style={styles.hero} /></Pressable>
          <Text style={styles.section}>{rtl ? 'الأقسام:' : 'Categories'}</Text>
          <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.categories}><Pressable accessibilityRole="button" onPress={() => setCategoryId(null)} style={[styles.category, categoryId === null && styles.categorySelected]}><Image source={catalogAssets.categories[0]} style={styles.categoryIcon} /><Text style={styles.categoryText}>{rtl ? 'الكل' : 'All'}</Text></Pressable>{catalog.data?.categories.map((category, index) => <Pressable key={category.id} accessibilityRole="button" onPress={() => setCategoryId(category.id ?? null)} style={[styles.category, categoryId === category.id && styles.categorySelected]}><Image source={catalogAssets.categories[(index + 1) % catalogAssets.categories.length]} style={styles.categoryIcon} /><Text style={styles.categoryText}>{localizedCategoryName(category, locale)}</Text></Pressable>)}</ScrollView>
          <Text style={styles.section}>{rtl ? 'الأكثر طلباً!' : 'Most ordered'}</Text>
          <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.items}>{visibleItems.map((entry, index) => <CatalogCard key={entry.item.id} entry={entry} index={index} />)}</ScrollView>
          <Text style={styles.section}>{rtl ? 'الأسرع تحضيراً!' : 'Fastest to prepare'}</Text>
          <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.items}>{[...visibleItems].sort((a,b) => (a.item.estimatedPrepMinutes ?? 999) - (b.item.estimatedPrepMinutes ?? 999)).map((entry, index) => <CatalogCard key={entry.item.id} entry={entry} index={index + 1} />)}</ScrollView>
          {!visibleItems.length && <Text style={styles.empty}>{rtl ? 'لا توجد نتائج مطابقة.' : 'No matching items.'}</Text>}
        </ScrollView>
      </CommerceStatus>
      {count > 0 && <Pressable accessibilityRole="button" onPress={() => router.push('/cart')} testID="cart-summary" style={styles.cartSummary}><Image source={catalogAssets.cartBig} style={styles.cartBig} /><View><Text style={styles.cartTitle}>{rtl ? 'عرض السلة' : 'View cart'}</Text><Text style={styles.cartMeta}>{count} {rtl ? 'أصناف' : 'items'}</Text></View></Pressable>}
      <CommerceBottomNav active="home" />
    </View>
  </ScreenBackground>;
}

const shadow = { shadowColor: '#18251E', shadowOffset: { width: 0, height: 4 }, shadowOpacity: 0.27, shadowRadius: 6, elevation: 6 } as const;
const styles = StyleSheet.create({
  root: { flex: 1 }, content: { paddingBottom: 22 }, withCart: { paddingBottom: 120 }, search: { minHeight: 66, marginHorizontal: 18, borderRadius: 31, backgroundColor: '#E6F0EA', flexDirection: 'row', alignItems: 'center', paddingHorizontal: 14, ...shadow }, searchIcon: { width: 43, height: 43 }, searchInput: { flex: 1, color: '#08764F', fontSize: 19, paddingHorizontal: 10 },
  heroWrap: { height: 185, margin: 18, borderRadius: 30, overflow: 'hidden', ...shadow }, hero: { width: '100%', height: '100%' }, section: { color: '#FF6554', fontSize: 24, textAlign: 'right', marginHorizontal: 20, marginVertical: 8 }, categories: { paddingHorizontal: 18, gap: 10 }, category: { width: 95, minHeight: 105, borderRadius: 22, backgroundColor: '#E4EEE8', alignItems: 'center', justifyContent: 'center', padding: 7, ...shadow }, categorySelected: { borderWidth: 2, borderColor: '#08764F' }, categoryIcon: { width: 58, height: 58 }, categoryText: { color: '#08764F', fontSize: 17, textAlign: 'center' }, items: { paddingHorizontal: 18, paddingVertical: 8, gap: 12 }, empty: { color: '#08764F', fontSize: 20, textAlign: 'center', padding: 30 },
  cartSummary: { position: 'absolute', left: 22, right: 22, bottom: 82, height: 94, borderRadius: 42, backgroundColor: '#08764F', flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 20, ...shadow }, cartBig: { width: 72, height: 66 }, cartTitle: { color: 'white', fontSize: 31 }, cartMeta: { color: '#FFD34D', fontSize: 18, textAlign: 'center' },
});
