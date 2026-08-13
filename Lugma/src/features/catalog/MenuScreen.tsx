import { useMemo, useState } from 'react';
import { useLocalSearchParams } from 'expo-router';
import { FlatList, Image, Pressable, ScrollView, StyleSheet, TextInput, View } from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { getLocale } from '@/shared/i18n';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { CatalogCard } from './CatalogCard';
import { CommerceBottomNav, CommerceHeader, CommerceStatus } from './CommerceChrome';
import { activePrice, localizedCategoryName, localizedItemName } from './catalog-api';
import { catalogAssets } from './assets';
import { useCatalogContext } from './store';
import { useCatalog } from './use-catalog';

type Sort = 'default' | 'price-low' | 'prep-fast';

export function MenuScreen() {
  const params = useLocalSearchParams<{ categoryId?: string | string[] }>(); const requestedCategoryId = Array.isArray(params.categoryId) ? params.categoryId[0] : params.categoryId;
  const locale = getLocale(); const rtl = locale === 'ar'; const catalog = useCatalog(); const outletId = useCatalogContext(state => state.outletId);
  const [outletsOpen, setOutletsOpen] = useState(false); const [search, setSearch] = useState(''); const [categoryId, setCategoryId] = useState<string | null>(requestedCategoryId ?? null); const [sort, setSort] = useState<Sort>('default'); const [filtersOpen, setFiltersOpen] = useState(false); const [sortOpen, setSortOpen] = useState(false);
  const items = useMemo(() => {
    const result = (catalog.data?.items ?? []).filter(entry => (!categoryId || entry.item.menuCategoryId === categoryId) && localizedItemName(entry.item, locale).toLowerCase().includes(search.trim().toLowerCase()));
    if (sort === 'price-low') return [...result].sort((a,b) => Number(activePrice(a,outletId)?.price ?? Infinity) - Number(activePrice(b,outletId)?.price ?? Infinity));
    if (sort === 'prep-fast') return [...result].sort((a,b) => (a.item.estimatedPrepMinutes ?? 999) - (b.item.estimatedPrepMinutes ?? 999));
    return result;
  }, [catalog.data?.items, categoryId, locale, outletId, search, sort]);
  return <ScreenBackground source={catalogAssets.menuBackground}>
    <View style={styles.root}>
      <CommerceHeader outletIds={catalog.data?.outletIds ?? []} expanded={outletsOpen} onToggleOutlet={() => setOutletsOpen(value => !value)} />
      <CommerceStatus loading={catalog.isLoading} error={catalog.isError} onRetry={() => void catalog.refetch()}>
        <FlatList
          testID="menu-catalog-list"
          data={items}
          keyExtractor={entry => entry.item.id ?? ''}
          renderItem={({ item, index }) => <CatalogCard entry={item} index={index} large />}
          numColumns={2}
          initialNumToRender={6}
          maxToRenderPerBatch={6}
          windowSize={5}
          removeClippedSubviews
          bounces={false}
          contentContainerStyle={styles.content}
          columnWrapperStyle={styles.gridRow}
          ListHeaderComponent={<>
          <View style={styles.search}><Image source={catalogAssets.search} style={styles.searchIcon} /><TextInput testID="menu-search" value={search} onChangeText={setSearch} placeholder={rtl ? 'لا تتعب نفسك، اكتب اللي تحتاجه واطلب.' : 'Search the menu and order.'} placeholderTextColor="#08764F" style={[styles.searchInput, { fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks', textAlign: rtl ? 'right' : 'left' }]} /></View>
          <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.categoryRow}><Pressable accessibilityRole="button" onPress={() => setCategoryId(null)} style={[styles.category, categoryId === null && styles.selected]}><Text style={styles.categoryText}>{rtl ? 'الكل' : 'All'}</Text></Pressable>{catalog.data?.categories.map((category,index) => <Pressable key={category.id} accessibilityRole="button" onPress={() => setCategoryId(category.id ?? null)} style={[styles.category, categoryId === category.id && styles.selected]}><Image source={catalogAssets.categories[index % catalogAssets.categories.length]} style={styles.categoryIcon} /><Text style={styles.categoryText}>{localizedCategoryName(category,locale)}</Text></Pressable>)}</ScrollView>
          <View style={styles.actions}><Pressable accessibilityRole="button" accessibilityState={{ expanded: filtersOpen }} onPress={() => setFiltersOpen(value => !value)} testID="menu-filter" style={styles.action}><Image source={catalogAssets.filter} style={styles.actionIcon} /><Text style={styles.actionText}>{rtl ? 'الفلاتر' : 'Filters'}⌄</Text></Pressable><Pressable accessibilityRole="button" accessibilityState={{ expanded: sortOpen }} onPress={() => setSortOpen(value => !value)} testID="menu-sort" style={styles.action}><Image source={catalogAssets.sort} style={styles.actionIcon} /><Text style={styles.actionText}>{rtl ? 'ترتيب حسب' : 'Sort by'}⌄</Text></Pressable></View>
          {(filtersOpen || sortOpen) && <View style={styles.panels}>
            {filtersOpen && <View testID="filter-panel" style={styles.filterPanel}><Text style={styles.panelTitle}>{rtl ? 'السعر:' : 'Price'}</Text>{[{id:'price-low',ar:'أقل من 20 ريال',en:'Under 20 SAR'},{id:'default',ar:'كل الأسعار',en:'All prices'}].map(option => <Pressable key={option.id} onPress={() => setSort(option.id as Sort)} style={[styles.panelOption, sort === option.id && styles.panelSelected]}><Text style={styles.filterText}>{rtl ? option.ar : option.en}</Text></Pressable>)}<Text style={styles.panelTitle}>{rtl ? 'الفئة:' : 'Category'}</Text>{catalog.data?.categories.map(category => <Pressable key={category.id} onPress={() => setCategoryId(category.id ?? null)} style={[styles.panelOption, categoryId === category.id && styles.panelSelected]}><Text style={styles.filterText}>{localizedCategoryName(category,locale)}</Text></Pressable>)}</View>}
            {sortOpen && <View testID="sort-panel" style={styles.sortPanel}>{[{id:'default',icon:0,ar:'الأكثر طلباً',en:'Most ordered'},{id:'price-low',icon:2,ar:'الأدنى سعراً',en:'Lowest price'},{id:'prep-fast',icon:4,ar:'الأسرع تحضيراً',en:'Fastest'}].map(option => <Pressable key={option.id} onPress={() => { setSort(option.id as Sort); setSortOpen(false); }} style={[styles.sortOption, sort === option.id && styles.panelSelected]}><Image source={catalogAssets.sortOptions[option.icon]} style={styles.sortIcon}/><Text style={styles.sortText}>{rtl ? option.ar : option.en}</Text></Pressable>)}</View>}
          </View>}
          </>}
          ListEmptyComponent={<Text style={styles.empty}>{rtl ? 'لا توجد أصناف مطابقة.' : 'No matching items.'}</Text>}
        />
      </CommerceStatus>
      <CommerceBottomNav active="menu" />
    </View>
  </ScreenBackground>;
}

const shadow = { shadowColor: '#18251E', shadowOffset: { width: 0, height: 4 }, shadowOpacity: 0.27, shadowRadius: 6, elevation: 6 } as const;
const styles = StyleSheet.create({
  root: { flex: 1 }, content: { paddingBottom: 24 }, search: { minHeight: 66, marginHorizontal: 18, borderRadius: 31, backgroundColor: '#E6F0EA', flexDirection: 'row', alignItems: 'center', paddingHorizontal: 14, ...shadow }, searchIcon: { width: 43, height: 43 }, searchInput: { flex: 1, color: '#08764F', fontSize: 19, paddingHorizontal: 10 },
  categoryRow: { padding: 17, gap: 10 }, category: { minHeight: 49, paddingHorizontal: 13, borderRadius: 21, backgroundColor: '#E6F0EA', flexDirection: 'row', alignItems: 'center', gap: 6, ...shadow }, selected: { borderWidth: 2, borderColor: '#08764F' }, categoryIcon: { width: 33, height: 33 }, categoryText: { color: '#08764F', fontSize: 16 }, actions: { flexDirection: 'row', justifyContent: 'space-between', paddingHorizontal: 24, marginBottom: 13 }, action: { minHeight: 48, minWidth: 125, borderRadius: 23, backgroundColor: '#E6F0EA', flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 8, ...shadow }, actionIcon: { width: 35, height: 35 }, actionText: { color: '#08764F', fontSize: 16 }, panels: { minHeight: 10, flexDirection: 'row', justifyContent: 'space-between', paddingHorizontal: 24, zIndex: 4 }, filterPanel: { width: '48%', marginBottom: 13, padding: 13, borderRadius: 19, backgroundColor: '#EAF2ED', ...shadow }, sortPanel: { width: '45%', alignSelf: 'flex-start', marginBottom: 13, padding: 10, borderRadius: 19, backgroundColor: '#EAF2ED', ...shadow }, panelTitle: { color: '#FF6554', fontSize: 18, textAlign: 'center', marginTop: 6 }, panelOption: { padding: 7, borderRadius: 16 }, panelSelected: { backgroundColor: '#D5E6DC' }, filterText: { color: '#08764F', fontSize: 15, textAlign: 'center' }, sortOption: { minHeight: 42, paddingHorizontal: 5, borderRadius: 15, flexDirection: 'row', alignItems: 'center', gap: 7 }, sortIcon: { width: 28, height: 28 }, sortText: { flex: 1, color: '#FF6554', fontSize: 14, textAlign: 'center' },
  gridRow: { justifyContent: 'space-between', paddingHorizontal: 18, marginBottom: 17 }, empty: { padding: 40, color: '#08764F', fontSize: 21, textAlign: 'center' },
});
