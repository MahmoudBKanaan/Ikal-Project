import { router, useLocalSearchParams } from 'expo-router';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  FlatList,
  Image,
  type ViewToken,
  Pressable,
  ScrollView,
  StyleSheet,
  useWindowDimensions,
  View,
} from 'react-native';
import { useCartStore } from '@/features/cart/store';
import { loadRatings } from '@/features/commerce/commerce-api';
import { selectItemOffer } from '@/features/commerce/item-offers';
import { usePublicOffers } from '@/features/commerce/use-public-offers';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { AppTextInput as TextInput } from '@/shared/ui/AppTextInput';
import { CatalogCard } from './CatalogCard';
import {
  CommerceBottomNav,
  CommerceHeader,
  CommerceStatus,
} from './CommerceChrome';
import {
  activePrice,
  localizedItemName,
  matchesCatalogSearch,
  type CatalogItem,
} from './catalog-api';
import { catalogAssets } from './assets';
import { orderedCatalogCategories } from './category-config';
import {
  MENU_SORT_OPTIONS,
  sortMenuItems,
  type MenuRatingSortKey,
  type MenuSort,
} from './menu-sort';
import { useCatalogContext } from './store';
import { useCatalog } from './use-catalog';
import { useOutlets } from './use-outlets';
import { getCartTrayBottom } from './cart-tray-layout';

type PriceBand = 'all' | 'under-20' | '20-to-40' | 'over-40';
type FoodPreference = 'all' | 'meat' | 'chicken' | 'vegan' | 'drinks';

const CART_TRAY_BASE_CLEARANCE = 143;
const CART_TRAY_ROW_CLEARANCE = 41;
export const MENU_CATEGORY_LOOP_COPIES = 3;
export const MENU_LIST_VIRTUALIZATION = {
  initialNumToRender: 4,
  maxToRenderPerBatch: 4,
  updateCellsBatchingPeriod: 64,
  windowSize: 3,
} as const;
const MENU_VIEWABILITY_CONFIG = { itemVisiblePercentThreshold: 70 } as const;
const RATING_REQUEST_CONCURRENCY = 6;
// A card shadow reaches 10 px below the card (4 px offset + 6 px blur).
// These clearances exceed that footprint, so native clipping is safe.
export const MENU_CARD_SHADOW_CLEARANCE = {
  horizontal: 24,
  vertical: 17,
} as const;

export function getCategoryLoopOffset(
  offset: number,
  setWidth: number,
): number {
  if (setWidth <= 0 || (offset >= setWidth && offset < setWidth * 2)) {
    return offset;
  }
  return setWidth + (((offset % setWidth) + setWidth) % setWidth);
}

export function getMenuContentCartPadding(cartRowCount: number): number {
  return cartRowCount > 0
    ? CART_TRAY_BASE_CLEARANCE + cartRowCount * CART_TRAY_ROW_CLEARANCE
    : 0;
}

async function loadRatingSortKeys(ids: readonly string[]) {
  const result: [string, MenuRatingSortKey][] = new Array(ids.length);
  let nextIndex = 0;
  async function worker() {
    while (nextIndex < ids.length) {
      const index = nextIndex++;
      const id = ids[index]!;
      result[index] = [id, await loadRatings(id)];
    }
  }
  await Promise.all(
    Array.from(
      { length: Math.min(RATING_REQUEST_CONCURRENCY, ids.length) },
      () => worker(),
    ),
  );
  return result;
}

const priceOptions = [
  { id: 'under-20', ar: 'أقل من 20 ريال', en: 'Under 20 SAR' },
  { id: '20-to-40', ar: '20 حتى 40 ريال', en: '20–40 SAR' },
  { id: 'over-40', ar: 'أكثر من 40 ريال', en: 'Over 40 SAR' },
] as const;

const preferenceOptions = [
  { id: 'meat', ar: 'لحوم', en: 'Meat' },
  { id: 'chicken', ar: 'دجاج', en: 'Chicken' },
  { id: 'vegan', ar: 'نباتي', en: 'Vegan' },
  { id: 'drinks', ar: 'مشروبات', en: 'Drinks' },
] as const;

const CHICKEN_PATTERN = /\b(?:chicken|poultry)\b|دجاج|فراخ|فروج/i;
const MEAT_PATTERN =
  /\b(?:meat|beef|lamb|mutton|veal|camel)\b|لحم|لحوم|غنم|خروف|حاشي|بقر/i;

export const FOOD_PREFERENCE_CLASSIFICATION = {
  vegan: [
    'Quesadilla',
    'Seafood Sandw.',
    'French Fries',
    'Tiramisu',
    'Cheesecake',
    'Oreo Cake',
    'Umm Ali',
    'Spring Roll',
    'Caesar Salad',
    'Hummus',
    'Fatoosh',
    'Mutabbal',
    'Green Salad',
    'Appetizers Mix',
    'Sambosa Cheese',
    'Moussaka',
    'Okra Stew',
    'Risotto',
    'White Rice',
    'Fish Fillet',
    'Salmon',
    'Sea Pasta',
    'Margherita Pizza',
    'Vegetable Pizza',
  ],
  chicken: [
    'Club Sandwich',
    'Chicken Burger',
    'Chicken Kebab',
    'Chicken Awsal',
    'Fajita',
    'Sambosa Chicken',
    'Chicken Cream Soup',
    'Chicken Biryani',
    'Chicken Fettuccine',
    'Chicken Supreme Pizza',
  ],
  meat: [
    'Meat Burger',
    'Meat Kebab',
    'Mixed Grill',
    'Lamb Chops',
    'Beef Kebab',
    'Beef Lasagna',
    'Spaghetti Bolognese',
    'Pepperoni Pizza',
  ],
  drinks: [
    'Hot Coffee',
    'Hot V60',
    'Cold V60',
    'Espresso',
    'Fredo Espresso',
    'Americano',
    'Iced Americano',
    'Macchiato',
    'Flat White',
    'Cortado',
    'Cappuccino',
    'Latte',
    'Spanish Latte',
    'Hot Chocolate',
    'Matcha',
    'Turkish Coffee',
    'Red Tea',
    'Red Tea Pot',
    'Green Tea',
    'Green Tea Pot',
    'Saudi Coffee',
    'Saudi Coffee Pot',
    'Orange Juice',
    'Mango Juice',
    'Strawberry Juice',
    'Lemon Mint',
    'Mojito',
    'Passion Fruit Mojito',
    'Cocktail',
  ],
} as const;

const foodPreferenceByName = new Map<string, Exclude<FoodPreference, 'all'>>(
  Object.entries(FOOD_PREFERENCE_CLASSIFICATION).flatMap(
    ([preference, names]) =>
      names.map((name) => [
        normalizeFoodPreferenceName(name),
        preference as Exclude<FoodPreference, 'all'>,
      ]),
  ),
);

function normalizeFoodPreferenceName(value: string): string {
  return value
    .normalize('NFKC')
    .trim()
    .toLocaleLowerCase('en')
    .replace(/[.\s]+$/u, '')
    .replace(/\s+/gu, ' ');
}

function ActionChevron({
  expanded,
  testID,
}: {
  expanded: boolean;
  testID: string;
}) {
  return (
    <View testID={`${testID}-slot`} style={styles.actionChevronSlot}>
      <View
        testID={testID}
        style={[styles.actionChevron, expanded && styles.actionChevronExpanded]}
      />
    </View>
  );
}

function priceInBand(price: number, band: PriceBand) {
  if (band === 'under-20') return price < 20;
  if (band === '20-to-40') return price >= 20 && price <= 40;
  if (band === 'over-40') return price > 40;
  return true;
}

export function classifyFoodPreference(
  entry: CatalogItem,
): Exclude<FoodPreference, 'all'> | null {
  const exact = foodPreferenceByName.get(
    normalizeFoodPreferenceName(entry.item.displayNameEn ?? ''),
  );
  if (exact) return exact;
  const searchable = [
    entry.item.displayNameAr,
    entry.item.displayNameEn,
    entry.item.descriptionAr,
    entry.item.descriptionEn,
  ]
    .filter(Boolean)
    .join(' ');
  // Preserve a safe fallback for future explicitly named proteins. Unknown
  // items remain visible under All instead of leaking into Vegan.
  if (CHICKEN_PATTERN.test(searchable)) return 'chicken';
  if (MEAT_PATTERN.test(searchable)) return 'meat';
  return null;
}

function matchesFoodPreference(entry: CatalogItem, preference: FoodPreference) {
  return preference === 'all' || classifyFoodPreference(entry) === preference;
}

export function moveFavoritesFirst(items: CatalogItem[], favorites: string[]) {
  if (!favorites.length) return items;
  const favoriteIds = new Set(favorites);
  return [
    ...items.filter((entry) => favoriteIds.has(entry.item.id ?? '')),
    ...items.filter((entry) => !favoriteIds.has(entry.item.id ?? '')),
  ];
}

export function MenuScreen() {
  const { height } = useWindowDimensions();
  const params = useLocalSearchParams<{
    categoryId?: string | string[];
    query?: string | string[];
  }>();
  const requestedCategoryId = Array.isArray(params.categoryId)
    ? params.categoryId[0]
    : params.categoryId;
  const requestedQuery = Array.isArray(params.query)
    ? params.query[0]
    : params.query;
  const locale = getLocale();
  const rtl = locale === 'ar';
  const catalog = useCatalog();
  const outlets = useOutlets();
  const offers = usePublicOffers();
  const outletId = useCatalogContext((state) => state.outletId);
  const favorites = useCatalogContext((state) => state.favorites);
  const cartLines = useCartStore((state) => state.lines);
  const setCartQuantity = useCartStore((state) => state.setQuantity);
  const [outletsOpen, setOutletsOpen] = useState(false);
  const [search, setSearch] = useState(requestedQuery ?? '');
  const [categoryId, setCategoryId] = useState<string | null>(
    requestedCategoryId ?? null,
  );
  const [sort, setSort] = useState<MenuSort>('default');
  const [ratingRequest, setRatingRequest] = useState<{
    key: string;
    values: Record<string, MenuRatingSortKey>;
    error: boolean;
  }>({ key: '', values: {}, error: false });
  const [priceBand, setPriceBand] = useState<PriceBand>('all');
  const [foodPreference, setFoodPreference] = useState<FoodPreference>('all');
  const [filtersOpen, setFiltersOpen] = useState(false);
  const [sortOpen, setSortOpen] = useState(false);
  const [focusedCardId, setFocusedCardId] = useState<string | null>(null);
  const [listScrolling, setListScrolling] = useState(false);
  const categoryScrollRef = useRef<ScrollView>(null);
  const categorySetWidthRef = useRef(0);

  const categoryOptions = useMemo(
    () => orderedCatalogCategories(catalog.data?.categories ?? []),
    [catalog.data?.categories],
  );
  const filtersActive =
    Boolean(search.trim()) ||
    categoryId !== null ||
    priceBand !== 'all' ||
    foodPreference !== 'all';
  const resetFilters = useCallback(() => {
    setSearch('');
    setCategoryId(null);
    setPriceBand('all');
    setFoodPreference('all');
  }, []);
  const initializeCategoryLoop = useCallback((contentWidth: number) => {
    const setWidth = contentWidth / MENU_CATEGORY_LOOP_COPIES;
    if (setWidth <= 0 || Math.abs(categorySetWidthRef.current - setWidth) < 0.5)
      return;
    categorySetWidthRef.current = setWidth;
    categoryScrollRef.current?.scrollTo({ x: setWidth, animated: false });
  }, []);
  const recenterCategoryLoop = useCallback((offset: number) => {
    const centeredOffset = getCategoryLoopOffset(
      offset,
      categorySetWidthRef.current,
    );
    if (Math.abs(centeredOffset - offset) < 0.5) return;
    categoryScrollRef.current?.scrollTo({
      x: centeredOffset,
      animated: false,
    });
  }, []);

  const filteredItems = useMemo(
    () =>
      (catalog.data?.items ?? []).filter((entry) => {
        const price = Number(activePrice(entry, outletId)?.price ?? Number.NaN);
        return (
          (!categoryId || entry.item.menuCategoryId === categoryId) &&
          matchesCatalogSearch(entry, catalog.data?.categories ?? [], search) &&
          (priceBand === 'all' ||
            (Number.isFinite(price) && priceInBand(price, priceBand))) &&
          matchesFoodPreference(entry, foodPreference)
        );
      }),
    [
      catalog.data?.categories,
      catalog.data?.items,
      categoryId,
      foodPreference,
      outletId,
      priceBand,
      search,
    ],
  );
  const priceById = useMemo(() => {
    const prices: Record<string, number> = {};
    for (const entry of filteredItems) {
      const id = entry.item.id;
      if (!id) continue;
      const regular = Number(activePrice(entry, outletId)?.price);
      if (!Number.isFinite(regular)) continue;
      const offer = selectItemOffer(offers.data?.content ?? [], id, regular);
      prices[id] = offer?.offerPrice ?? regular;
    }
    return prices;
  }, [filteredItems, offers.data?.content, outletId]);
  const ratingIdsKey = filteredItems
    .map((entry) => entry.item.id)
    .filter(Boolean)
    .join(',');
  const ratingById = useMemo(
    () => (ratingRequest.key === ratingIdsKey ? ratingRequest.values : {}),
    [ratingIdsKey, ratingRequest],
  );
  const ratingsLoading =
    sort === 'rating-high' &&
    Boolean(ratingIdsKey) &&
    ratingRequest.key !== ratingIdsKey;
  const ratingsError =
    ratingRequest.key === ratingIdsKey && ratingRequest.error;
  useEffect(() => {
    if (sort !== 'rating-high') return;
    const ids = ratingIdsKey ? ratingIdsKey.split(',') : [];
    if (!ids.length) return;
    let cancelled = false;
    void loadRatingSortKeys(ids)
      .then((entries) => {
        if (cancelled) return;
        setRatingRequest({
          key: ratingIdsKey,
          values: Object.fromEntries(entries),
          error: false,
        });
      })
      .catch(() => {
        if (cancelled) return;
        setRatingRequest({ key: ratingIdsKey, values: {}, error: true });
      });
    return () => {
      cancelled = true;
    };
  }, [ratingIdsKey, sort]);
  const items = useMemo(() => {
    const sorted = sortMenuItems(filteredItems, sort, {
      priceById,
      ratingById,
    });
    return sort === 'default' ? moveFavoritesFirst(sorted, favorites) : sorted;
  }, [favorites, filteredItems, priceById, ratingById, sort]);
  const marqueeCardId = focusedCardId ?? items[0]?.item.id ?? null;
  const onViewableItemsChanged = useCallback(
    ({ viewableItems }: { viewableItems: ViewToken<CatalogItem>[] }) => {
      const firstVisibleId = viewableItems.find((token) => token.isViewable)
        ?.item.item.id;
      setFocusedCardId(firstVisibleId ?? null);
    },
    [],
  );

  const cartRows = useMemo(
    () =>
      cartLines
        .map((line) => {
          const entry = (catalog.data?.items ?? []).find(
            (candidate) => candidate.item.id === line.menuItemId,
          );
          const regular = entry
            ? Number(activePrice(entry, outletId)?.price ?? 0)
            : 0;
          const itemOffer =
            entry?.item.id && Number.isFinite(regular)
              ? selectItemOffer(
                  offers.data?.content ?? [],
                  entry.item.id,
                  regular,
                )
              : undefined;
          const price = itemOffer?.offerPrice ?? regular;
          return entry ? { ...line, entry, price } : null;
        })
        .filter((row): row is NonNullable<typeof row> => Boolean(row)),
    [cartLines, catalog.data?.items, offers.data?.content, outletId],
  );
  const cartQuantity = cartRows.reduce((total, row) => total + row.quantity, 0);
  const cartTotal = cartRows.reduce(
    (total, row) => total + row.price * row.quantity,
    0,
  );

  return (
    <ScreenBackground source={catalogAssets.menuBackground}>
      <View style={styles.root}>
        <CommerceHeader
          outletIds={catalog.data?.outletIds ?? []}
          outlets={outlets.data ?? []}
          expanded={outletsOpen}
          compact={rtl}
          homeEnglishBranchCompact
          onToggleOutlet={() => setOutletsOpen((value) => !value)}
        />
        <CommerceStatus
          loading={catalog.isLoading}
          error={catalog.isError}
          onRetry={() => void catalog.refetch()}
        >
          <FlatList
            testID="menu-catalog-list"
            data={items}
            keyExtractor={(entry) => entry.item.id ?? ''}
            renderItem={({ item, index }) => (
              <CatalogCard
                entry={item}
                index={index}
                large
                titleScale={rtl ? 1 : 0.8}
                controlButtonScale={rtl ? 1 : 0.9}
                animateTitle={!listScrolling && item.item.id === marqueeCardId}
                itemOffer={
                  item.item.id
                    ? selectItemOffer(
                        offers.data?.content ?? [],
                        item.item.id,
                        Number(
                          activePrice(item, outletId)?.price ?? Number.NaN,
                        ),
                      )
                    : undefined
                }
              />
            )}
            onViewableItemsChanged={onViewableItemsChanged}
            viewabilityConfig={MENU_VIEWABILITY_CONFIG}
            onScrollBeginDrag={() => setListScrolling(true)}
            onScrollEndDrag={() => setListScrolling(false)}
            onMomentumScrollBegin={() => setListScrolling(true)}
            onMomentumScrollEnd={() => setListScrolling(false)}
            numColumns={2}
            initialNumToRender={MENU_LIST_VIRTUALIZATION.initialNumToRender}
            maxToRenderPerBatch={MENU_LIST_VIRTUALIZATION.maxToRenderPerBatch}
            updateCellsBatchingPeriod={
              MENU_LIST_VIRTUALIZATION.updateCellsBatchingPeriod
            }
            windowSize={MENU_LIST_VIRTUALIZATION.windowSize}
            // The filter/sort panels intentionally overflow the list header. Android's
            // native clipping removes that overflow when the header is virtualized,
            // which makes the opened controls appear to disappear. Keep clipping for
            // normal menu scrolling, but turn it off while an overflow panel is open.
            removeClippedSubviews={!filtersOpen && !sortOpen}
            bounces={false}
            contentContainerStyle={[
              styles.content,
              cartRows.length > 0 && {
                paddingBottom: getMenuContentCartPadding(cartRows.length),
              },
            ]}
            columnWrapperStyle={styles.gridRow}
            ListHeaderComponentStyle={styles.headerCell}
            ListHeaderComponent={
              <View style={styles.listHeader}>
                <View
                  style={[styles.search, !rtl && styles.searchEnglish]}
                  testID="menu-search-bar"
                >
                  <Image
                    source={catalogAssets.search}
                    style={styles.searchIcon}
                  />
                  <TextInput
                    testID="menu-search"
                    value={search}
                    onChangeText={setSearch}
                    placeholder={
                      rtl
                        ? 'لا تتعب نفسك، اكتب اللي تحتاجه واطلب.'
                        : 'Search the menu and order.'
                    }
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
                  ref={categoryScrollRef}
                  horizontal
                  testID="menu-category-carousel"
                  bounces={false}
                  overScrollMode="never"
                  onMomentumScrollEnd={(event) =>
                    recenterCategoryLoop(event.nativeEvent.contentOffset.x)
                  }
                  showsHorizontalScrollIndicator={false}
                  onContentSizeChange={(width) => initializeCategoryLoop(width)}
                  contentContainerStyle={styles.categoryRow}
                >
                  {Array.from(
                    { length: MENU_CATEGORY_LOOP_COPIES },
                    (_, copyIndex) => (
                      <View
                        key={`category-set-${copyIndex}`}
                        testID={`menu-category-loop-set-${copyIndex}`}
                        style={[
                          styles.categorySet,
                          rtl ? styles.categorySetRtl : styles.categorySetLtr,
                        ]}
                      >
                        <Pressable
                          accessibilityRole="button"
                          testID={
                            copyIndex === 1 ? 'menu-category-all' : undefined
                          }
                          onPress={() => setCategoryId(null)}
                          style={[
                            styles.category,
                            rtl
                              ? styles.categoryArabic
                              : styles.categoryEnglish,
                            categoryId === null && styles.selected,
                          ]}
                        >
                          <Image
                            source={catalogAssets.categories[0]}
                            style={styles.categoryIcon}
                          />
                          <Text
                            numberOfLines={1}
                            testID={
                              copyIndex === 1
                                ? 'menu-category-all-label'
                                : undefined
                            }
                            style={[
                              styles.categoryText,
                              !rtl && styles.categoryTextEnglish,
                            ]}
                          >
                            {rtl ? 'الكل' : 'All'}
                          </Text>
                        </Pressable>
                        {categoryOptions.map(({ definition, category }) => (
                          <Pressable
                            key={definition.key}
                            accessibilityRole="button"
                            testID={
                              copyIndex === 1
                                ? `menu-category-${definition.key}`
                                : undefined
                            }
                            onPress={() => setCategoryId(category.id ?? null)}
                            style={[
                              styles.category,
                              rtl
                                ? styles.categoryArabic
                                : styles.categoryEnglish,
                              categoryId === category.id && styles.selected,
                            ]}
                          >
                            <Image
                              source={
                                definition.iconUrl === null
                                  ? catalogAssets.categories[0]
                                  : { uri: definition.iconUrl }
                              }
                              style={styles.categoryIcon}
                            />
                            <Text
                              numberOfLines={1}
                              testID={
                                copyIndex === 1
                                  ? `menu-category-${definition.key}-label`
                                  : undefined
                              }
                              style={[
                                styles.categoryText,
                                !rtl && styles.categoryTextEnglish,
                              ]}
                            >
                              {rtl ? definition.ar : definition.en}
                            </Text>
                          </Pressable>
                        ))}
                      </View>
                    ),
                  )}
                </ScrollView>
                <View style={styles.actions}>
                  <Pressable
                    accessibilityRole="button"
                    accessibilityState={{ expanded: filtersOpen }}
                    onPress={() => setFiltersOpen((value) => !value)}
                    testID="menu-filter"
                    style={styles.action}
                  >
                    <ActionChevron
                      expanded={filtersOpen}
                      testID="menu-filter-chevron"
                    />
                    <Text style={styles.actionText}>
                      {rtl ? 'الفلاتر' : 'Filters'}
                    </Text>
                    <Image
                      source={catalogAssets.filter}
                      style={styles.actionIcon}
                    />
                  </Pressable>
                  <Pressable
                    accessibilityRole="button"
                    accessibilityState={{ expanded: sortOpen }}
                    onPress={() => setSortOpen((value) => !value)}
                    testID="menu-sort"
                    style={styles.action}
                  >
                    <ActionChevron
                      expanded={sortOpen}
                      testID="menu-sort-chevron"
                    />
                    <Text style={styles.actionText}>
                      {rtl ? 'ترتيب حسب' : 'Sort by'}
                    </Text>
                    <Image
                      source={catalogAssets.sort}
                      style={styles.actionIcon}
                    />
                  </Pressable>
                </View>
                {(filtersOpen || sortOpen) && (
                  <View pointerEvents="box-none" style={styles.panels}>
                    {filtersOpen && (
                      <View testID="filter-panel" style={styles.filterPanel}>
                        <View
                          style={[
                            styles.filterPanelHeader,
                            !rtl && styles.filterPanelHeaderEnglish,
                          ]}
                          testID="menu-filter-panel-header"
                        >
                          <Pressable
                            accessibilityLabel={
                              rtl
                                ? 'إعادة ضبط جميع الفلاتر'
                                : 'Reset all filters'
                            }
                            accessibilityRole="button"
                            accessibilityState={{ disabled: !filtersActive }}
                            disabled={!filtersActive}
                            onPress={resetFilters}
                            style={[
                              styles.resetFilters,
                              !filtersActive && styles.resetFiltersDisabled,
                            ]}
                            testID="menu-reset-filters"
                          >
                            <Text style={styles.resetFiltersText}>
                              {rtl ? 'إعادة' : 'Reset'}
                            </Text>
                          </Pressable>
                          <Text style={styles.panelTitle}>
                            {rtl ? 'السعر:' : 'Price:'}
                          </Text>
                        </View>
                        {priceOptions.map((option) => (
                          <PanelOption
                            key={option.id}
                            selected={priceBand === option.id}
                            label={rtl ? option.ar : option.en}
                            onPress={() => setPriceBand(option.id)}
                          />
                        ))}
                        <Text style={styles.panelTitle}>
                          {rtl ? 'الفئة:' : 'Category:'}
                        </Text>
                        {categoryOptions.map(({ definition, category }) => (
                          <PanelOption
                            key={definition.key}
                            selected={categoryId === category.id}
                            label={rtl ? definition.ar : definition.en}
                            onPress={() => setCategoryId(category.id ?? null)}
                          />
                        ))}
                        <Text style={styles.panelTitle}>
                          {rtl ? 'التفضيل الغذائي:' : 'Food preference:'}
                        </Text>
                        {preferenceOptions.map((option) => (
                          <PanelOption
                            key={option.id}
                            selected={foodPreference === option.id}
                            label={rtl ? option.ar : option.en}
                            onPress={() => setFoodPreference(option.id)}
                          />
                        ))}
                      </View>
                    )}
                    {sortOpen && (
                      <View testID="sort-panel" style={styles.sortPanel}>
                        {MENU_SORT_OPTIONS.map((option) => (
                          <Pressable
                            accessibilityRole="radio"
                            accessibilityState={{
                              selected: sort === option.id,
                            }}
                            key={option.id}
                            onPress={() => setSort(option.id)}
                            style={[
                              styles.sortOption,
                              sort === option.id && styles.panelSelected,
                            ]}
                            testID={`menu-sort-option-${option.id}`}
                          >
                            <Text
                              style={[
                                styles.sortText,
                                !rtl && styles.sortTextEnglish,
                              ]}
                            >
                              {rtl ? option.ar : option.en}
                            </Text>
                            <Image
                              source={catalogAssets.sortOptions[option.icon]}
                              style={styles.sortIcon}
                            />
                          </Pressable>
                        ))}
                        {sort === 'rating-high' && ratingsLoading ? (
                          <Text
                            style={styles.sortStatus}
                            testID="menu-sort-ratings-loading"
                          >
                            {rtl ? 'جارٍ تحميل التقييمات…' : 'Loading ratings…'}
                          </Text>
                        ) : null}
                        {sort === 'rating-high' && ratingsError ? (
                          <Text
                            accessibilityRole="alert"
                            style={styles.sortStatus}
                            testID="menu-sort-ratings-error"
                          >
                            {rtl
                              ? 'تعذر تحميل التقييمات من الخادم.'
                              : 'Ratings could not be loaded from the backend.'}
                          </Text>
                        ) : null}
                      </View>
                    )}
                  </View>
                )}
              </View>
            }
            ListEmptyComponent={
              <Text style={styles.empty}>
                {rtl ? 'لا توجد أصناف مطابقة.' : 'No matching items.'}
              </Text>
            }
          />
        </CommerceStatus>
        {cartRows.length > 0 && (
          <View
            testID="menu-cart-tray"
            style={[styles.cartTray, { bottom: getCartTrayBottom(height) }]}
          >
            {cartRows.map((row) => (
              <View
                key={row.key}
                testID={`menu-cart-row-${row.key}`}
                style={[styles.cartRow, !rtl && styles.cartRowEnglish]}
              >
                <Text
                  testID={`menu-cart-price-${row.key}`}
                  style={styles.cartPrice}
                >
                  {row.price.toFixed(0)}{' '}
                  <Text style={styles.currency}>{rtl ? 'ر.س' : 'SAR'}</Text>
                </Text>
                <View
                  testID={`menu-cart-counter-${row.key}`}
                  style={[
                    styles.cartCounter,
                    !rtl && styles.englishCounterOrder,
                  ]}
                >
                  <Pressable
                    accessibilityLabel="increase cart quantity"
                    onPress={() => setCartQuantity(row.key, row.quantity + 1)}
                    style={styles.cartCounterButton}
                  >
                    <Text style={styles.cartCounterButtonText}>+</Text>
                  </Pressable>
                  <Text style={styles.cartCounterQuantity}>{row.quantity}</Text>
                  <Pressable
                    accessibilityLabel="decrease cart quantity"
                    onPress={() => setCartQuantity(row.key, row.quantity - 1)}
                    style={styles.cartCounterMinus}
                  >
                    <Text style={styles.cartCounterMinusText}>−</Text>
                  </Pressable>
                </View>
                <Text
                  numberOfLines={1}
                  style={[
                    styles.cartRowName,
                    !rtl && styles.cartRowNameEnglish,
                  ]}
                  testID={`menu-cart-name-${row.key}`}
                >
                  {localizedItemName(row.entry.item, locale)}
                </Text>
              </View>
            ))}
            <Pressable
              accessibilityRole="button"
              onPress={() => router.push('/cart')}
              style={[styles.viewCart, !rtl && styles.viewCartEnglish]}
              testID="menu-view-cart"
            >
              <Image
                source={catalogAssets.cartBig}
                resizeMode="contain"
                style={[
                  styles.viewCartIcon,
                  !rtl && styles.viewCartIconEnglish,
                ]}
                testID="menu-view-cart-icon"
              />
              <View style={styles.viewCartCopy}>
                <Text style={styles.viewCartTitle}>
                  {rtl ? 'عرض السلة' : 'View cart'}
                </Text>
                <Text style={styles.viewCartMeta}>
                  {cartQuantity} {rtl ? 'أصناف' : 'items'}{' '}
                  <Text style={styles.viewCartTotal}>
                    {cartTotal.toFixed(0)}
                  </Text>{' '}
                  <Text style={styles.currency}>{rtl ? 'ر.س' : 'SAR'}</Text>
                </Text>
              </View>
            </Pressable>
          </View>
        )}
        <CommerceBottomNav active="menu" />
      </View>
    </ScreenBackground>
  );
}

function PanelOption({
  selected,
  label,
  onPress,
}: {
  selected: boolean;
  label: string;
  onPress(): void;
}) {
  return (
    <Pressable
      accessibilityLabel={label}
      accessibilityRole="button"
      accessibilityState={{ selected }}
      onPress={onPress}
      style={[styles.panelOption, selected && styles.panelSelected]}
    >
      <Text style={styles.filterText}>{label}</Text>
    </Pressable>
  );
}

const shadow = {
  shadowColor: '#18251E',
  shadowOffset: { width: 0, height: 4 },
  shadowOpacity: 0.27,
  shadowRadius: 6,
  elevation: 6,
} as const;
const styles = StyleSheet.create({
  root: { flex: 1 },
  content: { paddingBottom: 24 },
  headerCell: { zIndex: 20, overflow: 'visible' },
  listHeader: { position: 'relative', zIndex: 20, overflow: 'visible' },
  search: {
    minHeight: 46,
    marginHorizontal: 18,
    borderRadius: 24,
    backgroundColor: '#E6F0EA',
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: 14,
    ...shadow,
  },
  searchEnglish: { minHeight: 50.6 },
  searchIcon: { width: 32, height: 32 },
  searchInput: {
    flex: 1,
    color: '#08764F',
    fontSize: 17,
    paddingHorizontal: 10,
  },
  categoryRow: { paddingVertical: 12 },
  categorySet: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: 7,
    gap: 6,
  },
  categorySetLtr: { direction: 'ltr' },
  categorySetRtl: { direction: 'rtl' },
  category: {
    marginHorizontal: 3,
    minHeight: 42,
    borderRadius: 21,
    backgroundColor: '#E6F0EA',
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    ...shadow,
  },
  categoryArabic: { width: 102, paddingHorizontal: 8 },
  categoryEnglish: { paddingHorizontal: 13 },
  selected: { borderWidth: 2.25, borderColor: '#08764F' },
  categoryIcon: { width: 29, height: 29 },
  categoryText: { color: '#08764F', fontSize: 19.5 },
  categoryTextEnglish: {
    flexShrink: 0,
    fontSize: 13.65,
    lineHeight: 16.38,
  },
  actions: {
    direction: 'ltr',
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingHorizontal: 24,
    marginTop: 6,
    marginBottom: 11,
  },
  action: {
    minHeight: 32,
    minWidth: 95,
    paddingHorizontal: 8,
    borderRadius: 17,
    backgroundColor: '#E6F0EA',
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 5,
    ...shadow,
  },
  actionIcon: { width: 22, height: 22 },
  actionText: { color: '#08764F', fontSize: 15 },
  actionChevronSlot: {
    width: 22,
    height: 22,
    alignItems: 'center',
    justifyContent: 'center',
  },
  actionChevron: {
    width: 10,
    height: 10,
    borderRightWidth: 2.5,
    borderBottomWidth: 2.5,
    borderColor: '#08764F',
    transform: [{ rotate: '45deg' }],
  },
  actionChevronExpanded: { transform: [{ rotate: '225deg' }] },
  panels: {
    position: 'absolute',
    top: 148,
    left: 0,
    right: 0,
    minHeight: 10,
    direction: 'ltr',
    zIndex: 50,
  },
  filterPanel: {
    position: 'absolute',
    left: 24,
    width: '43%',
    paddingHorizontal: 12,
    paddingVertical: 9,
    borderRadius: 19,
    backgroundColor: '#EAF2ED',
    ...shadow,
  },
  filterPanelHeader: {
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 6,
  },
  filterPanelHeaderEnglish: { flexDirection: 'row-reverse' },
  resetFilters: {
    minWidth: 50,
    minHeight: 28,
    paddingHorizontal: 9,
    borderRadius: 14,
    backgroundColor: '#D5E6DC',
    alignItems: 'center',
    justifyContent: 'center',
  },
  resetFiltersDisabled: { opacity: 0.45 },
  resetFiltersText: { color: '#08764F', fontSize: 13, textAlign: 'center' },
  sortPanel: {
    position: 'absolute',
    right: 24,
    width: '29%',
    padding: 8,
    borderRadius: 19,
    backgroundColor: '#EAF2ED',
    ...shadow,
  },
  panelTitle: {
    color: '#FF6554',
    fontSize: 17,
    textAlign: 'right',
    marginTop: 4,
    marginBottom: 1,
  },
  panelOption: {
    minHeight: 34,
    paddingHorizontal: 4,
    borderRadius: 17,
    alignItems: 'center',
    justifyContent: 'center',
  },
  panelSelected: { backgroundColor: '#D5E6DC', ...shadow },
  filterText: { color: '#08764F', fontSize: 15, textAlign: 'center' },
  sortOption: {
    minHeight: 42,
    paddingHorizontal: 3,
    borderRadius: 17,
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 3,
  },
  sortIcon: { width: 29, height: 29 },
  sortText: { flex: 1, color: '#FF6554', fontSize: 14, textAlign: 'right' },
  sortTextEnglish: { fontSize: 11.2 },
  sortStatus: {
    color: '#8E453D',
    fontSize: 12,
    textAlign: 'center',
    paddingVertical: 6,
  },
  gridRow: {
    justifyContent: 'space-between',
    paddingHorizontal: MENU_CARD_SHADOW_CLEARANCE.horizontal,
    marginBottom: MENU_CARD_SHADOW_CLEARANCE.vertical,
    zIndex: 1,
  },
  empty: { padding: 40, color: '#08764F', fontSize: 21, textAlign: 'center' },
  cartTray: {
    position: 'absolute',
    left: 18,
    right: 18,
    paddingTop: 14,
    paddingHorizontal: 15,
    paddingBottom: 11,
    borderRadius: 25,
    backgroundColor: '#E7F0EA',
    zIndex: 80,
    ...shadow,
  },
  cartRow: {
    height: 43,
    marginHorizontal: 14,
    marginBottom: -2,
    paddingHorizontal: 10,
    borderRadius: 16,
    backgroundColor: '#EAF2ED',
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
    ...shadow,
  },
  cartRowEnglish: { flexDirection: 'row-reverse' },
  cartPrice: { width: 67, color: '#FF6554', fontSize: 18, textAlign: 'left' },
  currency: { color: '#08764F', fontSize: 13 },
  cartCounter: {
    width: 88,
    height: 30,
    borderRadius: 15,
    backgroundColor: '#E7F0EA',
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 4,
    ...shadow,
  },
  englishCounterOrder: { flexDirection: 'row-reverse' },
  cartCounterButton: {
    width: 25,
    height: 25,
    borderRadius: 13,
    backgroundColor: '#08764F',
    alignItems: 'center',
    justifyContent: 'center',
  },
  cartCounterButtonText: { color: 'white', fontSize: 21, lineHeight: 23 },
  cartCounterQuantity: { color: '#111', fontSize: 17 },
  cartCounterMinus: { width: 23, alignItems: 'center' },
  cartCounterMinusText: { color: '#08764F', fontSize: 21, lineHeight: 23 },
  cartRowName: {
    flex: 1,
    marginLeft: 10,
    color: '#08764F',
    fontSize: 16,
    textAlign: 'right',
  },
  cartRowNameEnglish: {
    marginLeft: 0,
    marginRight: 10,
    textAlign: 'left',
    writingDirection: 'ltr',
  },
  viewCart: {
    minHeight: 76,
    marginTop: 6,
    borderRadius: 38,
    paddingHorizontal: 18,
    backgroundColor: '#08764F',
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
    ...shadow,
  },
  viewCartEnglish: { flexDirection: 'row-reverse' },
  viewCartIcon: { width: 78, height: 67 },
  viewCartIconEnglish: { transform: [{ scaleX: -1 }] },
  viewCartCopy: { flex: 1, alignItems: 'center' },
  viewCartTitle: { color: 'white', fontSize: 31, lineHeight: 36 },
  viewCartMeta: { color: 'white', fontSize: 17 },
  viewCartTotal: { color: '#FFC54A', fontSize: 20 },
});
