import { router } from 'expo-router';
import type { PropsWithChildren } from 'react';
import { Image, Pressable, StyleSheet, View } from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { getLocale } from '@/shared/i18n';
import { catalogAssets } from './assets';
import { localizedOutletName, type PublicOutlet } from './outlet-api';
import { useCatalogContext } from './store';

const green = '#08764F';
const shadow = { shadowColor: '#18251E', shadowOffset: { width: 0, height: 4 }, shadowOpacity: 0.27, shadowRadius: 6, elevation: 6 } as const;

export function CommerceHeader({ outletIds = [], outlets = [], expanded, onToggleOutlet }: { outletIds?: string[]; outlets?: PublicOutlet[]; expanded: boolean; onToggleOutlet(): void }) {
  const locale = getLocale(); const outletId = useCatalogContext(state => state.outletId);
  const selectedOutlet = outlets.find(outlet => outlet.id === outletId);
  const selectedName = selectedOutlet ? localizedOutletName(selectedOutlet, locale) : undefined;
  const conciseName = selectedName && locale === 'ar' && selectedName.includes('فرع ') ? `فرع: ${selectedName.split('فرع ').at(-1)}` : selectedOutlet ? `${locale === 'ar' ? 'فرع:' : 'Outlet:'} ${selectedOutlet.city || selectedName}` : undefined;
  const label = conciseName ?? (outletId ? `${locale === 'ar' ? 'فرع' : 'Outlet'} ${outletId.slice(0, 6)}` : (locale === 'ar' ? 'اختر الفرع' : 'Choose outlet'));
  return <View style={styles.header}>
    <Pressable accessibilityLabel={locale === 'ar' ? 'السلة' : 'Cart'} accessibilityRole="button" onPress={() => router.push('/cart')} style={styles.cartButton}><Image source={catalogAssets.cart} style={styles.cartIcon} resizeMode="contain" /></Pressable>
    <Pressable accessibilityRole="button" accessibilityState={{ expanded }} onPress={onToggleOutlet} testID="outlet-toggle" style={styles.outlet}><Text style={styles.chevron}>⌄</Text><Text numberOfLines={1} style={styles.outletText}>{label}</Text></Pressable>
    <Image source={catalogAssets.logo} resizeMode="contain" style={styles.logo} />
    {expanded && <View testID="outlet-menu" style={styles.outletMenu}>{outlets.length ? outlets.map(outlet => <OutletOption key={outlet.id} id={outlet.id} label={localizedOutletName(outlet, locale)} />) : outletIds.length ? outletIds.map(id => <OutletOption key={id} id={id} />) : <Text style={styles.empty}>{locale === 'ar' ? 'لم ينشر الخادم فروعاً متاحة' : 'No outlets published by the server'}</Text>}</View>}
  </View>;
}

function OutletOption({ id, label }: { id: string; label?: string }) {
  const locale = getLocale(); const selected = useCatalogContext(state => state.outletId); const selectOutlet = useCatalogContext(state => state.selectOutlet);
  return <Pressable accessibilityRole="button" onPress={() => selectOutlet(id)} style={styles.outletOption}><Text style={[styles.outletOptionText, selected === id && styles.selected]}>{label ?? `${locale === 'ar' ? 'الفرع المتاح' : 'Available outlet'} · ${id.slice(0, 8)}`}</Text></Pressable>;
}

export function CommerceBottomNav({ active }: { active: 'home' | 'menu' | 'profile' | 'orders' | 'offers' }) {
  const destinations = [
    { key: 'profile', path: '/profile', icon: catalogAssets.nav.profile },
    { key: 'offers', path: '/rewards', icon: catalogAssets.nav.offers },
    { key: 'orders', path: '/orders', icon: catalogAssets.nav.orders },
    { key: 'menu', path: '/menu', icon: catalogAssets.nav.menu },
    { key: 'home', path: '/home', icon: catalogAssets.nav.home },
  ] as const;
  return <View style={styles.nav}>{destinations.map(destination => <Pressable key={destination.key} accessibilityRole="button" onPress={() => router.replace(destination.path)} style={[styles.navButton, active === destination.key && styles.navActive]}><Image source={destination.icon} resizeMode="contain" style={styles.navIcon} /></Pressable>)}</View>;
}

export function CommerceStatus({ loading, error, onRetry, children }: PropsWithChildren<{ loading: boolean; error: boolean; onRetry(): void }>) {
  const locale = getLocale();
  if (loading) return <View style={styles.center}><Text style={styles.status}>{locale === 'ar' ? 'جارٍ تحميل القائمة…' : 'Loading menu…'}</Text></View>;
  if (error) return <View style={styles.center}><Text accessibilityRole="alert" style={styles.error}>{locale === 'ar' ? 'تعذر تحميل القائمة من الخادم' : 'Could not load the menu from the server'}</Text><Pressable accessibilityRole="button" onPress={onRetry} style={styles.retry}><Text style={styles.retryText}>{locale === 'ar' ? 'إعادة المحاولة' : 'Try again'}</Text></Pressable></View>;
  return children;
}

const styles = StyleSheet.create({
  header: { height: 108, flexDirection: 'row', direction: 'ltr', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 18, zIndex: 10 },
  logo: { width: 135, height: 92 }, cartButton: { width: 58, height: 58, alignItems: 'center', justifyContent: 'center' }, cartIcon: { width: 58, height: 58 },
  outlet: { minWidth: 145, maxWidth: 190, minHeight: 48, paddingHorizontal: 13, borderRadius: 22, backgroundColor: '#E6F0EA', flexDirection: 'row', alignItems: 'center', gap: 7, ...shadow }, outletText: { flex: 1, color: green, fontSize: 17, textAlign: 'center' }, chevron: { color: green, fontSize: 28 },
  outletMenu: { position: 'absolute', top: 82, left: 90, width: 230, padding: 12, borderRadius: 24, backgroundColor: '#EAF2ED', ...shadow }, outletOption: { minHeight: 44, borderBottomWidth: StyleSheet.hairlineWidth, borderColor: '#75A390', justifyContent: 'center' }, outletOptionText: { color: '#FF624F', fontSize: 17, textAlign: 'center' }, selected: { color: green }, empty: { color: green, fontSize: 15, textAlign: 'center' },
  nav: { height: 59.2, flexDirection: 'row', direction: 'ltr', alignItems: 'center', justifyContent: 'space-around', backgroundColor: '#F5FAF7', borderTopWidth: StyleSheet.hairlineWidth, borderColor: '#CCD9D2' }, navButton: { width: 46.4, height: 46.4, borderRadius: 23.2, alignItems: 'center', justifyContent: 'center' }, navActive: { backgroundColor: '#E6F0EA', ...shadow }, navIcon: { width: 32, height: 32 },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: 30, gap: 16 }, status: { color: green, fontSize: 22 }, error: { color: '#B32727', fontSize: 20, textAlign: 'center' }, retry: { minHeight: 50, paddingHorizontal: 24, borderRadius: 25, backgroundColor: green, justifyContent: 'center' }, retryText: { color: 'white', fontSize: 19 },
});
