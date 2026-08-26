import { router } from 'expo-router';
import type { PropsWithChildren } from 'react';
import { Image, Pressable, StyleSheet, View } from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { getLocale } from '@/shared/i18n';
import { catalogAssets } from './assets';
import {
  formatBranchLabel,
  localizedOutletName,
  type PublicOutlet,
} from './outlet-api';
import { useCatalogContext } from './store';

const green = '#08764F';
const shadow = {
  shadowColor: '#18251E',
  shadowOffset: { width: 0, height: 4 },
  shadowOpacity: 0.27,
  shadowRadius: 6,
  elevation: 6,
} as const;

export function CommerceHeader({
  outletIds = [],
  outlets = [],
  expanded,
  compact = false,
  homeEnglishBranchCompact = false,
  onToggleOutlet,
}: {
  outletIds?: string[];
  outlets?: PublicOutlet[];
  expanded: boolean;
  compact?: boolean;
  homeEnglishBranchCompact?: boolean;
  onToggleOutlet(): void;
}) {
  const locale = getLocale();
  const rtl = locale === 'ar';
  const outletId = useCatalogContext((state) => state.outletId);
  const selectedOutlet = outlets.find((outlet) => outlet.id === outletId);
  const label = formatBranchLabel(selectedOutlet, locale);
  return (
    <View
      testID="commerce-header"
      style={[
        styles.header,
        !rtl && styles.headerEnglish,
        compact && styles.headerCompact,
      ]}
    >
      <Pressable
        accessibilityLabel={locale === 'ar' ? 'السلة' : 'Cart'}
        accessibilityRole="button"
        onPress={() => router.push('/cart')}
        style={styles.cartButton}
        testID="commerce-cart-button"
      >
        <Image
          source={catalogAssets.cart}
          style={styles.cartIcon}
          resizeMode="contain"
        />
      </Pressable>
      <BranchSelectorCard
        expanded={expanded}
        label={label}
        locale={locale}
        compactEnglish={homeEnglishBranchCompact}
        onPress={onToggleOutlet}
      />
      <Image
        source={rtl ? catalogAssets.logo : catalogAssets.logoEnglish}
        resizeMode="contain"
        style={styles.logo}
        testID="commerce-logo"
      />
      {expanded && (
        <View testID="outlet-menu" style={styles.outletMenu}>
          {outlets.length ? (
            outlets.map((outlet) => (
              <OutletOption
                key={outlet.id}
                id={outlet.id}
                label={localizedOutletName(outlet, locale)}
              />
            ))
          ) : outletIds.length ? (
            outletIds.map((id) => <OutletOption key={id} id={id} />)
          ) : (
            <Text style={styles.empty}>
              {locale === 'ar'
                ? 'لم ينشر الخادم فروعاً متاحة'
                : 'No outlets published by the server'}
            </Text>
          )}
        </View>
      )}
    </View>
  );
}

export function BranchSelectorCard({
  expanded,
  label,
  locale,
  compactEnglish = false,
  onPress,
}: {
  expanded: boolean;
  label: string;
  locale: 'ar' | 'en';
  compactEnglish?: boolean;
  onPress(): void;
}) {
  const rtl = locale === 'ar';
  const useCompactEnglish = compactEnglish && !rtl;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityState={{ expanded }}
      onPress={onPress}
      testID="outlet-toggle"
      style={[styles.outlet, useCompactEnglish && styles.outletHomeEnglish]}
    >
      <Text
        adjustsFontSizeToFit={useCompactEnglish}
        minimumFontScale={useCompactEnglish ? 0.8 : undefined}
        numberOfLines={1}
        style={[
          styles.outletText,
          !rtl && styles.outletTextEnglish,
          useCompactEnglish && styles.outletTextHomeEnglish,
        ]}
        testID="branch-selector-label"
      >
        {label}
      </Text>
      <View
        pointerEvents="none"
        testID="branch-selector-icon-slot"
        style={[
          styles.selectorIconSlot,
          rtl ? styles.selectorIconLeft : styles.selectorIconRight,
          useCompactEnglish && styles.selectorIconHomeEnglish,
        ]}
      >
        <SelectorChevron expanded={expanded} testID="branch-selector-icon" />
      </View>
    </Pressable>
  );
}

export function SelectorChevron({
  expanded,
  testID,
}: {
  expanded: boolean;
  testID: string;
}) {
  return (
    <View
      testID={testID}
      style={[styles.selectorIcon, expanded && styles.selectorIconExpanded]}
    >
      <View
        style={[styles.selectorIconStroke, styles.selectorIconStrokeLeft]}
      />
      <View
        style={[styles.selectorIconStroke, styles.selectorIconStrokeRight]}
      />
    </View>
  );
}

function OutletOption({ id, label }: { id: string; label?: string }) {
  const locale = getLocale();
  const selected = useCatalogContext((state) => state.outletId);
  const selectOutlet = useCatalogContext((state) => state.selectOutlet);
  return (
    <Pressable
      accessibilityRole="button"
      onPress={() => selectOutlet(id)}
      style={styles.outletOption}
    >
      <Text
        style={[styles.outletOptionText, selected === id && styles.selected]}
      >
        {label ?? (locale === 'ar' ? 'فرع غير مسمى' : 'Unnamed outlet')}
      </Text>
    </Pressable>
  );
}

export function CommerceBottomNav({
  active,
}: {
  active: 'home' | 'menu' | 'profile' | 'orders' | 'offers';
}) {
  const locale = getLocale();
  const destinations = [
    { key: 'profile', path: '/profile', icon: catalogAssets.nav.profile },
    { key: 'offers', path: '/rewards', icon: catalogAssets.nav.offers },
    { key: 'orders', path: '/orders', icon: catalogAssets.nav.orders },
    { key: 'menu', path: '/menu', icon: catalogAssets.nav.menu },
    { key: 'home', path: '/home', icon: catalogAssets.nav.home },
  ] as const;
  const orderedDestinations =
    locale === 'en' ? [...destinations].reverse() : destinations;
  return (
    <View testID="commerce-bottom-nav" style={styles.nav}>
      {orderedDestinations.map((destination) => (
        <Pressable
          key={destination.key}
          testID={`bottom-nav-${destination.key}`}
          accessibilityRole="button"
          onPress={() => router.replace(destination.path)}
          style={[
            styles.navButton,
            active === destination.key && styles.navActive,
          ]}
        >
          <Image
            source={destination.icon}
            resizeMode="contain"
            style={styles.navIcon}
          />
        </Pressable>
      ))}
    </View>
  );
}

export function CommerceStatus({
  loading,
  error,
  onRetry,
  children,
}: PropsWithChildren<{ loading: boolean; error: boolean; onRetry(): void }>) {
  const locale = getLocale();
  if (loading)
    return (
      <View style={styles.center}>
        <Text style={styles.status}>
          {locale === 'ar' ? 'جارٍ تحميل القائمة…' : 'Loading menu…'}
        </Text>
      </View>
    );
  if (error)
    return (
      <View style={styles.center}>
        <Text accessibilityRole="alert" style={styles.error}>
          {locale === 'ar'
            ? 'تعذر تحميل القائمة من الخادم'
            : 'Could not load the menu from the server'}
        </Text>
        <Pressable
          accessibilityRole="button"
          onPress={onRetry}
          style={styles.retry}
        >
          <Text style={styles.retryText}>
            {locale === 'ar' ? 'إعادة المحاولة' : 'Try again'}
          </Text>
        </Pressable>
      </View>
    );
  return children;
}

const styles = StyleSheet.create({
  header: {
    height: 108,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 18,
    zIndex: 60,
  },
  headerCompact: { height: 88 },
  headerEnglish: { flexDirection: 'row-reverse' },
  logo: { width: 135, height: 92 },
  cartButton: {
    width: 58,
    height: 58,
    alignItems: 'center',
    justifyContent: 'center',
  },
  cartIcon: { width: 58, height: 58 },
  outlet: {
    minWidth: 145,
    maxWidth: 190,
    height: 48,
    paddingHorizontal: 46,
    borderRadius: 22,
    backgroundColor: '#E6F0EA',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  outletText: {
    alignSelf: 'stretch',
    color: green,
    fontSize: 17,
    includeFontPadding: false,
    lineHeight: 24,
    textAlign: 'center',
    textAlignVertical: 'center',
  },
  outletTextEnglish: { textAlign: 'left', writingDirection: 'ltr' },
  outletHomeEnglish: {
    minWidth: 139.2,
    maxWidth: 182.4,
    height: 38.4,
    paddingHorizontal: 0,
    paddingLeft: 12,
    paddingRight: 8,
    borderRadius: 18,
    direction: 'ltr',
    flexDirection: 'row',
    justifyContent: 'space-between',
    gap: 6,
  },
  outletTextHomeEnglish: {
    flex: 1,
    minWidth: 0,
    alignSelf: 'auto',
    fontSize: 13.6,
    lineHeight: 17,
  },
  selectorIconSlot: {
    position: 'absolute',
    top: '50%',
    width: 22,
    height: 14,
    marginTop: -7,
    alignItems: 'center',
    justifyContent: 'center',
  },
  selectorIconLeft: { left: 18 },
  selectorIconRight: { right: 18 },
  selectorIconHomeEnglish: {
    position: 'relative',
    top: undefined,
    right: undefined,
    marginTop: 0,
    flexShrink: 0,
  },
  selectorIcon: { width: 22, height: 14 },
  selectorIconExpanded: { transform: [{ rotate: '180deg' }] },
  selectorIconStroke: {
    position: 'absolute',
    top: 5,
    width: 13,
    height: 3,
    borderRadius: 2,
    backgroundColor: green,
  },
  selectorIconStrokeLeft: { left: 0, transform: [{ rotate: '42deg' }] },
  selectorIconStrokeRight: { right: 0, transform: [{ rotate: '-42deg' }] },
  outletMenu: {
    position: 'absolute',
    top: 82,
    left: 90,
    width: 230,
    padding: 12,
    borderRadius: 24,
    backgroundColor: '#EAF2ED',
    zIndex: 70,
    ...shadow,
  },
  outletOption: {
    minHeight: 44,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderColor: '#75A390',
    justifyContent: 'center',
  },
  outletOptionText: { color: '#FF624F', fontSize: 17, textAlign: 'center' },
  selected: { color: green },
  empty: { color: green, fontSize: 15, textAlign: 'center' },
  nav: {
    height: 59.2,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'space-around',
    backgroundColor: '#F5FAF7',
    borderTopWidth: StyleSheet.hairlineWidth,
    borderColor: '#CCD9D2',
  },
  navButton: {
    width: 46.4,
    height: 46.4,
    borderRadius: 23.2,
    alignItems: 'center',
    justifyContent: 'center',
  },
  navActive: { backgroundColor: '#E6F0EA', ...shadow },
  navIcon: { width: 32, height: 32 },
  center: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    padding: 30,
    gap: 16,
  },
  status: { color: green, fontSize: 22 },
  error: { color: '#B32727', fontSize: 20, textAlign: 'center' },
  retry: {
    minHeight: 50,
    paddingHorizontal: 24,
    borderRadius: 25,
    backgroundColor: green,
    justifyContent: 'center',
  },
  retryText: { color: 'white', fontSize: 19 },
});
