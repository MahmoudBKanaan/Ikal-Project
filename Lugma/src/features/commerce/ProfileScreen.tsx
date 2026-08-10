import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { router } from 'expo-router';
import { useState } from 'react';
import { Image, Pressable, ScrollView, StyleSheet, TextInput, View } from 'react-native';
import { catalogAssets } from '@/features/catalog/assets';
import { CommerceBottomNav } from '@/features/catalog/CommerceChrome';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { loadSession } from '@/shared/auth/session-store';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { createAddress, loadAddresses, loadOrders, loadProfile, type CreateAddressInput } from './commerce-api';

const emptyAddress: CreateAddressInput = { label: '', city: '', district: '', addressLine: '' };

export function ProfileScreen() {
  const locale = getLocale();
  const rtl = locale === 'ar';
  const queryClient = useQueryClient();
  const [showAddressForm, setShowAddressForm] = useState(false);
  const [addressDraft, setAddressDraft] = useState<CreateAddressInput>(emptyAddress);
  const account = useQuery({
    queryKey: ['mobile', 'customer', 'profile-screen'],
    queryFn: async () => {
      if (!await loadSession()) return null;
      const [profile, addresses, orders] = await Promise.all([loadProfile(), loadAddresses(), loadOrders()]);
      return { profile, addresses, orders };
    },
    retry: false,
  });
  const addAddress = useMutation({
    mutationFn: () => createAddress(addressDraft),
    onSuccess: async () => {
      setAddressDraft(emptyAddress);
      setShowAddressForm(false);
      await queryClient.invalidateQueries({ queryKey: ['mobile', 'customer', 'profile-screen'] });
    },
  });
  const validAddress = Object.values(addressDraft).slice(0, 4).every(value => typeof value === 'string' && value.trim().length > 0);
  const data = account.data;

  return <ScreenBackground source={catalogAssets.profileBackground}>
    <View style={styles.root}>
      <ScrollView bounces={false} contentContainerStyle={styles.page}>
        <View style={styles.header}><Image source={catalogAssets.cart} style={styles.cart} /><Text style={styles.title}>{rtl ? 'بيانات حسابك' : 'Your account'}</Text><Pressable onPress={() => router.back()}><Image source={catalogAssets.back} style={styles.back} /></Pressable></View>
        {account.isLoading ? <StateCard text={rtl ? 'جارٍ تحميل حسابك…' : 'Loading your account…'} /> : null}
        {data === null ? <View style={styles.signIn}><Text style={styles.integration}>{rtl ? 'سجل الدخول لعرض بياناتك وعناوينك وطلباتك.' : 'Sign in to view your profile, addresses, and orders.'}</Text><Pressable onPress={() => router.replace('/auth')} style={styles.primary}><Text style={styles.primaryText}>{rtl ? 'تسجيل الدخول' : 'Sign in'}</Text></Pressable></View> : null}
        {account.isError ? <StateCard error text={rtl ? 'تعذر تحميل بيانات حسابك من الخادم.' : 'Your account data could not be loaded from the backend.'} onRetry={() => void account.refetch()} /> : null}
        {data ? <>
          <View style={styles.identity}>
            <View style={styles.identityCopy}><Text style={styles.name}>{data.profile.fullName || '—'}</Text><View style={styles.contact}><Image source={catalogAssets.profile.email} style={styles.contactIcon} /><Text style={styles.email}>{data.profile.email || '—'}</Text></View><View style={styles.contact}><Image source={catalogAssets.profile.phone} style={styles.contactIcon} /><Text style={styles.phone}>{data.profile.phone || '—'}</Text></View><Pressable accessibilityRole="button" onPress={() => router.push('/settings')} style={styles.settings}><Image source={catalogAssets.profile.settings} style={styles.settingsIcon} /><Text style={styles.settingsText}>{rtl ? 'الإعدادات' : 'Settings'}</Text></Pressable></View>
            <View style={styles.avatarWrap}><Image source={catalogAssets.profileAvatar} resizeMode="contain" style={styles.avatar} /><View accessibilityState={{ disabled: true }} style={styles.camera}><Image source={catalogAssets.profile.camera} style={styles.cameraIcon} /></View></View>
          </View>
          <View style={styles.addresses}>
            <View style={styles.sectionHeader}><Pressable testID="add-address-toggle" onPress={() => setShowAddressForm(value => !value)}><Image source={catalogAssets.profile.add} style={styles.add} /></Pressable><Text style={styles.sectionTitle}>{rtl ? 'العناوين المحفوظة:' : 'Saved addresses'}</Text></View>
            {showAddressForm ? <View style={styles.addressForm}>{(['label', 'city', 'district', 'addressLine'] as const).map(key => <TextInput key={key} testID={`address-${key}`} value={addressDraft[key]} onChangeText={value => setAddressDraft(current => ({ ...current, [key]: value }))} placeholder={rtl ? ({ label: 'اسم العنوان', city: 'المدينة', district: 'الحي', addressLine: 'تفاصيل العنوان' } as const)[key] : ({ label: 'Address label', city: 'City', district: 'District', addressLine: 'Address details' } as const)[key]} placeholderTextColor="#08764F" style={[styles.input, { fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks', textAlign: rtl ? 'right' : 'left' }]} />)}<Pressable testID="save-address" disabled={!validAddress || addAddress.isPending} onPress={() => addAddress.mutate()} style={[styles.saveAddress, (!validAddress || addAddress.isPending) && styles.disabled]}><Text style={styles.saveAddressText}>{rtl ? 'حفظ العنوان' : 'Save address'}</Text></Pressable>{addAddress.isError ? <Text accessibilityRole="alert" style={styles.error}>{rtl ? 'رفض الخادم حفظ العنوان.' : 'The backend rejected this address.'}</Text> : null}</View> : null}
            <View style={styles.addressGrid}>{data.addresses.map((address, index) => <View key={address.id} style={styles.address}><Image source={index % 2 === 0 ? catalogAssets.profile.home : catalogAssets.profile.work} style={styles.addressIcon} /><Text style={styles.addressTitle}>{address.label}</Text><Text style={styles.addressText}>{address.city}، {address.district}{`\n${address.addressLine}`}</Text>{address.defaultAddress ? <Text style={styles.defaultText}>{rtl ? 'الافتراضي' : 'Default'}</Text> : null}</View>)}</View>
            {!data.addresses.length ? <Text style={styles.integration}>{rtl ? 'لا توجد عناوين محفوظة.' : 'No saved addresses.'}</Text> : null}
          </View>
          <View style={styles.history}><Text style={styles.sectionTitle}>{rtl ? 'تاريخ الطلبات:' : 'Order history'}</Text>{data.orders.content.map((order, index) => <Pressable key={order.id} accessibilityRole="button" onPress={() => router.push(`/orders/${order.id}`)} style={styles.order}><View style={styles.orderCopy}><Text style={styles.orderDate}>{formatDate(order.placedAt, locale)}</Text><Text style={styles.orderStatus}>{statusLabel(order.status, rtl)}</Text><Text style={styles.orderMeta}>{order.grandTotal} {order.currency} · {order.id}</Text></View><Image source={catalogAssets.items[index % catalogAssets.items.length]} style={styles.orderImage} /></Pressable>)}{!data.orders.content.length ? <Text style={styles.integration}>{rtl ? 'لا توجد طلبات سابقة.' : 'No previous orders.'}</Text> : null}</View>
        </> : null}
      </ScrollView>
      <CommerceBottomNav active="profile" />
    </View>
  </ScreenBackground>;
}

function statusLabel(value: string, rtl: boolean): string { const ar: Record<string, string> = { PLACED: 'تم إنشاء الطلب', ACCEPTED: 'تم تأكيد الطلب', PREPARING: 'جاري التحضير', READY: 'جاهز', OUT_FOR_DELIVERY: 'خرج للتوصيل', COMPLETED: 'تم توصيل الطلب', CANCELLED: 'ملغي', REFUNDED: 'تم الاسترداد' }; return rtl ? (ar[value] ?? value) : value.replaceAll('_', ' ').toLowerCase(); }
function formatDate(value: string | undefined, locale: 'ar' | 'en'): string { if (!value) return '—'; const date = new Date(value); return Number.isNaN(date.valueOf()) ? value : new Intl.DateTimeFormat(locale === 'ar' ? 'ar-SA' : 'en-GB', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'Asia/Riyadh' }).format(date); }
function StateCard({ text, error, onRetry }: { text: string; error?: boolean; onRetry?: () => void }) { return <View style={styles.state}><Text accessibilityRole={error ? 'alert' : undefined} style={[styles.integration, error && styles.error]}>{text}</Text>{onRetry ? <Pressable onPress={onRetry} style={styles.primary}><Text style={styles.primaryText}>Retry / إعادة المحاولة</Text></Pressable> : null}</View>; }

const shadow = { shadowColor: '#18251E', shadowOffset: { width: 0, height: 5 }, shadowOpacity: 0.27, shadowRadius: 7, elevation: 7 } as const;
const styles = StyleSheet.create({
  root: { flex: 1 }, page: { padding: 17, paddingBottom: 35 }, header: { height: 112, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }, cart: { width: 62, height: 62 }, back: { width: 54, height: 54 }, title: { color: '#08764F', fontSize: 30 },
  identity: { minHeight: 220, padding: 18, borderRadius: 32, backgroundColor: '#E4EEE8', flexDirection: 'row', gap: 13, ...shadow }, identityCopy: { flex: 1, justifyContent: 'center' }, name: { color: '#08764F', fontSize: 31, textAlign: 'center' }, contact: { minHeight: 42, flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'center', gap: 9 }, contactIcon: { width: 40, height: 40 }, email: { color: '#08764F', fontSize: 21 }, phone: { color: '#08764F', fontSize: 20 }, settings: { alignSelf: 'center', minHeight: 50, paddingHorizontal: 13, borderRadius: 20, backgroundColor: '#EAF2ED', flexDirection: 'row', alignItems: 'center', gap: 8, ...shadow }, settingsIcon: { width: 40, height: 40 }, settingsText: { color: '#08764F', fontSize: 17 }, avatarWrap: { width: 145, alignItems: 'center', justifyContent: 'center' }, avatar: { width: 138, height: 138, borderRadius: 69, backgroundColor: '#DDF0E6' }, camera: { position: 'absolute', left: 0, bottom: 20, width: 47, height: 47, borderRadius: 24, backgroundColor: '#E4EEE8', alignItems: 'center', justifyContent: 'center', ...shadow }, cameraIcon: { width: 36, height: 36 },
  addresses: { marginTop: 15, padding: 17, borderRadius: 32, backgroundColor: '#E4EEE8', ...shadow }, sectionHeader: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }, sectionTitle: { color: '#08764F', fontSize: 27, textAlign: 'right', marginBottom: 13 }, add: { width: 48, height: 48 }, addressGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 12 }, address: { width: '48%', minHeight: 155, padding: 13, borderRadius: 28, backgroundColor: '#EAF2ED', alignItems: 'center', ...shadow }, addressIcon: { position: 'absolute', right: 11, top: 11, width: 39, height: 39 }, addressTitle: { color: '#FF6554', fontSize: 22, marginTop: 17 }, addressText: { color: '#FF6554', fontSize: 15, lineHeight: 21, textAlign: 'center', marginTop: 12 }, defaultText: { color: '#08764F', fontSize: 13, marginTop: 5 }, addressForm: { marginBottom: 15, padding: 12, borderRadius: 25, backgroundColor: '#DCE9E2' }, input: { minHeight: 50, marginBottom: 9, paddingHorizontal: 14, borderRadius: 20, backgroundColor: '#EAF2ED', color: '#08764F', fontSize: 17, ...shadow }, saveAddress: { minHeight: 53, borderRadius: 24, backgroundColor: '#08764F', alignItems: 'center', justifyContent: 'center' }, saveAddressText: { color: 'white', fontSize: 20 }, disabled: { opacity: 0.45 },
  history: { marginTop: 15, padding: 17, borderRadius: 32, backgroundColor: '#E4EEE8', ...shadow }, order: { minHeight: 175, marginBottom: 13, padding: 14, borderRadius: 28, backgroundColor: '#EAF2ED', flexDirection: 'row', alignItems: 'center', gap: 13, ...shadow }, orderCopy: { flex: 1 }, orderDate: { color: '#08764F', fontSize: 16, textAlign: 'center' }, orderStatus: { color: '#FF6554', fontSize: 25, textAlign: 'center', marginVertical: 11 }, orderMeta: { color: '#FF6554', fontSize: 18, textAlign: 'center' }, orderImage: { width: 125, height: 135, borderRadius: 22 },
  integration: { color: '#8E453D', fontSize: 16, lineHeight: 23, textAlign: 'center', padding: 11 }, error: { color: '#B32727' }, signIn: { marginTop: 120, padding: 25, borderRadius: 30, backgroundColor: '#E4EEE8', alignItems: 'center', ...shadow }, state: { marginTop: 100, padding: 24, borderRadius: 28, backgroundColor: '#E4EEE8', alignItems: 'center', ...shadow }, primary: { minHeight: 53, paddingHorizontal: 24, borderRadius: 25, backgroundColor: '#08764F', alignItems: 'center', justifyContent: 'center' }, primaryText: { color: 'white', fontSize: 19 },
});
