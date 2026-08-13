import { router } from 'expo-router';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  FlatList,
  Image,
  type NativeScrollEvent,
  type NativeSyntheticEvent,
  Pressable,
  ScrollView,
  StyleSheet,
  TextInput,
  useWindowDimensions,
  View,
} from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { getLocale } from '@/shared/i18n';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { CatalogCard } from './CatalogCard';
import {
  CommerceBottomNav,
  CommerceHeader,
  CommerceStatus,
} from './CommerceChrome';
import {
  localizedCategoryName,
  localizedItemName,
  type CatalogItem,
} from './catalog-api';
import { catalogAssets } from './assets';
import { useOutlets } from './use-outlets';
import { useCatalogContext } from './store';
import { useCatalog } from './use-catalog';
import { defaultOutlet } from './outlet-api';
import { useCartStore } from '@/features/cart/store';
import type { PublicMenuCategoryResponse } from '@/shared/api/generated/types.gen';

const HERO_ASPECT_RATIO = 2048 / 946;
const CATEGORY_WIDTH = 72;
const CATEGORY_GAP = 10;
const ITEM_WIDTH = 88;
const ITEM_GAP = 8;
const LOOP_COPIES = [0, 1, 2] as const;
type LoopedCatalogItem = { copy: number; entry: CatalogItem; index: number };

export function getCategoryIconIndex(
  category: PublicMenuCategoryResponse,
): number {
  const name =
    `${category.nameEn ?? ''} ${category.displayName ?? ''} ${category.nameAr ?? ''}`.toLocaleLowerCase();
  if (/dessert|sweet|cake|حلويات|حلى/.test(name)) return 5;
  if (/drink|juice|beverage|coffee|مشروب|عصير|قهوة/.test(name)) return 3;
  if (/salad|appetizer|سلط|مقبل/.test(name)) return 1;
  if (/sandwich|burger|ساند|برجر/.test(name)) return 2;
  if (
    /main dish|meal|grill|stew|chicken|meat|أطباق|وجب|مشوي|إيدام|دجاج|لحوم/.test(
      name,
    )
  )
    return 4;
  return 0;
}

const wrapIndex = (index: number, count: number) =>
  ((index % count) + count) % count;
export const getLoopedOffset = (offset: number, setSpan: number) =>
  setSpan <= 0 || (offset >= setSpan && offset < setSpan * 2)
    ? offset
    : setSpan + wrapIndex(offset, setSpan);
export const getHeroIndex = (
  offset: number,
  step: number,
  count: number,
  rtl: boolean,
) => {
  if (step <= 0 || count <= 0) return 0;
  const physicalIndex = wrapIndex(Math.round(offset / step), count);
  return rtl ? count - 1 - physicalIndex : physicalIndex;
};
export const getHeroInitialOffset = (
  setSpan: number,
  step: number,
  count: number,
  rtl: boolean,
) => setSpan + (rtl ? Math.max(0, count - 1) * step : 0);

function useInfiniteScroller(setSpan: number, initialOffset = setSpan) {
  const ref = useRef<ScrollView>(null);
  const initialized = useRef(false);
  useEffect(() => {
    initialized.current = false;
  }, [initialOffset, setSpan]);
  const initialize = useCallback(() => {
    if (setSpan <= 0 || initialized.current) return;
    initialized.current = true;
    ref.current?.scrollTo({ x: initialOffset, animated: false });
  }, [initialOffset, setSpan]);
  const recenter = useCallback(
    (offset: number) => {
      const centeredOffset = getLoopedOffset(offset, setSpan);
      if (centeredOffset === offset) return offset;
      ref.current?.scrollTo({ x: centeredOffset, animated: false });
      return centeredOffset;
    },
    [setSpan],
  );
  return [ref, initialize, recenter] as const;
}

function useInfiniteListScroller(setSpan: number) {
  const ref = useRef<FlatList<LoopedCatalogItem>>(null);
  const initialized = useRef(false);
  useEffect(() => {
    initialized.current = false;
  }, [setSpan]);
  const initialize = useCallback(() => {
    if (setSpan <= 0 || initialized.current) return;
    initialized.current = true;
    ref.current?.scrollToOffset({ offset: setSpan, animated: false });
  }, [setSpan]);
  const recenter = useCallback(
    (offset: number) => {
      const centeredOffset = getLoopedOffset(offset, setSpan);
      if (centeredOffset === offset) return offset;
      ref.current?.scrollToOffset({ offset: centeredOffset, animated: false });
      return centeredOffset;
    },
    [setSpan],
  );
  return [ref, initialize, recenter] as const;
}

export function HomeScreen() {
  const locale = getLocale();
  const rtl = locale === 'ar';
  const catalog = useCatalog();
  const outlets = useOutlets();
  const [outletsOpen, setOutletsOpen] = useState(false);
  const [search, setSearch] = useState('');
  const [activeOffer, setActiveOffer] = useState(0);
  const outletId = useCatalogContext((state) => state.outletId);
  const selectOutlet = useCatalogContext((state) => state.selectOutlet);
  const setCartContext = useCartStore((state) => state.setContext);
  const { width } = useWindowDimensions();
  const offerWidth = Math.min(width * 0.84, 360);
  const offerGap = 12;
  const offerStep = offerWidth + offerGap;
  const offerSlides = [
    catalogAssets.hero[0],
    catalogAssets.hero[1],
    catalogAssets.hero[2],
    catalogAssets.hero[0],
    catalogAssets.hero[1],
  ];
  const displayedOfferSlides = rtl ? [...offerSlides].reverse() : offerSlides;
  const heroSetSpan = offerSlides.length * offerStep;
  const [heroScrollRef, initializeHeroLoop, recenterHeroLoop] =
    useInfiniteScroller(
      heroSetSpan,
      getHeroInitialOffset(heroSetSpan, offerStep, offerSlides.length, rtl),
    );
  const [categoryScrollRef, initializeCategoryLoop, recenterCategoryLoop] =
    useInfiniteScroller(
      (1 + (catalog.data?.categories.length ?? 0)) *
        (CATEGORY_WIDTH + CATEGORY_GAP),
    );
  useEffect(() => {
    const outlet = defaultOutlet(outlets.data ?? []);
    if (!outletId && outlet) {
      selectOutlet(outlet.id);
      setCartContext(outlet.id, 'MOBILE_PICKUP');
    }
  }, [outletId, outlets.data, selectOutlet, setCartContext]);
  const visibleItems = useMemo(
    () =>
      (catalog.data?.items ?? []).filter((entry) =>
        localizedItemName(entry.item, locale)
          .toLowerCase()
          .includes(search.trim().toLowerCase()),
      ),
    [catalog.data?.items, locale, search],
  );
  const mostOrderedItems = useMemo(
    () =>
      LOOP_COPIES.flatMap((copy) =>
        visibleItems.map((entry, index) => ({ copy, entry, index })),
      ),
    [visibleItems],
  );
  const fastestItems = useMemo(() => {
    const sorted = [...visibleItems].sort(
      (a, b) =>
        (a.item.estimatedPrepMinutes ?? 999) -
        (b.item.estimatedPrepMinutes ?? 999),
    );
    return LOOP_COPIES.flatMap((copy) =>
      sorted.map((entry, index) => ({ copy, entry, index })),
    );
  }, [visibleItems]);
  const [
    mostOrderedScrollRef,
    initializeMostOrderedLoop,
    recenterMostOrderedLoop,
  ] = useInfiniteListScroller(visibleItems.length * (ITEM_WIDTH + ITEM_GAP));
  const [fastestScrollRef, initializeFastestLoop, recenterFastestLoop] =
    useInfiniteListScroller(visibleItems.length * (ITEM_WIDTH + ITEM_GAP));
  const updateOffer = (event: NativeSyntheticEvent<NativeScrollEvent>) => {
    const centeredOffset = recenterHeroLoop(event.nativeEvent.contentOffset.x);
    setActiveOffer(
      getHeroIndex(centeredOffset, offerStep, offerSlides.length, rtl),
    );
  };
  return (
    <ScreenBackground source={catalogAssets.homeBackground}>
      <View style={styles.root}>
        <CommerceHeader
          outlets={outlets.data ?? []}
          outletIds={catalog.data?.outletIds ?? []}
          expanded={outletsOpen}
          onToggleOutlet={() => setOutletsOpen((value) => !value)}
        />
        <CommerceStatus
          loading={catalog.isLoading}
          error={catalog.isError}
          onRetry={() => void catalog.refetch()}
        >
          <ScrollView bounces={false} contentContainerStyle={styles.content}>
            <View style={styles.search}>
              <Image source={catalogAssets.search} style={styles.searchIcon} />
              <TextInput
                testID="catalog-search"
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
              ref={heroScrollRef}
              horizontal
              bounces={false}
              overScrollMode="never"
              disableIntervalMomentum
              style={[
                styles.offerScroller,
                rtl ? styles.offerRtl : styles.offerLtr,
              ]}
              decelerationRate="fast"
              onContentSizeChange={initializeHeroLoop}
              onMomentumScrollEnd={updateOffer}
              showsHorizontalScrollIndicator={false}
              snapToInterval={offerStep}
              snapToAlignment="start"
              contentContainerStyle={[
                styles.offers,
                rtl ? styles.offerRtl : styles.offerLtr,
                { paddingHorizontal: (width - offerWidth) / 2 - offerGap / 2 },
              ]}
              testID="home-offer-carousel"
            >
              {LOOP_COPIES.flatMap((copy) =>
                displayedOfferSlides.map((source, displayIndex) => {
                  const offerIndex = rtl
                    ? offerSlides.length - 1 - displayIndex
                    : displayIndex;
                  return (
                    <Pressable
                      accessible={copy === 1}
                      accessibilityRole="button"
                      accessibilityLabel={
                        rtl
                          ? `عرض ${offerIndex + 1} من ${offerSlides.length}`
                          : `Offer ${offerIndex + 1} of ${offerSlides.length}`
                      }
                      key={`${copy}-${displayIndex}`}
                      testID={
                        copy === 1 ? `home-offer-${offerIndex}` : undefined
                      }
                      onPress={() =>
                        visibleItems[
                          offerIndex % Math.max(visibleItems.length, 1)
                        ]?.item.id &&
                        router.push(
                          `/menu/items/${visibleItems[offerIndex % visibleItems.length]!.item.id}`,
                        )
                      }
                      style={[styles.heroWrap, { width: offerWidth }]}
                    >
                      <View style={styles.heroClip}>
                        <Image
                          testID={
                            copy === 1
                              ? `home-offer-image-${offerIndex}`
                              : undefined
                          }
                          source={source}
                          resizeMode="cover"
                          style={styles.hero}
                        />
                      </View>
                    </Pressable>
                  );
                }),
              )}
            </ScrollView>
            <View
              testID="home-offer-indicators"
              style={[styles.dots, rtl && styles.dotsRtl]}
            >
              {Array.from({ length: offerSlides.length }, (_, index) => (
                <View
                  key={index}
                  testID={`home-offer-dot-${index}`}
                  style={[
                    styles.dot,
                    index === activeOffer && styles.dotActive,
                  ]}
                />
              ))}
            </View>
            <View
              style={[
                styles.sectionRow,
                rtl ? styles.sectionEnd : styles.sectionStart,
              ]}
            >
              <Text style={styles.section}>
                {rtl ? 'الأقسام:' : 'Categories'}
              </Text>
            </View>
            <ScrollView
              ref={categoryScrollRef}
              horizontal
              testID="home-category-carousel"
              onContentSizeChange={initializeCategoryLoop}
              onMomentumScrollEnd={(event) =>
                recenterCategoryLoop(event.nativeEvent.contentOffset.x)
              }
              showsHorizontalScrollIndicator={false}
              style={rtl ? styles.horizontalRtl : styles.horizontalLtr}
              contentContainerStyle={[
                styles.categories,
                rtl ? styles.horizontalRtl : styles.horizontalLtr,
              ]}
            >
              {LOOP_COPIES.flatMap((copy) => [
                <Pressable
                  accessible={copy === 1}
                  accessibilityRole="button"
                  key={`${copy}-all`}
                  testID={copy === 1 ? 'home-category-all' : undefined}
                  onPress={() => router.push('/menu')}
                  style={styles.category}
                >
                  <Image
                    source={catalogAssets.categories[0]}
                    style={styles.categoryIcon}
                  />
                  <Text numberOfLines={2} style={styles.categoryText}>
                    {rtl ? 'الكل' : 'All'}
                  </Text>
                </Pressable>,
                ...(catalog.data?.categories ?? []).map((category) => (
                  <Pressable
                    accessible={copy === 1}
                    key={`${copy}-${category.id}`}
                    accessibilityRole="button"
                    testID={
                      copy === 1 ? `home-category-${category.id}` : undefined
                    }
                    onPress={() =>
                      category.id &&
                      router.push({
                        pathname: '/menu',
                        params: { categoryId: category.id },
                      } as never)
                    }
                    style={styles.category}
                  >
                    <Image
                      testID={
                        copy === 1
                          ? `home-category-icon-${category.id}`
                          : undefined
                      }
                      source={
                        catalogAssets.categories[getCategoryIconIndex(category)]
                      }
                      style={styles.categoryIcon}
                    />
                    <Text numberOfLines={2} style={styles.categoryText}>
                      {localizedCategoryName(category, locale)}
                    </Text>
                  </Pressable>
                )),
              ])}
            </ScrollView>
            <View
              style={[
                styles.sectionRow,
                rtl ? styles.sectionEnd : styles.sectionStart,
              ]}
            >
              <Text style={styles.section}>
                {rtl ? 'الأكثر طلباً!' : 'Most ordered'}
              </Text>
              <Image source={catalogAssets.fire} style={styles.sectionIcon} />
            </View>
            <FlatList
              ref={mostOrderedScrollRef}
              horizontal
              testID="home-most-ordered-carousel"
              data={mostOrderedItems}
              keyExtractor={({ copy, entry }) => `${copy}-${entry.item.id}`}
              renderItem={({ item: { copy, entry, index } }) => (
                <View
                  style={styles.itemSlot}
                  importantForAccessibility={
                    copy === 1 ? 'auto' : 'no-hide-descendants'
                  }
                >
                  <CatalogCard entry={entry} index={index} compact />
                </View>
              )}
              initialScrollIndex={visibleItems.length || undefined}
              initialNumToRender={8}
              maxToRenderPerBatch={8}
              windowSize={5}
              removeClippedSubviews={false}
              getItemLayout={(_, index) => ({
                length: ITEM_WIDTH + ITEM_GAP,
                offset: (ITEM_WIDTH + ITEM_GAP) * index,
                index,
              })}
              onContentSizeChange={initializeMostOrderedLoop}
              onMomentumScrollEnd={(event) =>
                recenterMostOrderedLoop(event.nativeEvent.contentOffset.x)
              }
              showsHorizontalScrollIndicator={false}
              style={rtl ? styles.horizontalRtl : styles.horizontalLtr}
              contentContainerStyle={[
                styles.items,
                rtl ? styles.horizontalRtl : styles.horizontalLtr,
              ]}
            />
            <View
              style={[
                styles.sectionRow,
                rtl ? styles.sectionEnd : styles.sectionStart,
              ]}
            >
              <Text style={styles.section}>
                {rtl ? 'الأسرع تحضيراً!' : 'Fastest to prepare'}
              </Text>
              <Image source={catalogAssets.fire} style={styles.sectionIcon} />
            </View>
            <FlatList
              ref={fastestScrollRef}
              horizontal
              testID="home-fastest-carousel"
              data={fastestItems}
              keyExtractor={({ copy, entry }) => `${copy}-${entry.item.id}`}
              renderItem={({ item: { copy, entry, index } }) => (
                <View
                  style={styles.itemSlot}
                  importantForAccessibility={
                    copy === 1 ? 'auto' : 'no-hide-descendants'
                  }
                >
                  <CatalogCard entry={entry} index={index + 1} compact />
                </View>
              )}
              initialScrollIndex={visibleItems.length || undefined}
              initialNumToRender={8}
              maxToRenderPerBatch={8}
              windowSize={5}
              removeClippedSubviews={false}
              getItemLayout={(_, index) => ({
                length: ITEM_WIDTH + ITEM_GAP,
                offset: (ITEM_WIDTH + ITEM_GAP) * index,
                index,
              })}
              onContentSizeChange={initializeFastestLoop}
              onMomentumScrollEnd={(event) =>
                recenterFastestLoop(event.nativeEvent.contentOffset.x)
              }
              showsHorizontalScrollIndicator={false}
              style={rtl ? styles.horizontalRtl : styles.horizontalLtr}
              contentContainerStyle={[
                styles.items,
                rtl ? styles.horizontalRtl : styles.horizontalLtr,
              ]}
            />
            {!visibleItems.length && (
              <Text style={styles.empty}>
                {rtl ? 'لا توجد نتائج مطابقة.' : 'No matching items.'}
              </Text>
            )}
          </ScrollView>
        </CommerceStatus>
        <CommerceBottomNav active="home" />
      </View>
    </ScreenBackground>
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
  content: { paddingBottom: 22 },
  search: {
    minHeight: 58,
    marginHorizontal: 18,
    borderRadius: 29,
    backgroundColor: '#E6F0EA',
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    paddingHorizontal: 14,
    ...shadow,
  },
  searchIcon: { width: 40, height: 40 },
  searchInput: {
    flex: 1,
    color: '#08764F',
    fontSize: 18,
    paddingHorizontal: 10,
  },
  offerScroller: { overflow: 'visible' },
  offerLtr: { direction: 'ltr' },
  offerRtl: { direction: 'rtl' },
  offers: { alignItems: 'center', paddingTop: 16, paddingBottom: 18 },
  heroWrap: {
    aspectRatio: HERO_ASPECT_RATIO,
    marginHorizontal: 6,
    borderRadius: 28,
    overflow: 'visible',
    backgroundColor: '#FFF',
    shadowColor: '#18251E',
    shadowOffset: { width: 0, height: 7 },
    shadowOpacity: 0.33,
    shadowRadius: 10,
    elevation: 10,
  },
  heroClip: {
    width: '100%',
    height: '100%',
    borderRadius: 28,
    overflow: 'hidden',
  },
  hero: { width: '100%', height: '100%' },
  dots: {
    height: 34,
    flexDirection: 'row',
    direction: 'ltr',
    justifyContent: 'center',
    alignItems: 'center',
    gap: 12,
  },
  dotsRtl: { flexDirection: 'row-reverse' },
  dot: {
    width: 12,
    height: 12,
    borderRadius: 6,
    backgroundColor: '#DCE9E2',
    ...shadow,
  },
  dotActive: { backgroundColor: '#08764F' },
  sectionRow: {
    width: '100%',
    minHeight: 38,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    gap: 4,
    paddingHorizontal: 18,
  },
  sectionEnd: { justifyContent: 'flex-end' },
  sectionStart: { justifyContent: 'flex-start' },
  section: { color: '#FF6554', fontSize: 22 },
  sectionIcon: { width: 25, height: 25 },
  horizontalLtr: { direction: 'ltr' },
  horizontalRtl: { direction: 'rtl' },
  categories: { paddingHorizontal: 18, paddingVertical: 10, gap: CATEGORY_GAP },
  category: {
    width: CATEGORY_WIDTH,
    minHeight: 98,
    borderRadius: 20,
    backgroundColor: '#E4EEE8',
    alignItems: 'center',
    justifyContent: 'center',
    padding: 6,
    ...shadow,
  },
  categoryIcon: { width: 48, height: 48 },
  categoryText: {
    color: '#08764F',
    fontSize: 15,
    lineHeight: 18,
    textAlign: 'center',
  },
  items: { paddingHorizontal: 14, paddingVertical: 7, gap: ITEM_GAP },
  itemSlot: { width: ITEM_WIDTH },
  empty: { color: '#08764F', fontSize: 20, textAlign: 'center', padding: 30 },
});
