import { router } from 'expo-router';
import { Image, Pressable, ScrollView, StyleSheet, TextInput, View } from 'react-native';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { useCartStore, type CartLineInput } from '@/features/cart/store';
import { activePrice, localizedItemName, menuItemImageUri, type CatalogItem } from '@/features/catalog/catalog-api';
import { catalogAssets } from '@/features/catalog/assets';
import { localizedOutletName } from '@/features/catalog/outlet-api';
import { useCatalogContext } from '@/features/catalog/store';
import { useCatalog } from '@/features/catalog/use-catalog';
import { useOutlets } from '@/features/catalog/use-outlets';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';

export function CartScreen() {
  const locale = getLocale();
  const rtl = locale === 'ar';
  const catalog = useCatalog();
  const outlets = useOutlets();
  const outletId = useCatalogContext(state => state.outletId);
  const lines = useCartStore(state => state.lines);
  const setQuantity = useCartStore(state => state.setQuantity);
  const remove = useCartStore(state => state.remove);
  const couponCode = useCartStore(state => state.couponCode);
  const setCouponCode = useCartStore(state => state.setCouponCode);
  const rows = lines.map((line, index) => ({
    line,
    index,
    entry: catalog.data?.items.find(value => value.item.id === line.menuItemId),
  }));
  const subtotal = rows.reduce((sum, row) => {
    const price = row.entry ? activePrice(row.entry, outletId) : undefined;
    return sum + (price ? Number(price.price) * row.line.quantity : 0);
  }, 0);
  const outlet = outlets.data?.find(value => value.id === outletId);
  const rawOutletLabel = outlet
    ? localizedOutletName(outlet, locale)
    : rtl ? 'اختر الفرع' : 'Choose outlet';
  const outletLabel = rtl ? rawOutletLabel.replace(/^لقمة\s*/, '').replace(/^فرع\s*/, '') : rawOutletLabel;

  return <ScreenBackground source={catalogAssets.cartBackground} mirror>
    <View style={styles.root}>
      <View style={[styles.header, rtl && styles.rowReverse]}>
        <Image source={catalogAssets.cart} resizeMode="contain" style={styles.cartIcon} />
        <View style={styles.outletPill}><Text style={styles.chevron}>⌄</Text><Text numberOfLines={1} style={styles.outletText}>{rtl ? `فرع: ${outletLabel}` : `Outlet: ${outletLabel}`}</Text></View>
        <Text adjustsFontSizeToFit minimumFontScale={0.75} numberOfLines={1} style={styles.title}>{rtl ? 'تفاصيل الطلب' : 'Order details'}</Text>
        <Pressable accessibilityLabel={rtl ? 'رجوع' : 'Back'} accessibilityRole="button" onPress={() => router.back()} style={styles.backButton}><Image source={catalogAssets.back} resizeMode="contain" style={styles.back} /></Pressable>
      </View>

      <ScrollView bounces={false} contentContainerStyle={[styles.content, rows.length > 0 && styles.contentWithSummary]}>
        {!rows.length && <View style={styles.empty}><Image source={catalogAssets.cartBig} resizeMode="contain" style={styles.emptyIcon} /><Text style={styles.emptyTitle}>{rtl ? 'سلتك فارغة' : 'Your cart is empty'}</Text><Pressable onPress={() => router.replace('/menu')} style={styles.browse}><Text style={styles.browseText}>{rtl ? 'تصفح القائمة' : 'Browse menu'}</Text></Pressable></View>}
        {rows.map(row => <CartLineCard key={row.line.key} {...row} outletId={outletId} rtl={rtl} locale={locale} setQuantity={setQuantity} remove={remove} />)}
      </ScrollView>

      {rows.length > 0 && <View style={styles.summary}>
        <SummaryRow label={rtl ? 'المجموع الفرعي' : 'Subtotal'} value={subtotal.toFixed(0)} />
        <View style={styles.couponRow}>
          <Text style={styles.summaryLabel}>{rtl ? 'تطبيق كود الخصم' : 'Apply coupon code'}</Text>
          <View style={[styles.couponPill, rtl && styles.rowReverse]}><Text style={styles.couponChevron}>⌄</Text><TextInput testID="coupon-input" value={couponCode ?? ''} onChangeText={value => setCouponCode(value || undefined)} placeholder={rtl ? 'الخصومات المتاحة' : 'Available coupons'} placeholderTextColor="#FF6150" style={[styles.couponInput, { fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks', textAlign: rtl ? 'right' : 'left', writingDirection: rtl ? 'rtl' : 'ltr' }]} /></View>
        </View>
        <SummaryRow label={rtl ? 'الخصم' : 'Discount'} value="—" muted />
        <SummaryRow label={rtl ? 'التوصيل' : 'Delivery'} value="—" muted />
        <SummaryRow label={rtl ? 'الإجمالي التقديري' : 'Estimated total'} value={subtotal.toFixed(0)} />
        <Text accessibilityRole="alert" style={styles.authority}>{rtl ? 'يؤكد الخادم الخصم والتوصيل والإجمالي النهائي في الخطوة التالية.' : 'The backend confirms discount, delivery, and the final total in the next step.'}</Text>
        <Pressable testID="continue-checkout" accessibilityRole="button" onPress={() => router.push('/checkout')} style={styles.checkout}><Text style={styles.checkoutText}>{rtl ? 'خلينا نطلب الآن' : 'Continue to checkout'}</Text></Pressable>
      </View>}
    </View>
  </ScreenBackground>;
}

function CartLineCard({ line, index, entry, outletId, rtl, locale, setQuantity, remove }: {
  line: CartLineInput;
  index: number;
  entry?: CatalogItem;
  outletId?: string;
  rtl: boolean;
  locale: 'ar' | 'en';
  setQuantity(key: string, quantity: number): void;
  remove(key: string): void;
}) {
  const price = entry ? activePrice(entry, outletId) : undefined;
  const imageUri = entry ? menuItemImageUri(entry.item) : null;
  const description = entry ? ((rtl ? entry.item.descriptionAr : entry.item.descriptionEn) || entry.item.displayDescription || '') : '';
  return <View style={[styles.line, rtl && styles.rowReverse]}>
    <View style={styles.lineCopy}>
      <Text numberOfLines={2} style={[styles.lineName, { textAlign: rtl ? 'right' : 'left', writingDirection: rtl ? 'rtl' : 'ltr' }]}>{entry ? localizedItemName(entry.item, locale) : (rtl ? 'صنف غير منشور' : 'Unavailable item')}</Text>
      <Text numberOfLines={3} style={[styles.description, { textAlign: rtl ? 'right' : 'left', writingDirection: rtl ? 'rtl' : 'ltr' }]}>{description}</Text>
      <View style={styles.lineActions}>
        <View style={styles.pricePill}><Image source={catalogAssets.currency} resizeMode="contain" style={styles.currency} /><Text style={styles.priceText}>{price ? Number(price.price).toFixed(0) : '—'}</Text><Text style={styles.priceLabel}>{rtl ? 'السعر' : 'Price'}</Text></View>
        <View style={styles.quantity}>
          <Pressable accessibilityLabel="increase cart quantity" onPress={() => setQuantity(line.key, line.quantity + 1)} style={styles.quantityButton}><Text style={styles.q}>+</Text></Pressable>
          <Text style={styles.qValue}>{line.quantity}</Text>
          <Pressable accessibilityLabel="decrease cart quantity" onPress={() => setQuantity(line.key, line.quantity - 1)} style={styles.quantityButton}><Text style={styles.q}>−</Text></Pressable>
        </View>
        <Pressable accessibilityLabel="remove cart item" onPress={() => remove(line.key)} style={styles.deleteButton}><TrashIcon /></Pressable>
      </View>
    </View>
    <Image source={imageUri ? { uri: imageUri } : catalogAssets.items[index % catalogAssets.items.length]} resizeMethod="resize" resizeMode="cover" style={styles.image} />
  </View>;
}

function TrashIcon() {
  return <View style={styles.trash}><View style={styles.trashLid} /><View style={styles.trashBody}><View style={styles.trashSlot} /><View style={styles.trashSlot} /></View></View>;
}

function SummaryRow({ label, value, muted = false }: { label: string; value: string; muted?: boolean }) {
  return <View style={styles.summaryRow}><View style={styles.summaryAmount}><Image source={catalogAssets.currency} resizeMode="contain" style={styles.summaryCurrency} /><Text style={[styles.summaryValue, muted && styles.summaryMuted]}>{value}</Text></View><Text style={styles.summaryLabel}>{label}</Text></View>;
}

const shadow = { shadowColor: '#18251E', shadowOffset: { width: 0, height: 4 }, shadowOpacity: 0.28, shadowRadius: 7, elevation: 7 } as const;
const styles = StyleSheet.create({
  root: { flex: 1 }, rowReverse: { flexDirection: 'row-reverse' },
  header: { height: 105, paddingHorizontal: 10, flexDirection: 'row', alignItems: 'center', gap: 6 }, cartIcon: { width: 60, height: 60 },
  outletPill: { width: 125, minHeight: 52, paddingHorizontal: 10, borderRadius: 24, backgroundColor: '#E7F0EB', direction: 'ltr', flexDirection: 'row', alignItems: 'center', gap: 5, ...shadow }, outletText: { flex: 1, color: '#08764F', fontSize: 16, textAlign: 'center' }, chevron: { color: '#08764F', fontSize: 28, lineHeight: 31 },
  title: { flex: 1, minWidth: 0, color: '#08764F', fontSize: 27, textAlign: 'center' }, backButton: { width: 52, height: 52, borderRadius: 26, backgroundColor: '#E7F0EB', alignItems: 'center', justifyContent: 'center', ...shadow }, back: { width: 40, height: 40 },
  content: { paddingHorizontal: 16, paddingBottom: 30, gap: 14 }, contentWithSummary: { paddingBottom: 350 },
  line: { minHeight: 205, padding: 13, borderRadius: 30, backgroundColor: '#E4EEE8', flexDirection: 'row', gap: 13, ...shadow }, lineCopy: { flex: 1, minWidth: 0 }, lineName: { color: '#FF6150', fontSize: 29, lineHeight: 34 }, description: { flex: 1, color: '#08764F', fontSize: 14, lineHeight: 21 }, image: { width: '40%', minHeight: 179, borderRadius: 26 },
  lineActions: { minHeight: 58, direction: 'ltr', flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 4 }, pricePill: { width: 64, minHeight: 60, paddingHorizontal: 5, borderRadius: 26, backgroundColor: '#EAF2ED', alignItems: 'center', justifyContent: 'center', ...shadow }, currency: { position: 'absolute', left: 3, top: 8, width: 23, height: 23 }, priceText: { color: '#FF6150', fontSize: 26, lineHeight: 29 }, priceLabel: { color: '#08764F', fontSize: 12, lineHeight: 15 },
  quantity: { width: 91, height: 51, paddingHorizontal: 4, borderRadius: 22, backgroundColor: '#EAF2ED', direction: 'ltr', flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', ...shadow }, quantityButton: { width: 33, height: 33, borderRadius: 17, backgroundColor: '#08764F', alignItems: 'center', justifyContent: 'center' }, q: { color: 'white', fontSize: 26, lineHeight: 28 }, qValue: { color: '#08764F', fontSize: 24 },
  deleteButton: { width: 43, height: 47, borderRadius: 21, backgroundColor: '#EAF2ED', alignItems: 'center', justifyContent: 'center', ...shadow }, trash: { width: 23, height: 29, alignItems: 'center' }, trashLid: { width: 23, height: 4, marginBottom: 3, borderRadius: 2, backgroundColor: '#FF6150' }, trashBody: { width: 19, height: 22, borderWidth: 3, borderTopWidth: 0, borderColor: '#FF6150', borderBottomLeftRadius: 4, borderBottomRightRadius: 4, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-evenly' }, trashSlot: { width: 2, height: 14, borderRadius: 1, backgroundColor: '#FF6150' },
  summary: { position: 'absolute', left: 18, right: 18, bottom: 12, padding: 13, borderRadius: 32, backgroundColor: '#E4EEE8F8', gap: 7, ...shadow }, summaryRow: { minHeight: 44, paddingHorizontal: 15, borderRadius: 22, backgroundColor: '#EAF2ED', direction: 'ltr', flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', ...shadow }, summaryAmount: { direction: 'ltr', flexDirection: 'row', alignItems: 'center', gap: 4 }, summaryCurrency: { width: 25, height: 25 }, summaryValue: { color: '#FF6150', fontSize: 21 }, summaryMuted: { color: '#719385' }, summaryLabel: { color: '#08764F', fontSize: 17 },
  couponRow: { minHeight: 48, paddingHorizontal: 12, borderRadius: 22, backgroundColor: '#EAF2ED', direction: 'ltr', flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'space-between', gap: 8, ...shadow }, couponPill: { width: '51%', minHeight: 39, paddingHorizontal: 9, borderRadius: 19, backgroundColor: '#E4EEE8', flexDirection: 'row', alignItems: 'center', gap: 4, ...shadow }, couponChevron: { color: '#08764F', fontSize: 24 }, couponInput: { flex: 1, minWidth: 0, color: '#FF6150', fontSize: 15, paddingVertical: 0 },
  authority: { color: '#667D72', fontSize: 11, lineHeight: 14, textAlign: 'center' }, checkout: { minHeight: 60, borderRadius: 28, backgroundColor: '#FF6150', alignItems: 'center', justifyContent: 'center', ...shadow }, checkoutText: { color: 'white', fontSize: 27 },
  empty: { marginTop: 90, padding: 30, borderRadius: 30, backgroundColor: '#E4EEE8', alignItems: 'center', ...shadow }, emptyIcon: { width: 95, height: 95 }, emptyTitle: { color: '#08764F', fontSize: 30 }, browse: { marginTop: 20, paddingHorizontal: 28, minHeight: 57, borderRadius: 27, backgroundColor: '#08764F', justifyContent: 'center' }, browseText: { color: 'white', fontSize: 21 },
});
