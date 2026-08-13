import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import * as ImagePicker from 'expo-image-picker';
import { router } from 'expo-router';
import { useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  Image,
  Pressable,
  ScrollView,
  StyleSheet,
  TextInput,
  View,
} from 'react-native';
import { catalogAssets } from '@/features/catalog/assets';
import { CommerceBottomNav } from '@/features/catalog/CommerceChrome';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { loadSession } from '@/shared/auth/session-store';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import {
  createAddress,
  loadAddresses,
  loadOrders,
  loadProfile,
  uploadProfileImage,
  type CreateAddressInput,
} from './commerce-api';

const emptyAddress: CreateAddressInput = {
  label: '',
  city: '',
  district: '',
  addressLine: '',
};
const emptyOrders = {
  content: [],
  page: 0,
  size: 20,
  totalElements: 0,
  totalPages: 0,
  last: true,
} as const;

async function loadProfilePageData() {
  const [profile, addresses, orders] = await Promise.allSettled([
    loadProfile(),
    loadAddresses(),
    loadOrders(),
  ]);
  if (profile.status === 'rejected') throw profile.reason;
  return {
    profile: profile.value,
    addresses: addresses.status === 'fulfilled' ? addresses.value : [],
    orders: orders.status === 'fulfilled' ? orders.value : emptyOrders,
    addressesUnavailable: addresses.status === 'rejected',
    ordersUnavailable: orders.status === 'rejected',
  };
}

export function ProfileScreen() {
  const locale = getLocale();
  const rtl = locale === 'ar';
  const queryClient = useQueryClient();
  const [showAddressForm, setShowAddressForm] = useState(false);
  const [addressDraft, setAddressDraft] =
    useState<CreateAddressInput>(emptyAddress);
  const [imagePickerError, setImagePickerError] = useState<string | null>(null);
  const account = useQuery({
    queryKey: ['mobile', 'customer', 'profile-screen'],
    queryFn: async () => {
      if (!(await loadSession())) return null;
      return loadProfilePageData();
    },
    retry: false,
  });
  const addAddress = useMutation({
    mutationFn: () => createAddress(addressDraft),
    onSuccess: async () => {
      setAddressDraft(emptyAddress);
      setShowAddressForm(false);
      await queryClient.invalidateQueries({
        queryKey: ['mobile', 'customer', 'profile-screen'],
      });
    },
  });
  const avatarUpload = useMutation({
    mutationFn: uploadProfileImage,
    onSuccess: async () => {
      setImagePickerError(null);
      await queryClient.invalidateQueries({
        queryKey: ['mobile', 'customer', 'profile-screen'],
      });
    },
  });

  const chooseProfileImage = (source: 'camera' | 'gallery') => {
    void (async () => {
      setImagePickerError(null);
      const permission =
        source === 'camera'
          ? await ImagePicker.requestCameraPermissionsAsync()
          : await ImagePicker.requestMediaLibraryPermissionsAsync();
      if (!permission.granted) {
        setImagePickerError(
          rtl
            ? 'يلزم السماح بالوصول لاختيار صورة الحساب.'
            : 'Permission is required to choose a profile photo.',
        );
        return;
      }
      const options: ImagePicker.ImagePickerOptions = {
        mediaTypes: ['images'],
        allowsEditing: true,
        aspect: [1, 1],
        quality: 0.85,
      };
      const result =
        source === 'camera'
          ? await ImagePicker.launchCameraAsync(options)
          : await ImagePicker.launchImageLibraryAsync(options);
      if (!result.canceled && result.assets[0]) {
        avatarUpload.mutate(result.assets[0]);
      }
    })().catch(() => {
      setImagePickerError(
        rtl ? 'تعذر فتح مصدر الصورة.' : 'The image source could not be opened.',
      );
    });
  };

  const showImageSourcePicker = () => {
    Alert.alert(
      rtl ? 'تغيير صورة الحساب' : 'Change profile photo',
      rtl ? 'اختر مصدر الصورة' : 'Choose a photo source',
      [
        {
          text: rtl ? 'الكاميرا' : 'Camera',
          onPress: () => chooseProfileImage('camera'),
        },
        {
          text: rtl ? 'معرض الصور' : 'Photo gallery',
          onPress: () => chooseProfileImage('gallery'),
        },
        { text: rtl ? 'إلغاء' : 'Cancel', style: 'cancel' },
      ],
    );
  };
  const validAddress = Object.values(addressDraft)
    .slice(0, 4)
    .every((value) => typeof value === 'string' && value.trim().length > 0);
  const data = account.data;

  return (
    <ScreenBackground source={catalogAssets.profileBackground}>
      <View style={styles.root}>
        <ScrollView bounces={false} contentContainerStyle={styles.page}>
          <View style={styles.header}>
            <Image source={catalogAssets.cart} style={styles.cart} />
            <Text style={styles.title}>
              {rtl ? 'بيانات حسابك' : 'Your account'}
            </Text>
            <Pressable onPress={() => router.back()}>
              <Image source={catalogAssets.back} style={styles.back} />
            </Pressable>
          </View>
          {account.isLoading ? (
            <StateCard
              text={rtl ? 'جارٍ تحميل حسابك…' : 'Loading your account…'}
            />
          ) : null}
          {data === null ? (
            <View style={styles.signIn}>
              <Text style={styles.integration}>
                {rtl
                  ? 'سجل الدخول لعرض بياناتك وعناوينك وطلباتك.'
                  : 'Sign in to view your profile, addresses, and orders.'}
              </Text>
              <Pressable
                onPress={() => router.replace('/auth')}
                style={styles.primary}
              >
                <Text style={styles.primaryText}>
                  {rtl ? 'تسجيل الدخول' : 'Sign in'}
                </Text>
              </Pressable>
            </View>
          ) : null}
          {account.isError ? (
            <StateCard
              error
              text={
                rtl
                  ? 'تعذر تحميل بيانات حسابك من الخادم.'
                  : 'Your account data could not be loaded from the backend.'
              }
              onRetry={() => void account.refetch()}
            />
          ) : null}
          {data ? (
            <>
              <View style={styles.identity}>
                <View style={styles.identityCopy}>
                  <Text numberOfLines={2} style={styles.name}>
                    {data.profile.fullName || '—'}
                  </Text>
                  <View style={styles.contact}>
                    <Text numberOfLines={1} style={styles.email}>
                      {data.profile.email || '—'}
                    </Text>
                    <Image
                      source={catalogAssets.profile.email}
                      style={styles.contactIcon}
                    />
                  </View>
                  <View style={styles.contact}>
                    <Text style={styles.phone}>
                      {formatPhone(data.profile.phone)}
                    </Text>
                    <Image
                      source={catalogAssets.profile.phone}
                      style={styles.contactIcon}
                    />
                  </View>
                  <View style={styles.identityActions}>
                    <Pressable
                      accessibilityLabel={rtl ? 'الإعدادات' : 'Settings'}
                      accessibilityRole="button"
                      onPress={() => router.push('/settings')}
                      style={styles.iconButton}
                    >
                      <Image
                        source={catalogAssets.profile.settings}
                        style={styles.settingsIcon}
                      />
                    </Pressable>
                    <Pressable
                      accessibilityLabel={rtl ? 'الدعم' : 'Support'}
                      accessibilityRole="button"
                      onPress={() => router.push('/support')}
                      style={styles.iconButton}
                    >
                      <Image
                        source={catalogAssets.support}
                        style={styles.supportIcon}
                      />
                    </Pressable>
                  </View>
                </View>
                <View style={styles.avatarWrap}>
                  <Image
                    source={
                      data.profile.profileImageUrl
                        ? { uri: data.profile.profileImageUrl }
                        : catalogAssets.profileAvatar
                    }
                    resizeMode={
                      data.profile.profileImageUrl ? 'cover' : 'contain'
                    }
                    style={styles.avatar}
                  />
                  <Pressable
                    accessibilityLabel={
                      rtl ? 'تغيير صورة الحساب' : 'Change profile photo'
                    }
                    accessibilityRole="button"
                    disabled={avatarUpload.isPending}
                    onPress={showImageSourcePicker}
                    style={styles.camera}
                  >
                    {avatarUpload.isPending ? (
                      <ActivityIndicator color="#08764F" size="small" />
                    ) : (
                      <Image
                        source={catalogAssets.profile.camera}
                        style={styles.cameraIcon}
                      />
                    )}
                  </Pressable>
                </View>
              </View>
              {imagePickerError || avatarUpload.isError ? (
                <Text accessibilityRole="alert" style={styles.imageError}>
                  {imagePickerError ||
                    (rtl
                      ? 'تعذر تحديث صورة الحساب. حاول مرة أخرى.'
                      : 'The profile photo could not be updated. Try again.')}
                </Text>
              ) : null}
              <View style={styles.addresses}>
                <View style={styles.sectionHeader}>
                  <Pressable
                    testID="add-address-toggle"
                    onPress={() => setShowAddressForm((value) => !value)}
                  >
                    <Image
                      source={catalogAssets.profile.add}
                      style={styles.add}
                    />
                  </Pressable>
                  <Text style={styles.sectionTitle}>
                    {rtl ? 'العناوين المحفوظة:' : 'Saved addresses'}
                  </Text>
                </View>
                {showAddressForm ? (
                  <View style={styles.addressForm}>
                    {(
                      ['label', 'city', 'district', 'addressLine'] as const
                    ).map((key) => (
                      <TextInput
                        key={key}
                        testID={`address-${key}`}
                        value={addressDraft[key]}
                        onChangeText={(value) =>
                          setAddressDraft((current) => ({
                            ...current,
                            [key]: value,
                          }))
                        }
                        placeholder={
                          rtl
                            ? (
                                {
                                  label: 'اسم العنوان',
                                  city: 'المدينة',
                                  district: 'الحي',
                                  addressLine: 'تفاصيل العنوان',
                                } as const
                              )[key]
                            : (
                                {
                                  label: 'Address label',
                                  city: 'City',
                                  district: 'District',
                                  addressLine: 'Address details',
                                } as const
                              )[key]
                        }
                        placeholderTextColor="#08764F"
                        style={[
                          styles.input,
                          {
                            fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks',
                            textAlign: rtl ? 'right' : 'left',
                          },
                        ]}
                      />
                    ))}
                    <Pressable
                      testID="save-address"
                      disabled={!validAddress || addAddress.isPending}
                      onPress={() => addAddress.mutate()}
                      style={[
                        styles.saveAddress,
                        (!validAddress || addAddress.isPending) &&
                          styles.disabled,
                      ]}
                    >
                      <Text style={styles.saveAddressText}>
                        {rtl ? 'حفظ العنوان' : 'Save address'}
                      </Text>
                    </Pressable>
                    {addAddress.isError ? (
                      <Text accessibilityRole="alert" style={styles.error}>
                        {rtl
                          ? 'رفض الخادم حفظ العنوان.'
                          : 'The backend rejected this address.'}
                      </Text>
                    ) : null}
                  </View>
                ) : null}
                <View style={styles.addressGrid}>
                  {(rtl ? [...data.addresses].reverse() : data.addresses).map(
                    (address) => {
                      const isWorkAddress = /work|عمل/i.test(address.label);

                      return (
                        <View key={address.id} style={styles.address}>
                          <Image
                            source={
                              isWorkAddress
                                ? catalogAssets.profile.work
                                : catalogAssets.profile.home
                            }
                            style={styles.addressIcon}
                          />
                          <Text style={styles.addressTitle}>
                            {address.label}
                          </Text>
                          <Text style={styles.addressText}>
                            {address.city}، {address.district}
                            {`\n${address.addressLine}`}
                          </Text>
                          {address.defaultAddress ? (
                            <Text style={styles.defaultText}>
                              {rtl ? 'الافتراضي' : 'Default'}
                            </Text>
                          ) : null}
                        </View>
                      );
                    },
                  )}
                </View>
                {data.addressesUnavailable ? (
                  <InlineUnavailable
                    text={
                      rtl
                        ? 'تعذر تحميل العناوين المحفوظة.'
                        : 'Saved addresses could not be loaded.'
                    }
                    onRetry={() => void account.refetch()}
                  />
                ) : !data.addresses.length ? (
                  <Text style={styles.integration}>
                    {rtl ? 'لا توجد عناوين محفوظة.' : 'No saved addresses.'}
                  </Text>
                ) : null}
              </View>
              <View style={styles.history}>
                <View style={styles.historyHeader}>
                  <Text style={styles.sectionTitle}>
                    {rtl ? 'تاريخ الطلبات:' : 'Order history'}
                  </Text>
                </View>
                {data.orders.content.map((order) => (
                  <Pressable
                    key={order.id}
                    accessibilityRole="button"
                    onPress={() => router.push(`/orders/${order.id}`)}
                    style={styles.order}
                  >
                    <View style={styles.orderCopy}>
                      <View style={styles.datePill}>
                        <Text style={styles.orderDate}>
                          {rtl ? 'التاريخ: ' : 'Date: '}
                          {formatDate(order.placedAt, locale)}
                        </Text>
                      </View>
                      <Text style={styles.orderStatus}>
                        {statusLabel(order.status, rtl)}
                      </Text>
                      <View style={styles.orderTotal}>
                        <Image
                          source={catalogAssets.currency}
                          style={styles.currencyIcon}
                        />
                        <Text style={styles.orderPrice}>
                          {order.grandTotal}
                        </Text>
                        <Text numberOfLines={1} style={styles.orderId}>
                          {shortOrderId(order.id)}
                        </Text>
                      </View>
                    </View>
                    <Image
                      source={catalogAssets.profileOrderImage}
                      style={styles.orderImage}
                    />
                  </Pressable>
                ))}
                {data.ordersUnavailable ? (
                  <InlineUnavailable
                    text={
                      rtl
                        ? 'تعذر تحميل سجل الطلبات.'
                        : 'Order history could not be loaded.'
                    }
                    onRetry={() => void account.refetch()}
                  />
                ) : !data.orders.content.length ? (
                  <Text style={styles.integration}>
                    {rtl ? 'لا توجد طلبات سابقة.' : 'No previous orders.'}
                  </Text>
                ) : null}
              </View>
            </>
          ) : null}
        </ScrollView>
        <CommerceBottomNav active="profile" />
      </View>
    </ScreenBackground>
  );
}

function statusLabel(value: string, rtl: boolean): string {
  const ar: Record<string, string> = {
    PLACED: 'تم إنشاء الطلب',
    ACCEPTED: 'تم تأكيد الطلب',
    PREPARING: 'جاري التحضير',
    READY: 'جاهز',
    OUT_FOR_DELIVERY: 'خرج للتوصيل',
    COMPLETED: 'تم توصيل الطلب',
    CANCELLED: 'ملغي',
    REFUNDED: 'تم الاسترداد',
  };
  return rtl ? (ar[value] ?? value) : value.replaceAll('_', ' ').toLowerCase();
}
function formatDate(value: string | undefined, locale: 'ar' | 'en'): string {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isNaN(date.valueOf())
    ? value
    : new Intl.DateTimeFormat(locale === 'ar' ? 'ar-SA' : 'en-GB', {
        dateStyle: 'medium',
        timeStyle: 'short',
        timeZone: 'Asia/Riyadh',
      }).format(date);
}
function formatPhone(value: string | undefined): string {
  if (!value) return '—';
  const match = /^\+966(5\d{8})$/.exec(value.replaceAll(' ', ''));
  if (!match) return value;
  const local = `0${match[1]}`;
  return `${local.slice(0, 3)} ${local.slice(3, 6)} ${local.slice(6)}`;
}
function shortOrderId(value: string): string {
  return value.startsWith('LQ-')
    ? value
    : `LQ-${value.slice(0, 8).toUpperCase()}`;
}
function StateCard({
  text,
  error,
  onRetry,
}: {
  text: string;
  error?: boolean;
  onRetry?: () => void;
}) {
  return (
    <View style={styles.state}>
      <Text
        accessibilityRole={error ? 'alert' : undefined}
        style={[styles.integration, error && styles.error]}
      >
        {text}
      </Text>
      {onRetry ? (
        <Pressable onPress={onRetry} style={styles.primary}>
          <Text style={styles.primaryText}>Retry / إعادة المحاولة</Text>
        </Pressable>
      ) : null}
    </View>
  );
}
function InlineUnavailable({
  text,
  onRetry,
}: {
  text: string;
  onRetry(): void;
}) {
  return (
    <View style={styles.inlineUnavailable}>
      <Text accessibilityRole="alert" style={styles.inlineError}>
        {text}
      </Text>
      <Pressable accessibilityRole="button" onPress={onRetry}>
        <Text style={styles.inlineRetry}>Retry / إعادة المحاولة</Text>
      </Pressable>
    </View>
  );
}

const shadow = {
  shadowColor: '#18251E',
  shadowOffset: { width: 0, height: 5 },
  shadowOpacity: 0.27,
  shadowRadius: 7,
  elevation: 7,
} as const;
const styles = StyleSheet.create({
  root: { flex: 1 },
  page: { paddingHorizontal: 17, paddingBottom: 28 },
  header: {
    height: 82,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  cart: { width: 50, height: 50 },
  back: { width: 46, height: 46 },
  title: { color: '#08764F', fontSize: 27 },
  identity: {
    minHeight: 150,
    padding: 14,
    borderRadius: 28,
    backgroundColor: '#E4EEE8',
    flexDirection: 'row',
    direction: 'ltr',
    gap: 8,
    ...shadow,
  },
  identityCopy: { flex: 1, justifyContent: 'center', alignItems: 'center' },
  name: { color: '#08764F', fontSize: 25, lineHeight: 31, textAlign: 'center' },
  contact: {
    minHeight: 32,
    width: '100%',
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 7,
  },
  contactIcon: { width: 30, height: 30 },
  email: { flexShrink: 1, color: '#08764F', fontSize: 17, textAlign: 'center' },
  phone: { color: '#08764F', fontSize: 17 },
  identityActions: {
    flexDirection: 'row',
    direction: 'ltr',
    gap: 8,
    marginTop: 3,
  },
  iconButton: {
    width: 39,
    height: 39,
    borderRadius: 13,
    backgroundColor: '#EAF2ED',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  settingsIcon: { width: 34, height: 34 },
  supportIcon: { width: 29, height: 29 },
  avatarWrap: { width: 116, alignItems: 'center', justifyContent: 'center' },
  avatar: {
    width: 108,
    height: 108,
    borderRadius: 54,
    backgroundColor: '#DDF0E6',
  },
  camera: {
    position: 'absolute',
    left: 0,
    bottom: 8,
    width: 39,
    height: 39,
    borderRadius: 20,
    backgroundColor: '#E4EEE8',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  cameraIcon: { width: 30, height: 30 },
  imageError: {
    marginTop: 10,
    color: '#C53A2D',
    fontSize: 13,
    textAlign: 'center',
  },
  addresses: {
    marginTop: 15,
    padding: 15,
    borderRadius: 28,
    backgroundColor: '#E4EEE8',
    ...shadow,
  },
  sectionHeader: {
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  sectionTitle: {
    color: '#08764F',
    fontSize: 24,
    textAlign: 'right',
    marginBottom: 10,
  },
  historyHeader: {
    width: '100%',
    flexDirection: 'row',
    direction: 'ltr',
    justifyContent: 'flex-end',
  },
  add: { width: 42, height: 42 },
  addressGrid: {
    flexDirection: 'row',
    direction: 'ltr',
    flexWrap: 'wrap',
    gap: 10,
  },
  address: {
    width: '48%',
    minHeight: 120,
    padding: 11,
    borderRadius: 24,
    backgroundColor: '#EAF2ED',
    alignItems: 'center',
    ...shadow,
  },
  addressIcon: {
    position: 'absolute',
    right: 9,
    top: 9,
    width: 34,
    height: 34,
  },
  addressTitle: { color: '#FF6554', fontSize: 20, marginTop: 12 },
  addressText: {
    color: '#FF6554',
    fontSize: 14,
    lineHeight: 19,
    textAlign: 'center',
    marginTop: 8,
  },
  defaultText: { color: '#08764F', fontSize: 12, marginTop: 4 },
  addressForm: {
    marginBottom: 13,
    padding: 11,
    borderRadius: 22,
    backgroundColor: '#DCE9E2',
  },
  input: {
    minHeight: 48,
    marginBottom: 8,
    paddingHorizontal: 14,
    borderRadius: 20,
    backgroundColor: '#EAF2ED',
    color: '#08764F',
    fontSize: 17,
    ...shadow,
  },
  saveAddress: {
    minHeight: 49,
    borderRadius: 23,
    backgroundColor: '#08764F',
    alignItems: 'center',
    justifyContent: 'center',
  },
  saveAddressText: { color: 'white', fontSize: 19 },
  disabled: { opacity: 0.45 },
  history: {
    marginTop: 15,
    padding: 15,
    borderRadius: 28,
    backgroundColor: '#E4EEE8',
    ...shadow,
  },
  order: {
    minHeight: 128,
    marginBottom: 12,
    padding: 11,
    borderRadius: 25,
    backgroundColor: '#EAF2ED',
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    gap: 11,
    ...shadow,
  },
  orderCopy: { flex: 1, alignItems: 'center' },
  datePill: {
    minHeight: 34,
    width: '100%',
    paddingHorizontal: 9,
    borderRadius: 18,
    backgroundColor: '#F1F6F3',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  orderDate: { color: '#08764F', fontSize: 13, textAlign: 'center' },
  orderStatus: {
    color: '#FF6554',
    fontSize: 22,
    textAlign: 'center',
    marginVertical: 8,
  },
  orderTotal: {
    maxWidth: '100%',
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 4,
  },
  currencyIcon: { width: 18, height: 18 },
  orderPrice: { color: '#FF6554', fontSize: 23 },
  orderId: { flexShrink: 1, color: '#FF6554', fontSize: 15 },
  orderImage: { width: 98, height: 106, borderRadius: 20 },
  integration: {
    color: '#8E453D',
    fontSize: 16,
    lineHeight: 23,
    textAlign: 'center',
    padding: 11,
  },
  error: { color: '#B32727' },
  inlineUnavailable: { alignItems: 'center', padding: 10 },
  inlineError: { color: '#B32727', fontSize: 15, textAlign: 'center' },
  inlineRetry: {
    color: '#08764F',
    fontSize: 15,
    textDecorationLine: 'underline',
    marginTop: 5,
  },
  signIn: {
    marginTop: 120,
    padding: 25,
    borderRadius: 30,
    backgroundColor: '#E4EEE8',
    alignItems: 'center',
    ...shadow,
  },
  state: {
    marginTop: 100,
    padding: 24,
    borderRadius: 28,
    backgroundColor: '#E4EEE8',
    alignItems: 'center',
    ...shadow,
  },
  primary: {
    minHeight: 53,
    paddingHorizontal: 24,
    borderRadius: 25,
    backgroundColor: '#08764F',
    alignItems: 'center',
    justifyContent: 'center',
  },
  primaryText: { color: 'white', fontSize: 19 },
});
