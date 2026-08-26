import { router } from 'expo-router';
import { useEffect, useMemo, useState } from 'react';
import { Image as ExpoImage } from 'expo-image';
import Animated, {
  type SharedValue,
  useAnimatedStyle,
  useSharedValue,
} from 'react-native-reanimated';
import {
  Image,
  Pressable,
  ScrollView,
  StyleSheet,
  useWindowDimensions,
  View,
} from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { AppTextInput as TextInput } from '@/shared/ui/AppTextInput';
import { getLocale } from '@/shared/i18n';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { CatalogCard } from './CatalogCard';
import {
  CommerceBottomNav,
  CommerceHeader,
  CommerceStatus,
} from './CommerceChrome';
import {
  activePrice,
  localizedItemName,
  matchesLocalizedItemSearch,
} from './catalog-api';
import { catalogAssets } from './assets';
import {
  definitionForCategory,
  orderedCatalogCategories,
} from './category-config';
import { useOutlets } from './use-outlets';
import { useCatalogContext } from './store';
import { useCatalog } from './use-catalog';
import { useHeroImages } from './use-hero-images';
import { defaultOutlet } from './outlet-api';
import { getCartTrayBottom } from './cart-tray-layout';
import { useCartStore } from '@/features/cart/store';
import { selectItemOffer } from '@/features/commerce/item-offers';
import { usePublicOffers } from '@/features/commerce/use-public-offers';
import type { PublicMenuCategoryResponse } from '@/shared/api/generated/types.gen';
import { CircularRail } from './CircularRail';

const HERO_ASPECT_RATIO = 2048 / 946;
const CATEGORY_WIDTH = 72;
const CATEGORY_GAP = 10;
const ITEM_WIDTH = 88;
const ITEM_GAP = 8;
const HOME_CAROUSEL_ITEM_LIMIT = 8;
export function getHomeCarouselPreview<T>(items: readonly T[]): T[] {
  return items.slice(0, HOME_CAROUSEL_ITEM_LIMIT);
}

export function getCategoryIconSource(
  category: PublicMenuCategoryResponse,
): { readonly uri: string } | (typeof catalogAssets.categories)[0] {
  const iconUrl = definitionForCategory(category).iconUrl;
  return iconUrl === null ? catalogAssets.categories[0] : { uri: iconUrl };
}

export function getHeroVerticalOffset(screenHeight: number): number {
  return screenHeight * 0.02;
}

export function getCategorySectionVerticalOffset(screenHeight: number): number {
  return screenHeight * -0.02;
}

export function getHeroWidth(screenWidth: number, rtl: boolean): number {
  const baseWidth = Math.min(screenWidth * 0.84, 360);
  return rtl ? baseWidth * 1.1 : baseWidth;
}

export function getHeroLeadingInset(
  screenWidth: number,
  heroWidth: number,
  outerGap: number,
): number {
  return (screenWidth - heroWidth) / 2 - outerGap / 2;
}

function HeroDot({
  activeIndex,
  index,
}: {
  activeIndex: SharedValue<number>;
  index: number;
}) {
  const activeStyle = useAnimatedStyle(() => ({
    backgroundColor: activeIndex.value === index ? '#08764F' : '#DCE9E2',
  }));
  return (
    <Animated.View
      testID={`home-offer-dot-${index}`}
      style={[styles.dot, activeStyle]}
    />
  );
}

export function HomeScreen() {
  const locale = getLocale();
  const rtl = locale === 'ar';
  const catalog = useCatalog();
  const heroImages = useHeroImages();
  const offers = usePublicOffers();
  const outlets = useOutlets();
  const [outletsOpen, setOutletsOpen] = useState(false);
  const [search, setSearch] = useState('');
  const activeOffer = useSharedValue(0);
  const outletId = useCatalogContext((state) => state.outletId);
  const selectOutlet = useCatalogContext((state) => state.selectOutlet);
  const cartLines = useCartStore((state) => state.lines);
  const setCartContext = useCartStore((state) => state.setContext);
  const setCartQuantity = useCartStore((state) => state.setQuantity);
  const { width, height } = useWindowDimensions();
  const offerWidth = getHeroWidth(width, rtl);
  const offerGap = 12;
  const offerRailHeight = offerWidth / HERO_ASPECT_RATIO + (rtl ? 18 : 34);
  const offerSlides = heroImages.data ?? [];
  const homeCategories = useMemo(
    () => orderedCatalogCategories(catalog.data?.categories ?? []),
    [catalog.data?.categories],
  );
  const categoryEntries = useMemo(
    () => [null, ...homeCategories],
    [homeCategories],
  );
  useEffect(() => {
    const outlet = defaultOutlet(outlets.data ?? []);
    if (!outletId && outlet) {
      selectOutlet(outlet.id);
      setCartContext(outlet.id, 'MOBILE_PICKUP');
    }
  }, [outletId, outlets.data, selectOutlet, setCartContext]);
  const homeItems = useMemo(
    () => catalog.data?.items ?? [],
    [catalog.data?.items],
  );
  const searchResults = useMemo(
    () =>
      (catalog.data?.items ?? []).filter((entry) =>
        matchesLocalizedItemSearch(entry, search, locale),
      ),
    [catalog.data?.items, locale, search],
  );
  const hasSearchQuery = search.trim().length > 0;
  const visibleSearchResults = searchResults.slice(0, 3);
  const cartRows = useMemo(
    () =>
      cartLines
        .map((line) => {
          const entry = homeItems.find(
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
    [cartLines, homeItems, offers.data?.content, outletId],
  );
  const cartQuantity = cartRows.reduce((total, row) => total + row.quantity, 0);
  const cartTotal = cartRows.reduce(
    (total, row) => total + row.price * row.quantity,
    0,
  );
  const mostOrderedEntries = useMemo(
    () => getHomeCarouselPreview(homeItems),
    [homeItems],
  );
  const fastestEntries = useMemo(
    () =>
      getHomeCarouselPreview(
        [...homeItems].sort(
          (a, b) =>
            (a.item.estimatedPrepMinutes ?? 999) -
            (b.item.estimatedPrepMinutes ?? 999),
        ),
      ),
    [homeItems],
  );
  return (
    <ScreenBackground source={catalogAssets.homeBackground}>
      <View style={styles.root}>
        <CommerceHeader
          outlets={outlets.data ?? []}
          outletIds={catalog.data?.outletIds ?? []}
          expanded={outletsOpen}
          homeEnglishBranchCompact
          onToggleOutlet={() => setOutletsOpen((value) => !value)}
        />
        <CommerceStatus
          loading={catalog.isLoading || heroImages.isLoading}
          error={catalog.isError || heroImages.isError}
          onRetry={() => {
            void catalog.refetch();
            void heroImages.refetch();
          }}
        >
          <ScrollView
            testID="home-scroll"
            bounces={false}
            keyboardDismissMode="on-drag"
            keyboardShouldPersistTaps="handled"
            contentContainerStyle={[
              styles.content,
              cartRows.length > 0 && styles.contentWithCartTray,
            ]}
          >
            <View style={styles.searchLayer} testID="home-search-layer">
              <View
                accessibilityRole="search"
                testID="home-search-bar"
                style={[styles.search, !rtl && styles.searchEnglish]}
              >
                <Image
                  accessible={false}
                  source={catalogAssets.search}
                  style={[styles.searchIcon, !rtl && styles.searchIconEnglish]}
                  testID="home-search-icon"
                />
                <TextInput
                  testID="catalog-search"
                  accessibilityLabel={
                    rtl ? 'البحث في قائمة الطعام' : 'Search the menu'
                  }
                  value={search}
                  onChangeText={setSearch}
                  returnKeyType="search"
                  enterKeyHint="search"
                  autoCapitalize="none"
                  autoCorrect={false}
                  spellCheck={false}
                  clearButtonMode="never"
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
                {search.length > 0 && (
                  <Pressable
                    accessibilityRole="button"
                    accessibilityLabel={rtl ? 'مسح البحث' : 'Clear search'}
                    hitSlop={10}
                    onPress={() => setSearch('')}
                    testID="home-search-clear"
                    style={styles.searchClear}
                  >
                    <Text style={styles.searchClearText}>×</Text>
                  </Pressable>
                )}
              </View>
              {hasSearchQuery && (
                <View
                  accessibilityLiveRegion="polite"
                  style={styles.searchResults}
                  testID="home-search-results"
                >
                  {visibleSearchResults.map((entry) => {
                    const itemId = entry.item.id;
                    const itemName = localizedItemName(entry.item, locale);
                    return (
                      <Pressable
                        accessibilityLabel={itemName}
                        accessibilityRole="button"
                        key={itemId}
                        onPress={() =>
                          itemId &&
                          router.push({
                            pathname: '/menu/items/[id]',
                            params: { id: itemId, returnTo: 'menu' },
                          } as never)
                        }
                        style={styles.searchResult}
                        testID={`home-search-result-${itemId}`}
                      >
                        <Text numberOfLines={1} style={styles.searchResultName}>
                          {itemName}
                        </Text>
                      </Pressable>
                    );
                  })}
                  {searchResults.length === 0 && (
                    <Text style={styles.searchEmpty}>
                      {rtl ? 'لا توجد نتائج مطابقة.' : 'No matching items.'}
                    </Text>
                  )}
                </View>
              )}
            </View>
            <CircularRail
              data={offerSlides}
              height={offerRailHeight}
              itemStep={width}
              keyExtractor={(source) => source.id}
              leadingInset={getHeroLeadingInset(width, offerWidth, offerGap)}
              activeIndex={activeOffer}
              pagingEnabled
              rtl={rtl}
              style={[
                styles.offerScroller,
                { marginTop: getHeroVerticalOffset(height) },
              ]}
              testID="home-offer-carousel"
              viewportWidth={width}
              renderItem={(source, offerIndex) => (
                <View
                  accessible
                  accessibilityRole="image"
                  accessibilityLabel={source.altText}
                  testID={`home-offer-${offerIndex}`}
                  style={[
                    styles.heroWrap,
                    rtl ? styles.heroWrapArabic : styles.heroWrapEnglish,
                    { width: offerWidth },
                  ]}
                >
                  <View style={styles.heroClip}>
                    <ExpoImage
                      testID={`home-offer-image-${offerIndex}`}
                      source={{
                        uri: source.imageUrl,
                        cacheKey: source.imageUrl,
                        width: Math.ceil(offerWidth),
                        height: Math.ceil(offerWidth / HERO_ASPECT_RATIO),
                      }}
                      recyclingKey={source.id}
                      cachePolicy="memory-disk"
                      allowDownscaling
                      decodeFormat="rgb"
                      contentFit="cover"
                      transition={0}
                      style={styles.hero}
                    />
                  </View>
                </View>
              )}
            />
            <View
              testID="home-offer-indicators"
              style={[
                styles.dots,
                rtl && styles.dotsArabic,
                rtl && styles.dotsRtl,
              ]}
            >
              {Array.from({ length: offerSlides.length }, (_, index) => (
                <HeroDot activeIndex={activeOffer} index={index} key={index} />
              ))}
            </View>
            <View
              testID="home-category-content"
              style={{ marginTop: getCategorySectionVerticalOffset(height) }}
            >
              <View
                testID="home-category-section"
                style={[
                  styles.sectionRow,
                  rtl && styles.firstSectionRowArabic,
                  rtl ? styles.sectionEnd : styles.sectionStart,
                ]}
              >
                <Text style={styles.section}>
                  {rtl ? 'الأقسام:' : 'Categories'}
                </Text>
              </View>
              <CircularRail
                data={categoryEntries}
                height={118}
                itemStep={CATEGORY_WIDTH + CATEGORY_GAP}
                keyExtractor={(option) => option?.category.id ?? 'all'}
                leadingInset={18}
                rtl={rtl}
                testID="home-category-carousel"
                viewportWidth={width}
                renderItem={(option) =>
                  option ? (
                    <Pressable
                      accessibilityRole="button"
                      testID={`home-category-${option.category.id}`}
                      onPress={() =>
                        option.category.id &&
                        router.push({
                          pathname: '/menu',
                          params: { categoryId: option.category.id },
                        } as never)
                      }
                      style={styles.category}
                    >
                      <Image
                        testID={`home-category-icon-${option.category.id}`}
                        source={
                          option.definition.iconUrl === null
                            ? catalogAssets.categories[0]
                            : { uri: option.definition.iconUrl }
                        }
                        style={styles.categoryIcon}
                      />
                      <Text
                        numberOfLines={2}
                        style={[
                          styles.categoryText,
                          !rtl && styles.categoryTextEnglish,
                        ]}
                      >
                        {rtl ? option.definition.ar : option.definition.en}
                      </Text>
                    </Pressable>
                  ) : (
                    <Pressable
                      accessibilityRole="button"
                      testID="home-category-all"
                      onPress={() => router.push('/menu')}
                      style={styles.category}
                    >
                      <Image
                        source={catalogAssets.categories[0]}
                        style={styles.categoryIcon}
                      />
                      <Text
                        numberOfLines={2}
                        style={[
                          styles.categoryText,
                          !rtl && styles.categoryTextEnglish,
                        ]}
                      >
                        {rtl ? 'الكل' : 'All'}
                      </Text>
                    </Pressable>
                  )
                }
              />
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
              <CircularRail
                data={mostOrderedEntries}
                height={197}
                itemStep={ITEM_WIDTH + ITEM_GAP}
                keyExtractor={(entry, index) => entry.item.id ?? String(index)}
                leadingInset={22}
                rtl={rtl}
                style={styles.itemCarousel}
                testID="home-most-ordered-carousel"
                viewportWidth={width}
                renderItem={(entry, logicalIndex) => (
                  <View style={styles.itemSlot}>
                    <CatalogCard
                      entry={entry}
                      index={logicalIndex}
                      compact
                      reducedElevation
                      compactTitleScale={rtl ? 1 : 0.7}
                      itemOffer={
                        entry.item.id
                          ? selectItemOffer(
                              offers.data?.content ?? [],
                              entry.item.id,
                              Number(
                                activePrice(entry, outletId)?.price ??
                                  Number.NaN,
                              ),
                            )
                          : undefined
                      }
                    />
                  </View>
                )}
              />
              <>
                <View
                  style={[
                    styles.sectionRow,
                    rtl ? styles.sectionEnd : styles.sectionStart,
                  ]}
                >
                  <Text style={styles.section}>
                    {rtl ? 'الأسرع تحضيراً!' : 'Fastest to prepare'}
                  </Text>
                  <Image
                    source={catalogAssets.fire}
                    style={styles.sectionIcon}
                  />
                </View>
                <CircularRail
                  data={fastestEntries}
                  height={197}
                  itemStep={ITEM_WIDTH + ITEM_GAP}
                  keyExtractor={(entry, index) =>
                    entry.item.id ?? String(index)
                  }
                  leadingInset={22}
                  rtl={rtl}
                  style={styles.itemCarousel}
                  testID="home-fastest-carousel"
                  viewportWidth={width}
                  renderItem={(entry, logicalIndex) => (
                    <View style={styles.itemSlot}>
                      <CatalogCard
                        entry={entry}
                        index={logicalIndex + 1}
                        compact
                        reducedElevation
                        compactTitleScale={rtl ? 1 : 0.7}
                        itemOffer={
                          entry.item.id
                            ? selectItemOffer(
                                offers.data?.content ?? [],
                                entry.item.id,
                                Number(
                                  activePrice(entry, outletId)?.price ??
                                    Number.NaN,
                                ),
                              )
                            : undefined
                        }
                      />
                    </View>
                  )}
                />
              </>
            </View>
          </ScrollView>
        </CommerceStatus>
        {cartRows.length > 0 && (
          <View
            testID="home-cart-tray"
            style={[styles.cartTray, { bottom: getCartTrayBottom(height) }]}
          >
            {cartRows.map((row) => (
              <View
                key={row.key}
                testID={`home-cart-row-${row.key}`}
                style={[styles.cartRow, !rtl && styles.cartRowEnglish]}
              >
                <Text
                  testID={`home-cart-price-${row.key}`}
                  style={styles.cartPrice}
                >
                  {row.price.toFixed(0)}{' '}
                  <Text style={styles.currency}>{rtl ? 'ر.س' : 'SAR'}</Text>
                </Text>
                <View
                  testID={`home-cart-counter-${row.key}`}
                  style={[
                    styles.cartCounter,
                    !rtl && styles.englishCounterOrder,
                  ]}
                >
                  <Pressable
                    accessibilityLabel="increase home cart quantity"
                    onPress={() => setCartQuantity(row.key, row.quantity + 1)}
                    style={styles.cartCounterButton}
                  >
                    <Text style={styles.cartCounterButtonText}>+</Text>
                  </Pressable>
                  <Text style={styles.cartCounterQuantity}>{row.quantity}</Text>
                  <Pressable
                    accessibilityLabel="decrease home cart quantity"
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
                  testID={`home-cart-name-${row.key}`}
                >
                  {localizedItemName(row.entry.item, locale)}
                </Text>
              </View>
            ))}
            <Pressable
              accessibilityRole="button"
              onPress={() => router.push('/cart')}
              style={[styles.viewCart, !rtl && styles.viewCartEnglish]}
              testID="home-view-cart"
            >
              <Image
                source={catalogAssets.cartBig}
                resizeMode="contain"
                style={[
                  styles.viewCartIcon,
                  !rtl && styles.viewCartIconEnglish,
                ]}
                testID="home-view-cart-icon"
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
  contentWithCartTray: { paddingBottom: 220 },
  searchLayer: { position: 'relative', zIndex: 20 },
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
  searchIconEnglish: { width: 36, height: 36 },
  searchEnglish: { flexDirection: 'row-reverse' },
  searchInput: {
    flex: 1,
    color: '#08764F',
    fontSize: 18,
    paddingHorizontal: 10,
    paddingVertical: 8,
  },
  searchClear: {
    width: 34,
    height: 34,
    borderRadius: 17,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: '#D4E5DB',
  },
  searchClearText: {
    color: '#08764F',
    fontSize: 27,
    lineHeight: 29,
    textAlign: 'center',
  },
  searchResults: {
    position: 'absolute',
    top: 52,
    left: 35,
    right: 35,
    zIndex: 30,
    paddingHorizontal: 14,
    paddingVertical: 8,
    borderRadius: 24,
    backgroundColor: '#EAF2ED',
    ...shadow,
  },
  searchResult: {
    minHeight: 46,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderColor: '#75A390',
    alignItems: 'center',
    justifyContent: 'center',
  },
  searchResultName: { color: '#FF6554', fontSize: 18, textAlign: 'center' },
  searchEmpty: {
    color: '#08764F',
    fontSize: 18,
    textAlign: 'center',
    paddingVertical: 18,
  },
  offerScroller: { overflow: 'visible' },
  heroWrap: {
    aspectRatio: HERO_ASPECT_RATIO,
    marginHorizontal: 6,
    borderRadius: 28,
    overflow: 'visible',
    backgroundColor: '#FFF',
    shadowColor: '#18251E',
    shadowOffset: { width: 0, height: 3 },
    shadowOpacity: 0.16,
    shadowRadius: 4,
    elevation: 4,
  },
  heroWrapEnglish: { marginTop: 16 },
  heroWrapArabic: { marginTop: 8 },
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
  dotsArabic: { height: 26 },
  dotsRtl: { flexDirection: 'row-reverse' },
  dot: {
    width: 12,
    height: 12,
    borderRadius: 6,
    backgroundColor: '#DCE9E2',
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
  firstSectionRowArabic: { minHeight: 32 },
  section: { color: '#FF6554', fontSize: 22 },
  sectionIcon: { width: 25, height: 25 },
  category: {
    width: CATEGORY_WIDTH,
    minHeight: 98,
    marginTop: 10,
    borderRadius: 20,
    backgroundColor: '#E4EEE8',
    alignItems: 'center',
    justifyContent: 'center',
    padding: 6,
    shadowColor: '#18251E',
    shadowOffset: { width: 0, height: 1 },
    shadowOpacity: 0.1,
    shadowRadius: 2,
    elevation: 2,
  },
  categoryIcon: { width: 48, height: 48 },
  categoryText: {
    color: '#08764F',
    fontSize: 15,
    lineHeight: 18,
    textAlign: 'center',
  },
  categoryTextEnglish: { fontSize: 12, lineHeight: 14.4 },
  itemCarousel: { height: 197 },
  itemSlot: { width: ITEM_WIDTH, marginTop: 16 },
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
