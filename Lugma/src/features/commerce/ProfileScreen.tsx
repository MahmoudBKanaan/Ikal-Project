import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import * as ImagePicker from 'expo-image-picker';
import * as Location from 'expo-location';
import { router } from 'expo-router';
import { useEffect, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Animated,
  Easing,
  Image,
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  View,
} from 'react-native';
import { catalogAssets } from '@/features/catalog/assets';
import { useSupportComplaint } from './use-support-complaint';
import { CommerceBottomNav } from '@/features/catalog/CommerceChrome';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { loadSession } from '@/shared/auth/session-store';
import { useConnectivity } from '@/shared/connectivity/ConnectivityProvider';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import { AppTextInput as TextInput } from '@/shared/ui/AppTextInput';
import {
  createAddress,
  deleteAddress,
  loadAddresses,
  loadOrders,
  loadProfile,
  makeDefaultAddress,
  resolveProfileImageContentType,
  updateAddress,
  uploadProfileImage,
  type CreateAddressInput,
  type CustomerAddress,
  type LocationRecord,
} from './commerce-api';
import { GuestSignInCard } from './GuestSignInCard';
import { LocationSearchField } from './LocationSearchField';
import {
  cityRecordFromAddress,
  localizedLocationName,
  neighborhoodBelongsToCity,
  neighborhoodRecordFromAddress,
} from './location-display';
import { useLocationSearch } from './use-location-search';
import { customerOrderNumber } from './order-number';
import { allocateProfileImageFilename } from './profile-image-filename';
import {
  mapProfileImageFailure,
  profileImageErrorMessage,
} from './profile-image-errors';

const PROFILE_NAME_LOOP_GAP = 34;
const PROFILE_NAME_SCROLL_SPEED = 36;
const ADDRESS_TITLE_LOOP_GAP = 24;
const ADDRESS_TITLE_SCROLL_SPEED = 32;

type AddressDraft = Omit<CreateAddressInput, 'latitude' | 'longitude'> &
  Partial<Pick<CreateAddressInput, 'latitude' | 'longitude'>>;

const emptyAddress: AddressDraft = {
  label: '',
  cityId: '',
  neighborhoodId: '',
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
  const { isOnline } = useConnectivity();
  const locale = getLocale();
  const rtl = locale === 'ar';
  const { openSupport, supportHost } = useSupportComplaint();
  const queryClient = useQueryClient();
  const [showAddressForm, setShowAddressForm] = useState(false);
  const [addressesExpanded, setAddressesExpanded] = useState(false);
  const [addressDraft, setAddressDraft] = useState<AddressDraft>(emptyAddress);
  const [selectedCity, setSelectedCity] = useState<LocationRecord | null>(null);
  const [selectedNeighborhood, setSelectedNeighborhood] =
    useState<LocationRecord | null>(null);
  const [editingAddressId, setEditingAddressId] = useState<string | null>(null);
  const [gpsCaptured, setGpsCaptured] = useState(false);
  const [gpsLocating, setGpsLocating] = useState(false);
  const [gpsError, setGpsError] = useState<string>();
  const gpsRequestId = useRef(0);
  const locationSearch = useLocationSearch(selectedCity?.id);
  const [imagePickerError, setImagePickerError] = useState<string | null>(null);
  const [imageSourceOpen, setImageSourceOpen] = useState(false);
  const [localPreviewUri, setLocalPreviewUri] = useState<string | null>(null);
  const [addressPendingDelete, setAddressPendingDelete] = useState<{
    id: string;
    label: string;
  } | null>(null);
  const resetAddressForm = () => {
    gpsRequestId.current += 1;
    setAddressDraft(emptyAddress);
    setSelectedCity(null);
    setSelectedNeighborhood(null);
    setEditingAddressId(null);
    setGpsCaptured(false);
    setGpsLocating(false);
    setGpsError(undefined);
    locationSearch.setCityQuery('');
    locationSearch.setNeighborhoodQuery('');
    setShowAddressForm(false);
  };
  const startEditAddress = (address: CustomerAddress) => {
    gpsRequestId.current += 1;
    setEditingAddressId(address.id);
    setAddressDraft({
      label: address.label,
      cityId: address.cityId ?? '',
      neighborhoodId: address.neighborhoodId ?? '',
      addressLine: address.addressLine,
    });
    setSelectedCity(cityRecordFromAddress(address, locale));
    setSelectedNeighborhood(neighborhoodRecordFromAddress(address, locale));
    setGpsCaptured(false);
    setGpsLocating(false);
    setGpsError(undefined);
    locationSearch.setCityQuery('');
    locationSearch.setNeighborhoodQuery('');
    setAddressesExpanded(true);
    setShowAddressForm(true);
  };
  const account = useQuery({
    queryKey: ['mobile', 'customer', 'profile-screen', locale],
    queryFn: async () => {
      if (!(await loadSession())) return null;
      return loadProfilePageData();
    },
    retry: false,
  });
  const addAddress = useMutation({
    mutationFn: () => createAddress(requireCompleteAddress(addressDraft)),
    onSuccess: async () => {
      resetAddressForm();
      await queryClient.invalidateQueries({
        queryKey: ['mobile', 'customer', 'profile-screen'],
      });
    },
  });
  const avatarUpload = useMutation({
    mutationFn: uploadProfileImage,
    onSuccess: async (uploaded) => {
      setImagePickerError(null);
      await queryClient.invalidateQueries({
        queryKey: ['mobile', 'customer', 'profile-screen'],
      });
      if (uploaded.profileImageUrl) {
        setLocalPreviewUri(null);
      }
    },
    onError: (error) => {
      setLocalPreviewUri(null);
      setImagePickerError(mapProfileImageFailure(error, locale));
    },
  });
  const updateDraftAddress = useMutation({
    mutationFn: function updateDraftAddress(addressId: string) {
      return updateAddress(addressId, requireCompleteAddress(addressDraft));
    },
    onSuccess: async () => {
      resetAddressForm();
      await queryClient.invalidateQueries({
        queryKey: ['mobile', 'customer', 'profile-screen'],
      });
    },
  });
  const setDefaultAddress = useMutation({
    mutationFn: makeDefaultAddress,
    onSuccess: async () => {
      await queryClient.invalidateQueries({
        queryKey: ['mobile', 'customer', 'profile-screen'],
      });
    },
  });
  const removeAddress = useMutation({
    mutationFn: deleteAddress,
    onSuccess: async () => {
      setAddressPendingDelete(null);
      await queryClient.invalidateQueries({
        queryKey: ['mobile', 'customer', 'profile-screen'],
      });
    },
  });

  const chooseProfileImage = (source: 'camera' | 'gallery') => {
    setImageSourceOpen(false);
    void (async () => {
      setImagePickerError(null);
      const permission =
        source === 'camera'
          ? await ImagePicker.requestCameraPermissionsAsync()
          : await ImagePicker.requestMediaLibraryPermissionsAsync();
      if (!permission.granted) {
        setImagePickerError(
          profileImageErrorMessage('PERMISSION_DENIED', locale),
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
        const asset = result.assets[0];
        const contentType = resolveProfileImageContentType(asset);
        if (!contentType) {
          setImagePickerError(
            profileImageErrorMessage('UNSUPPORTED_FORMAT', locale),
          );
          setLocalPreviewUri(null);
          return;
        }
        if (!data?.profile.id) {
          setImagePickerError(
            rtl
              ? 'تعذر تحديد حساب العميل لرفع الصورة.'
              : 'The customer account could not be identified for this upload.',
          );
          return;
        }
        const uploadFilename = await allocateProfileImageFilename(
          data.profile.id,
          data.profile.fullName,
          contentType,
        );
        setLocalPreviewUri(asset.uri);
        avatarUpload.mutate({ ...asset, uploadFilename });
      }
    })().catch(() => {
      setImagePickerError(
        rtl ? 'تعذر فتح مصدر الصورة.' : 'The image source could not be opened.',
      );
    });
  };

  const showImageSourcePicker = () => setImageSourceOpen(true);
  const invalidateGpsCapture = () => {
    gpsRequestId.current += 1;
    setGpsCaptured(false);
    setGpsLocating(false);
    setGpsError(undefined);
    setAddressDraft((current) => ({
      ...current,
      latitude: undefined,
      longitude: undefined,
    }));
  };
  const captureAutomaticLocation = async () => {
    if (!selectedCity || !selectedNeighborhood || gpsLocating) return;
    const requestId = ++gpsRequestId.current;
    setGpsLocating(true);
    setGpsCaptured(false);
    setGpsError(undefined);
    setAddressDraft((current) => ({
      ...current,
      latitude: undefined,
      longitude: undefined,
    }));
    try {
      const permission = await Location.requestForegroundPermissionsAsync();
      if (requestId !== gpsRequestId.current) return;
      if (!permission.granted) {
        setGpsError(
          rtl
            ? 'يجب السماح بالوصول إلى الموقع لحفظ العنوان.'
            : 'Location permission is required to save the address.',
        );
        return;
      }
      if (!(await Location.hasServicesEnabledAsync())) {
        if (requestId !== gpsRequestId.current) return;
        setGpsError(
          rtl
            ? 'فعّل خدمات الموقع في الجهاز ثم حاول مرة أخرى.'
            : 'Enable device location services and try again.',
        );
        return;
      }
      const position = await Location.getCurrentPositionAsync({
        accuracy: Location.Accuracy.High,
      });
      if (requestId !== gpsRequestId.current) return;
      const latitude = Number(position.coords.latitude.toFixed(6));
      const longitude = Number(position.coords.longitude.toFixed(6));
      if (!validCoordinates(latitude, longitude)) {
        throw new Error('Invalid GPS coordinates');
      }
      setAddressDraft((current) => ({ ...current, latitude, longitude }));
      setGpsCaptured(true);
    } catch {
      if (requestId !== gpsRequestId.current) return;
      setGpsError(
        rtl
          ? 'تعذر تحديد موقعك تلقائياً. حاول مرة أخرى.'
          : 'Your location could not be determined automatically. Try again.',
      );
    } finally {
      if (requestId === gpsRequestId.current) setGpsLocating(false);
    }
  };
  const validAddress =
    addressDraft.label.trim().length > 0 &&
    addressDraft.addressLine.trim().length > 0 &&
    selectedCity?.id === addressDraft.cityId &&
    selectedNeighborhood?.id === addressDraft.neighborhoodId &&
    neighborhoodBelongsToCity(selectedNeighborhood, selectedCity?.id) &&
    gpsCaptured &&
    validCoordinates(addressDraft.latitude, addressDraft.longitude);
  const data = account.data;

  return (
    <ScreenBackground source={catalogAssets.profileBackground}>
      <View style={styles.root}>
        <ScrollView bounces={false} contentContainerStyle={styles.page}>
          <View
            testID="profile-header"
            style={[styles.header, !rtl && styles.englishPhysicalReverse]}
          >
            <Pressable
              accessibilityLabel={rtl ? 'فتح السلة' : 'Open cart'}
              accessibilityRole="button"
              onPress={() => router.push('/cart')}
              testID="profile-cart-button"
            >
              <Image
                source={catalogAssets.cart}
                style={[styles.cart, !rtl && styles.cartEnglish]}
                testID="profile-cart-icon"
              />
            </Pressable>
            <Text style={styles.title}>
              {rtl ? 'بيانات حسابك' : 'Your account'}
            </Text>
            <Pressable
              accessibilityLabel={rtl ? 'رجوع' : 'Back'}
              accessibilityRole="button"
              onPress={() => router.replace('/menu')}
              testID="profile-return"
            >
              <Image
                source={catalogAssets.back}
                style={[styles.back, !rtl && styles.backEnglish]}
                testID="profile-return-icon"
              />
            </Pressable>
          </View>
          {account.isLoading ? (
            <StateCard
              text={rtl ? 'جارٍ تحميل حسابك…' : 'Loading your account…'}
            />
          ) : null}
          {data === null ? <GuestSignInCard rtl={rtl} /> : null}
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
              <View
                testID="profile-identity-card"
                style={[
                  styles.identity,
                  !rtl && styles.englishPhysicalReverse,
                  rtl && styles.identityRtl,
                ]}
              >
                <View
                  testID="profile-identity-actions"
                  style={[
                    styles.identityActions,
                    !rtl && styles.englishPhysicalReverse,
                    !rtl && styles.identityActionsEnglish,
                    rtl && styles.identityActionsRtl,
                  ]}
                >
                  <Pressable
                    accessibilityLabel={rtl ? 'الإعدادات' : 'Settings'}
                    accessibilityRole="button"
                    onPress={() => router.push('/settings')}
                    style={styles.iconButton}
                    testID="profile-settings-button"
                  >
                    <Image
                      source={catalogAssets.profile.settings}
                      style={styles.settingsIcon}
                    />
                  </Pressable>
                  <Pressable
                    accessibilityLabel={rtl ? 'الدعم' : 'Contact us'}
                    accessibilityRole="button"
                    onPress={() => openSupport()}
                    style={styles.iconButton}
                    testID="profile-contact-button"
                  >
                    <Image
                      source={catalogAssets.support}
                      style={styles.supportIcon}
                    />
                  </Pressable>
                </View>
                <View
                  testID="profile-identity-copy"
                  style={styles.identityCopy}
                >
                  <LoopingProfileName
                    name={data.profile.fullName || '—'}
                    rtl={rtl}
                  />
                  <View
                    testID="profile-email-row"
                    style={[
                      styles.contact,
                      !rtl && styles.englishPhysicalReverse,
                    ]}
                  >
                    <Text
                      numberOfLines={1}
                      style={[styles.email, rtl && styles.contactTextRtl]}
                      testID="profile-email-text"
                    >
                      {data.profile.email || '—'}
                    </Text>
                    <Image
                      source={catalogAssets.profile.email}
                      style={styles.contactIcon}
                    />
                  </View>
                  <View
                    testID="profile-phone-row"
                    style={[
                      styles.contact,
                      styles.phoneRowSpacing,
                      !rtl && styles.englishPhysicalReverse,
                      !rtl && styles.phoneRowEnglish,
                      rtl && styles.phoneRowRtl,
                    ]}
                  >
                    <Text
                      numberOfLines={1}
                      style={[
                        styles.phone,
                        !rtl && styles.phoneEnglish,
                        rtl && styles.contactTextRtl,
                        rtl && styles.phoneTextRtl,
                      ]}
                      testID="profile-phone-text"
                    >
                      {formatPhone(data.profile.phone)}
                    </Text>
                    <Image
                      source={catalogAssets.profile.phone}
                      style={styles.contactIcon}
                    />
                  </View>
                </View>
                <View testID="profile-avatar-wrap" style={styles.avatarWrap}>
                  <Image
                    testID="profile-avatar-image"
                    source={
                      localPreviewUri ||
                      avatarUpload.data?.profileImageUrl ||
                      data.profile.profileImageUrl
                        ? {
                            uri:
                              localPreviewUri ??
                              avatarUpload.data?.profileImageUrl ??
                              data.profile.profileImageUrl,
                          }
                        : catalogAssets.profileAvatar
                    }
                    resizeMode={
                      localPreviewUri ||
                      avatarUpload.data?.profileImageUrl ||
                      data.profile.profileImageUrl
                        ? 'cover'
                        : 'contain'
                    }
                    style={styles.avatar}
                  />
                  <Pressable
                    accessibilityLabel={
                      rtl ? 'تغيير صورة الحساب' : 'Change profile photo'
                    }
                    accessibilityRole="button"
                    disabled={!isOnline || avatarUpload.isPending}
                    onPress={showImageSourcePicker}
                    style={[styles.camera, !rtl && styles.cameraEnglish]}
                  >
                    {avatarUpload.isPending ? (
                      <ActivityIndicator color="#08764F" size="small" />
                    ) : (
                      <Image
                        source={catalogAssets.profile.camera}
                        style={styles.cameraIcon}
                        testID="profile-camera-icon"
                      />
                    )}
                  </Pressable>
                </View>
              </View>
              {imagePickerError || avatarUpload.isError ? (
                <View
                  accessibilityRole="alert"
                  style={[
                    styles.imageMessageCard,
                    !rtl && styles.englishPhysicalReverse,
                    rtl && styles.imageMessageCardRtl,
                  ]}
                  testID="profile-image-message-card"
                >
                  <View style={styles.imageMessageAccent} />
                  <Text style={styles.imageError}>
                    {imagePickerError ||
                      (avatarUpload.error
                        ? mapProfileImageFailure(avatarUpload.error, locale)
                        : profileImageErrorMessage(
                            'COMPLETION_FAILED',
                            locale,
                          ))}
                  </Text>
                </View>
              ) : null}
              <View style={styles.addresses}>
                <View
                  testID="profile-addresses-header"
                  style={[
                    styles.sectionHeader,
                    !rtl && styles.englishPhysicalReverse,
                  ]}
                >
                  <View
                    style={styles.addressHeaderActions}
                    testID="profile-address-header-actions"
                  >
                    <Pressable
                      accessibilityLabel={
                        showAddressForm
                          ? rtl
                            ? 'إغلاق نموذج العنوان'
                            : 'Close address form'
                          : rtl
                            ? 'إضافة عنوان'
                            : 'Add address'
                      }
                      accessibilityRole="button"
                      hitSlop={5}
                      testID="add-address-toggle"
                      onPress={() => {
                        if (showAddressForm) {
                          resetAddressForm();
                          return;
                        }
                        setEditingAddressId(null);
                        setAddressDraft(emptyAddress);
                        setSelectedCity(null);
                        setSelectedNeighborhood(null);
                        gpsRequestId.current += 1;
                        setGpsCaptured(false);
                        setGpsLocating(false);
                        setGpsError(undefined);
                        locationSearch.setCityQuery('');
                        locationSearch.setNeighborhoodQuery('');
                        setShowAddressForm(true);
                      }}
                    >
                      <Image
                        source={catalogAssets.profile.add}
                        style={styles.add}
                      />
                    </Pressable>
                    <Pressable
                      accessibilityLabel={
                        addressesExpanded
                          ? rtl
                            ? 'إخفاء العناوين المحفوظة'
                            : 'Hide saved addresses'
                          : rtl
                            ? 'عرض العناوين المحفوظة'
                            : 'Show saved addresses'
                      }
                      accessibilityRole="button"
                      accessibilityState={{ expanded: addressesExpanded }}
                      hitSlop={5}
                      onPress={() =>
                        setAddressesExpanded((current) => !current)
                      }
                      style={styles.addressExpandButton}
                      testID="addresses-expand-toggle"
                    >
                      <AddressChevron expanded={addressesExpanded} />
                    </Pressable>
                  </View>
                  <Text
                    style={[
                      styles.sectionTitle,
                      !rtl && styles.englishSectionTitle,
                    ]}
                  >
                    {rtl ? 'العناوين المحفوظة:' : 'Saved addresses'}
                  </Text>
                </View>
                {showAddressForm ? (
                  <View style={styles.addressForm}>
                    <TextInput
                      testID="address-label"
                      value={addressDraft.label}
                      onChangeText={(value) =>
                        setAddressDraft((current) => ({
                          ...current,
                          label: value,
                        }))
                      }
                      placeholder={rtl ? 'اسم العنوان' : 'Address label'}
                      placeholderTextColor="#08764F"
                      style={[
                        styles.input,
                        {
                          fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks',
                          textAlign: rtl ? 'right' : 'left',
                        },
                      ]}
                    />
                    <LocationSearchField
                      testID="address-city"
                      label={rtl ? 'المدينة' : 'City'}
                      query={locationSearch.cityQuery}
                      selected={selectedCity}
                      results={locationSearch.cities}
                      loading={locationSearch.cityLoading}
                      error={locationSearch.cityError}
                      emptyLabel={
                        rtl ? 'لا توجد مدن مطابقة' : 'No matching cities'
                      }
                      locale={locale}
                      rtl={rtl}
                      onQueryChange={(value) => {
                        invalidateGpsCapture();
                        setSelectedCity(null);
                        setSelectedNeighborhood(null);
                        locationSearch.setNeighborhoodQuery('');
                        setAddressDraft((current) => ({
                          ...current,
                          cityId: '',
                          neighborhoodId: '',
                        }));
                        locationSearch.setCityQuery(value);
                      }}
                      onSelect={(city) => {
                        invalidateGpsCapture();
                        const keepNeighborhood = neighborhoodBelongsToCity(
                          selectedNeighborhood,
                          city.id,
                        );
                        setSelectedCity(city);
                        setSelectedNeighborhood(
                          keepNeighborhood ? selectedNeighborhood : null,
                        );
                        locationSearch.setCityQuery('');
                        locationSearch.setNeighborhoodQuery('');
                        setAddressDraft((current) => ({
                          ...current,
                          cityId: city.id,
                          neighborhoodId: keepNeighborhood
                            ? current.neighborhoodId
                            : '',
                        }));
                      }}
                      onRetry={locationSearch.retryCities}
                    />
                    <LocationSearchField
                      testID="address-district"
                      label={rtl ? 'الحي' : 'Neighborhood'}
                      query={locationSearch.neighborhoodQuery}
                      selected={selectedNeighborhood}
                      results={locationSearch.neighborhoods}
                      loading={locationSearch.neighborhoodLoading}
                      error={locationSearch.neighborhoodError}
                      emptyLabel={
                        rtl
                          ? 'لا توجد أحياء مطابقة'
                          : 'No matching neighborhoods'
                      }
                      disabled={!selectedCity}
                      locale={locale}
                      rtl={rtl}
                      onQueryChange={(value) => {
                        invalidateGpsCapture();
                        setSelectedNeighborhood(null);
                        setAddressDraft((current) => ({
                          ...current,
                          neighborhoodId: '',
                        }));
                        locationSearch.setNeighborhoodQuery(value);
                      }}
                      onSelect={(neighborhood) => {
                        invalidateGpsCapture();
                        setSelectedNeighborhood(neighborhood);
                        locationSearch.setNeighborhoodQuery('');
                        setAddressDraft((current) => ({
                          ...current,
                          neighborhoodId: neighborhood.id,
                        }));
                      }}
                      onRetry={locationSearch.retryNeighborhoods}
                    />
                    <Pressable
                      accessibilityRole="button"
                      disabled={
                        !selectedCity || !selectedNeighborhood || gpsLocating
                      }
                      onPress={() => void captureAutomaticLocation()}
                      style={[
                        styles.gpsButton,
                        !rtl && styles.englishPhysicalReverse,
                        gpsCaptured && styles.gpsButtonCaptured,
                        (!selectedCity ||
                          !selectedNeighborhood ||
                          gpsLocating) &&
                          styles.disabled,
                      ]}
                      testID="address-gps-locator"
                    >
                      {gpsLocating ? (
                        <ActivityIndicator color="#FFFFFF" size="small" />
                      ) : (
                        <Image
                          source={catalogAssets.locationAutomatic}
                          style={styles.gpsIcon}
                        />
                      )}
                      <Text style={styles.gpsButtonText}>
                        {gpsLocating
                          ? rtl
                            ? 'جارٍ تحديد الموقع…'
                            : 'Locating…'
                          : gpsCaptured
                            ? rtl
                              ? 'تم تحديد الموقع تلقائياً'
                              : 'Automatic location captured'
                            : rtl
                              ? 'تحديد الموقع تلقائياً (مطلوب)'
                              : 'Use automatic GPS location (required)'}
                      </Text>
                    </Pressable>
                    {gpsError ? (
                      <Text
                        accessibilityRole="alert"
                        style={styles.gpsError}
                        testID="address-gps-error"
                      >
                        {gpsError}
                      </Text>
                    ) : null}
                    <TextInput
                      testID="address-addressLine"
                      value={addressDraft.addressLine}
                      onChangeText={(value) =>
                        setAddressDraft((current) => ({
                          ...current,
                          addressLine: value,
                        }))
                      }
                      placeholder={rtl ? 'تفاصيل العنوان' : 'Address details'}
                      placeholderTextColor="#08764F"
                      style={[
                        styles.input,
                        {
                          fontFamily: rtl ? 'SadaRegular' : 'GirlsMarks',
                          textAlign: rtl ? 'right' : 'left',
                        },
                      ]}
                    />
                    <Pressable
                      testID="save-address"
                      disabled={
                        !isOnline ||
                        !validAddress ||
                        addAddress.isPending ||
                        updateDraftAddress.isPending
                      }
                      onPress={() =>
                        editingAddressId
                          ? updateDraftAddress.mutate(editingAddressId)
                          : addAddress.mutate()
                      }
                      style={[
                        styles.saveAddress,
                        (!isOnline ||
                          !validAddress ||
                          addAddress.isPending ||
                          updateDraftAddress.isPending) &&
                          styles.disabled,
                      ]}
                    >
                      <Text style={styles.saveAddressText}>
                        {editingAddressId
                          ? rtl
                            ? 'تحديث العنوان'
                            : 'Update address'
                          : rtl
                            ? 'حفظ العنوان'
                            : 'Save address'}
                      </Text>
                    </Pressable>
                    {addAddress.isError || updateDraftAddress.isError ? (
                      <Text accessibilityRole="alert" style={styles.error}>
                        {rtl
                          ? 'رفض الخادم حفظ العنوان.'
                          : 'The backend rejected this address.'}
                      </Text>
                    ) : null}
                  </View>
                ) : null}
                {addressesExpanded ? (
                  <View
                    testID="profile-address-grid"
                    style={styles.addressGrid}
                  >
                    {(rtl ? [...data.addresses].reverse() : data.addresses).map(
                      (address) => {
                        const isWorkAddress = /work|عمل/i.test(address.label);

                        return (
                          <View
                            key={address.id}
                            style={styles.address}
                            testID={`address-card-${address.id}`}
                          >
                            <View
                              style={[
                                styles.addressHeading,
                                rtl && styles.addressHeadingRtl,
                              ]}
                              testID={`address-heading-${address.id}`}
                            >
                              <Image
                                source={
                                  isWorkAddress
                                    ? catalogAssets.profile.work
                                    : catalogAssets.profile.home
                                }
                                style={styles.addressIcon}
                                testID={`address-icon-${address.id}`}
                              />
                              {rtl ? (
                                <Text
                                  numberOfLines={1}
                                  style={[
                                    styles.addressTitle,
                                    styles.addressTitleRtl,
                                  ]}
                                >
                                  {address.label}
                                </Text>
                              ) : (
                                <LoopingAddressTitle
                                  addressId={address.id}
                                  title={address.label}
                                />
                              )}
                            </View>
                            <Text
                              style={[
                                styles.addressText,
                                rtl && styles.addressTextRtl,
                              ]}
                            >
                              {localizedLocationName(
                                {
                                  name: address.city,
                                  nameAr: address.cityAr ?? undefined,
                                  nameEn: address.cityEn ?? undefined,
                                },
                                locale,
                              )}
                              ،{' '}
                              {localizedLocationName(
                                {
                                  name: address.district,
                                  nameAr: address.districtAr ?? undefined,
                                  nameEn: address.districtEn ?? undefined,
                                },
                                locale,
                              )}
                              {`\n${address.addressLine}`}
                            </Text>
                            <View
                              style={[
                                styles.addressActions,
                                rtl && styles.rowRtl,
                              ]}
                              testID={`address-actions-${address.id}`}
                            >
                              <Pressable
                                accessibilityRole="button"
                                accessibilityLabel={
                                  address.defaultAddress
                                    ? rtl
                                      ? `${address.label} هو العنوان الافتراضي`
                                      : `${address.label} is the default address`
                                    : rtl
                                      ? `تعيين ${address.label} كعنوان افتراضي`
                                      : `Set ${address.label} as default address`
                                }
                                disabled={
                                  !isOnline ||
                                  address.defaultAddress ||
                                  setDefaultAddress.isPending
                                }
                                onPress={() =>
                                  setDefaultAddress.mutate(address.id)
                                }
                                style={[
                                  styles.addressAction,
                                  address.defaultAddress &&
                                    styles.addressDefaultAction,
                                ]}
                                testID={
                                  address.defaultAddress
                                    ? `address-default-badge-${address.id}`
                                    : `address-set-default-${address.id}`
                                }
                              >
                                <Text
                                  style={[
                                    styles.addressActionText,
                                    address.defaultAddress &&
                                      styles.addressDefaultText,
                                  ]}
                                >
                                  {address.defaultAddress
                                    ? rtl
                                      ? 'افتراضي'
                                      : 'Default'
                                    : rtl
                                      ? 'تعيين كافتراضي'
                                      : 'Set default'}
                                </Text>
                              </Pressable>
                              <Pressable
                                accessibilityRole="button"
                                accessibilityLabel={
                                  rtl
                                    ? `تعديل عنوان ${address.label}`
                                    : `Edit ${address.label} address`
                                }
                                onPress={() => startEditAddress(address)}
                                style={styles.addressAction}
                                testID={`address-edit-${address.id}`}
                              >
                                <Text style={styles.addressActionText}>
                                  {rtl ? 'تعديل' : 'Edit'}
                                </Text>
                              </Pressable>
                              <Pressable
                                accessibilityRole="button"
                                accessibilityLabel={
                                  rtl
                                    ? `حذف عنوان ${address.label}`
                                    : `Delete ${address.label} address`
                                }
                                disabled={!isOnline || removeAddress.isPending}
                                onPress={() =>
                                  setAddressPendingDelete({
                                    id: address.id,
                                    label: address.label,
                                  })
                                }
                                style={[
                                  styles.addressAction,
                                  styles.addressDeleteAction,
                                ]}
                                testID={`address-delete-${address.id}`}
                              >
                                <Text style={styles.addressDeleteText}>
                                  {rtl ? 'حذف' : 'Delete'}
                                </Text>
                              </Pressable>
                            </View>
                          </View>
                        );
                      },
                    )}
                  </View>
                ) : data.addresses.length ? (
                  <Text
                    style={[
                      styles.addressSummary,
                      rtl && styles.addressSummaryRtl,
                    ]}
                    testID="profile-address-summary"
                  >
                    {rtl
                      ? `${data.addresses.length} عناوين محفوظة`
                      : `${data.addresses.length} saved ${data.addresses.length === 1 ? 'address' : 'addresses'}`}
                  </Text>
                ) : null}
                {setDefaultAddress.isError || removeAddress.isError ? (
                  <Text accessibilityRole="alert" style={styles.error}>
                    {rtl
                      ? 'تعذر تحديث العناوين المحفوظة.'
                      : 'Saved addresses could not be updated.'}
                  </Text>
                ) : null}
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
                <View
                  testID="profile-history-header"
                  style={[
                    styles.historyHeader,
                    !rtl && styles.englishHistoryHeader,
                  ]}
                >
                  <Text
                    style={[
                      styles.sectionTitle,
                      !rtl && styles.englishSectionTitle,
                    ]}
                  >
                    {rtl ? 'تاريخ الطلبات:' : 'Order history'}
                  </Text>
                </View>
                {data.orders.content.map((order) => (
                  <Pressable
                    key={order.id}
                    accessibilityRole="button"
                    onPress={() => router.push(`/orders/${order.id}`)}
                    style={[
                      styles.order,
                      !rtl && styles.englishPhysicalReverse,
                    ]}
                    testID={`profile-order-${order.id}`}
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
                      <View
                        style={[
                          styles.orderTotal,
                          !rtl && styles.englishPhysicalReverse,
                        ]}
                        testID={`profile-order-total-${order.id}`}
                      >
                        <Image
                          source={catalogAssets.currency}
                          style={styles.currencyIcon}
                        />
                        <Text style={styles.orderPrice}>
                          {order.grandTotal}
                        </Text>
                        <Text numberOfLines={1} style={styles.orderId}>
                          {customerOrderNumber(order)}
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
        <Modal
          animationType="fade"
          hardwareAccelerated
          navigationBarTranslucent
          onRequestClose={() => setImageSourceOpen(false)}
          statusBarTranslucent
          transparent
          visible={imageSourceOpen}
        >
          <View style={styles.photoModalShade}>
            <Pressable
              accessibilityLabel={rtl ? 'إغلاق' : 'Close'}
              onPress={() => setImageSourceOpen(false)}
              style={StyleSheet.absoluteFill}
              testID="profile-photo-source-backdrop"
            />
            <View
              accessibilityViewIsModal
              style={[styles.photoSourceCard, rtl && styles.photoSourceCardRtl]}
              testID="profile-photo-source-card"
            >
              <View style={styles.photoSourceAccent} />
              <Text style={styles.photoSourceTitle}>
                {rtl ? 'تغيير صورة الحساب' : 'Change profile photo'}
              </Text>
              <Text style={styles.photoSourceSubtitle}>
                {rtl ? 'اختر مصدر الصورة' : 'Choose a photo source'}
              </Text>
              <View
                testID="profile-photo-source-options"
                style={[
                  styles.photoSourceOptions,
                  !rtl && styles.englishPhysicalReverse,
                  rtl && styles.rowRtl,
                ]}
              >
                <Pressable
                  accessibilityRole="button"
                  onPress={() => chooseProfileImage('camera')}
                  style={styles.photoSourceOption}
                  testID="profile-photo-camera-option"
                >
                  <View style={styles.photoSourceIconBubble}>
                    <Image
                      source={catalogAssets.profile.camera}
                      style={styles.photoSourceIcon}
                    />
                  </View>
                  <Text style={styles.photoSourceOptionText}>
                    {rtl ? 'الكاميرا' : 'Camera'}
                  </Text>
                </Pressable>
                <Pressable
                  accessibilityRole="button"
                  onPress={() => chooseProfileImage('gallery')}
                  style={styles.photoSourceOption}
                  testID="profile-photo-gallery-option"
                >
                  <View style={styles.photoSourceIconBubble}>
                    <Image
                      source={catalogAssets.settings.upload}
                      style={styles.photoSourceIcon}
                    />
                  </View>
                  <Text style={styles.photoSourceOptionText}>
                    {rtl ? 'معرض الصور' : 'Photo gallery'}
                  </Text>
                </Pressable>
              </View>
              <Pressable
                accessibilityRole="button"
                onPress={() => setImageSourceOpen(false)}
                style={styles.photoSourceCancel}
                testID="profile-photo-source-cancel"
              >
                <Text style={styles.photoSourceCancelText}>
                  {rtl ? 'إلغاء' : 'Cancel'}
                </Text>
              </Pressable>
            </View>
          </View>
        </Modal>
        <Modal
          animationType="fade"
          hardwareAccelerated
          onRequestClose={() => setAddressPendingDelete(null)}
          transparent
          visible={addressPendingDelete !== null}
        >
          <View style={styles.photoModalShade}>
            <Pressable
              accessibilityLabel={rtl ? 'إغلاق' : 'Close'}
              onPress={() => setAddressPendingDelete(null)}
              style={StyleSheet.absoluteFill}
              testID="address-delete-backdrop"
            />
            <View
              accessibilityViewIsModal
              style={[
                styles.photoSourceCard,
                styles.addressDeleteConfirmationCard,
                rtl && styles.photoSourceCardRtl,
              ]}
              testID="address-delete-card"
            >
              <View style={styles.addressDeleteIconBubble}>
                <Image
                  source={catalogAssets.recycleBin}
                  style={styles.addressDeleteConfirmationIcon}
                />
              </View>
              <View style={styles.addressDeleteAccent} />
              <Text style={styles.photoSourceTitle}>
                {rtl ? 'حذف العنوان' : 'Delete address'}
              </Text>
              <Text style={styles.photoSourceSubtitle}>
                {rtl
                  ? `هل تريد حذف عنوان ${addressPendingDelete?.label ?? ''}؟`
                  : `Delete the ${addressPendingDelete?.label ?? ''} address?`}
              </Text>
              <Text style={styles.addressDeleteHint}>
                {rtl
                  ? 'لن تتمكن من استخدام هذا العنوان للطلبات الجديدة.'
                  : 'This address will no longer be available for new orders.'}
              </Text>
              <View
                style={[
                  styles.addressDeleteConfirmationActions,
                  rtl && styles.rowRtl,
                ]}
                testID="address-delete-actions"
              >
                <Pressable
                  accessibilityRole="button"
                  onPress={() => setAddressPendingDelete(null)}
                  style={styles.addressDeleteCancelButton}
                  testID="address-delete-cancel"
                >
                  <Text style={styles.addressDeleteCancelText}>
                    {rtl ? 'إلغاء' : 'Cancel'}
                  </Text>
                </Pressable>
                <Pressable
                  accessibilityRole="button"
                  disabled={!isOnline || removeAddress.isPending}
                  onPress={() => {
                    if (addressPendingDelete) {
                      removeAddress.mutate(addressPendingDelete.id);
                    }
                  }}
                  style={({ pressed }) => [
                    styles.addressDeleteConfirmButton,
                    pressed && styles.addressDeleteButtonPressed,
                    (!isOnline || removeAddress.isPending) && styles.disabled,
                  ]}
                  testID="address-delete-confirm"
                >
                  {removeAddress.isPending ? (
                    <ActivityIndicator color="#FFFFFF" size="small" />
                  ) : (
                    <Text style={styles.addressDeleteConfirmText}>
                      {rtl ? 'تأكيد الحذف' : 'Confirm delete'}
                    </Text>
                  )}
                </Pressable>
              </View>
            </View>
          </View>
        </Modal>
        {supportHost}
      </View>
    </ScreenBackground>
  );
}

function LoopingProfileName({ name, rtl }: { name: string; rtl: boolean }) {
  const [offset] = useState(() => new Animated.Value(0));
  const [viewportWidth, setViewportWidth] = useState(0);
  const [textWidth, setTextWidth] = useState(0);
  const overflowing = viewportWidth > 0 && textWidth > viewportWidth + 1;
  const cycleWidth = textWidth + PROFILE_NAME_LOOP_GAP;

  useEffect(() => {
    offset.stopAnimation();
    if (!overflowing || cycleWidth <= PROFILE_NAME_LOOP_GAP) {
      offset.setValue(0);
      return;
    }
    const start = rtl ? -cycleWidth : 0;
    const end = rtl ? 0 : -cycleWidth;
    offset.setValue(start);
    const animation = Animated.loop(
      Animated.timing(offset, {
        toValue: end,
        duration: Math.max(
          5_000,
          Math.round((cycleWidth / PROFILE_NAME_SCROLL_SPEED) * 1_000),
        ),
        easing: Easing.linear,
        useNativeDriver: true,
      }),
    );
    animation.start();
    return () => animation.stop();
  }, [cycleWidth, offset, overflowing, rtl]);

  const nameStyle = [styles.name, rtl ? styles.nameRtl : styles.nameLtr];
  return (
    <View
      accessible
      accessibilityLabel={name}
      accessibilityHint={
        overflowing
          ? rtl
            ? 'يتحرك الاسم باستمرار من اليسار إلى اليمين'
            : 'Name scrolls continuously from right to left'
          : undefined
      }
      onLayout={(event) =>
        setViewportWidth(Math.ceil(event.nativeEvent.layout.width))
      }
      style={styles.nameViewport}
      testID="profile-name-viewport"
    >
      <Text
        accessible={false}
        numberOfLines={1}
        onTextLayout={(event) =>
          setTextWidth(Math.ceil(event.nativeEvent.lines[0]?.width ?? 0))
        }
        style={[nameStyle, styles.nameMeasure]}
        testID="profile-name-measure"
      >
        {name}
      </Text>
      {overflowing ? (
        <Animated.View
          renderToHardwareTextureAndroid
          shouldRasterizeIOS
          style={[
            styles.nameTrack,
            {
              width: cycleWidth * 2,
              transform: [{ translateX: offset }],
            },
          ]}
          testID="profile-name-marquee"
        >
          {[0, 1].map((copy) => (
            <View key={copy} style={{ width: cycleWidth }}>
              <Text
                accessible={false}
                numberOfLines={1}
                style={[nameStyle, { width: textWidth }]}
              >
                {name}
              </Text>
            </View>
          ))}
        </Animated.View>
      ) : (
        <Text
          accessible={false}
          ellipsizeMode="clip"
          numberOfLines={1}
          style={nameStyle}
          testID="profile-name-static"
        >
          {name}
        </Text>
      )}
    </View>
  );
}

function AddressChevron({ expanded }: { expanded: boolean }) {
  return (
    <View
      style={[styles.addressChevron, expanded && styles.addressChevronExpanded]}
      testID="addresses-expand-chevron"
    >
      <View style={[styles.addressChevronStroke, styles.addressChevronLeft]} />
      <View style={[styles.addressChevronStroke, styles.addressChevronRight]} />
    </View>
  );
}

function LoopingAddressTitle({
  addressId,
  title,
}: {
  addressId: string;
  title: string;
}) {
  const [offset] = useState(() => new Animated.Value(0));
  const [viewportWidth, setViewportWidth] = useState(0);
  const [textWidth, setTextWidth] = useState(0);
  const overflowing = viewportWidth > 0 && textWidth > viewportWidth + 1;
  const cycleWidth = textWidth + ADDRESS_TITLE_LOOP_GAP;

  useEffect(() => {
    offset.stopAnimation();
    if (!overflowing || cycleWidth <= ADDRESS_TITLE_LOOP_GAP) {
      offset.setValue(0);
      return;
    }
    offset.setValue(0);
    const animation = Animated.loop(
      Animated.timing(offset, {
        toValue: -cycleWidth,
        duration: Math.max(
          4_000,
          Math.round((cycleWidth / ADDRESS_TITLE_SCROLL_SPEED) * 1_000),
        ),
        easing: Easing.linear,
        useNativeDriver: true,
      }),
    );
    animation.start();
    return () => animation.stop();
  }, [cycleWidth, offset, overflowing]);

  return (
    <View
      accessible
      accessibilityLabel={title}
      accessibilityHint={
        overflowing
          ? 'Address title scrolls continuously from right to left'
          : undefined
      }
      onLayout={(event) =>
        setViewportWidth(Math.ceil(event.nativeEvent.layout.width))
      }
      style={styles.addressTitleViewport}
      testID={`address-title-viewport-${addressId}`}
    >
      <Text
        accessible={false}
        numberOfLines={1}
        onTextLayout={(event) =>
          setTextWidth(Math.ceil(event.nativeEvent.lines[0]?.width ?? 0))
        }
        style={[
          styles.addressTitle,
          styles.englishAddressTitle,
          styles.addressTitleMeasure,
        ]}
        testID={`address-title-measure-${addressId}`}
      >
        {title}
      </Text>
      {overflowing ? (
        <Animated.View
          renderToHardwareTextureAndroid
          shouldRasterizeIOS
          style={[
            styles.addressTitleTrack,
            {
              width: cycleWidth * 2,
              transform: [{ translateX: offset }],
            },
          ]}
          testID={`address-title-marquee-${addressId}`}
        >
          {[0, 1].map((copy) => (
            <View key={copy} style={{ width: cycleWidth }}>
              <Text
                accessible={false}
                numberOfLines={1}
                style={[
                  styles.addressTitle,
                  styles.englishAddressTitle,
                  { width: textWidth },
                ]}
              >
                {title}
              </Text>
            </View>
          ))}
        </Animated.View>
      ) : (
        <Text
          accessible={false}
          ellipsizeMode="clip"
          numberOfLines={1}
          style={[styles.addressTitle, styles.englishAddressTitle]}
          testID={`address-title-static-${addressId}`}
        >
          {title}
        </Text>
      )}
    </View>
  );
}

function validCoordinates(latitude?: number, longitude?: number): boolean {
  return (
    typeof latitude === 'number' &&
    Number.isFinite(latitude) &&
    latitude >= -90 &&
    latitude <= 90 &&
    typeof longitude === 'number' &&
    Number.isFinite(longitude) &&
    longitude >= -180 &&
    longitude <= 180
  );
}

function requireCompleteAddress(draft: AddressDraft): CreateAddressInput {
  if (!validCoordinates(draft.latitude, draft.longitude)) {
    throw new Error('A captured GPS location is required');
  }
  return {
    ...draft,
    latitude: draft.latitude!,
    longitude: draft.longitude!,
  };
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
  rowRtl: { flexDirection: 'row-reverse', direction: 'ltr' },
  englishPhysicalReverse: {
    flexDirection: 'row-reverse',
    direction: 'ltr',
  },
  page: { paddingHorizontal: 17, paddingBottom: 28 },
  header: {
    height: 82,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  cart: { width: 50, height: 50 },
  cartEnglish: { width: 55, height: 55 },
  back: { width: 46, height: 46 },
  backEnglish: {
    width: 50.6,
    height: 50.6,
    transform: [{ scaleX: -1 }],
  },
  title: { color: '#08764F', fontSize: 27 },
  identity: {
    position: 'relative',
    minHeight: 170,
    padding: 14,
    borderRadius: 28,
    backgroundColor: '#E4EEE8',
    flexDirection: 'row',
    direction: 'ltr',
    gap: 8,
    ...shadow,
  },
  identityRtl: { gap: 8 },
  identityCopy: {
    flex: 1,
    minWidth: 0,
    justifyContent: 'center',
    alignItems: 'stretch',
  },
  nameViewport: {
    width: '100%',
    height: 39,
    overflow: 'hidden',
    justifyContent: 'center',
  },
  name: { color: '#08764F', fontSize: 25, lineHeight: 34 },
  nameRtl: { textAlign: 'right', writingDirection: 'rtl' },
  nameLtr: { textAlign: 'left', writingDirection: 'ltr' },
  nameMeasure: {
    position: 'absolute',
    left: 0,
    width: 10_000,
    opacity: 0,
  },
  nameTrack: {
    position: 'absolute',
    left: 0,
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
  },
  contact: {
    minHeight: 32,
    width: '100%',
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    gap: 7,
  },
  contactIcon: { width: 30, height: 30 },
  email: { flex: 1, minWidth: 0, color: '#08764F', fontSize: 17 },
  phone: { flex: 1, minWidth: 0, color: '#08764F', fontSize: 17 },
  phoneEnglish: { fontSize: 13.77 },
  contactTextRtl: { textAlign: 'right', writingDirection: 'rtl' },
  phoneRowEnglish: { paddingRight: 94 },
  phoneRowRtl: { paddingLeft: 94 },
  phoneRowSpacing: { marginTop: 10 },
  phoneTextRtl: { fontSize: 13.6 },
  identityActions: {
    width: 86,
    flexShrink: 0,
    flexDirection: 'row',
    direction: 'ltr',
    gap: 8,
    alignItems: 'flex-end',
    justifyContent: 'flex-start',
    paddingBottom: 2,
  },
  identityActionsEnglish: {
    position: 'absolute',
    right: 14,
    bottom: 14,
    zIndex: 2,
  },
  identityActionsRtl: {
    position: 'absolute',
    left: 14,
    bottom: 14,
    zIndex: 2,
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
  cameraEnglish: { left: 'auto', right: 0 },
  cameraIcon: { width: 24, height: 24 },
  photoModalShade: {
    flex: 1,
    padding: 24,
    backgroundColor: 'rgba(10,35,25,0.42)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  photoSourceCard: {
    width: '100%',
    maxWidth: 420,
    overflow: 'hidden',
    padding: 22,
    borderRadius: 34,
    backgroundColor: '#E4EEE8',
    alignItems: 'center',
    ...shadow,
    elevation: 18,
  },
  photoSourceCardRtl: { direction: 'rtl' },
  addressDeleteConfirmationCard: {
    maxWidth: 390,
    paddingHorizontal: 24,
    paddingTop: 26,
    paddingBottom: 22,
    borderWidth: 1,
    borderColor: 'rgba(8,118,79,0.10)',
    backgroundColor: '#EAF2ED',
    elevation: 12,
  },
  addressDeleteIconBubble: {
    width: 76,
    height: 76,
    borderRadius: 38,
    backgroundColor: '#FDE5E1',
    alignItems: 'center',
    justifyContent: 'center',
  },
  addressDeleteConfirmationIcon: {
    width: 43,
    height: 43,
    resizeMode: 'contain',
  },
  addressDeleteAccent: {
    width: 54,
    height: 5,
    marginTop: 16,
    marginBottom: 12,
    borderRadius: 3,
    backgroundColor: '#FF6554',
  },
  addressDeleteHint: {
    width: '100%',
    marginTop: 14,
    paddingHorizontal: 16,
    paddingVertical: 13,
    borderRadius: 20,
    backgroundColor: '#DCEAE2',
    color: '#547267',
    fontSize: 14,
    lineHeight: 20,
    textAlign: 'center',
  },
  addressDeleteConfirmationActions: {
    width: '100%',
    marginTop: 20,
    flexDirection: 'row',
    direction: 'ltr',
    gap: 12,
  },
  addressDeleteCancelButton: {
    flex: 1,
    minHeight: 54,
    borderRadius: 27,
    backgroundColor: '#F7FAF8',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  addressDeleteCancelText: {
    color: '#08764F',
    fontSize: 17,
    textAlign: 'center',
  },
  addressDeleteConfirmButton: {
    flex: 1.25,
    minHeight: 54,
    borderRadius: 27,
    backgroundColor: '#FF6554',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  addressDeleteConfirmText: {
    color: '#FFFFFF',
    fontSize: 17,
    textAlign: 'center',
  },
  addressDeleteButtonPressed: { transform: [{ scale: 0.98 }] },
  photoSourceAccent: {
    width: 68,
    height: 6,
    marginBottom: 18,
    borderRadius: 3,
    backgroundColor: '#FF6554',
  },
  photoSourceTitle: {
    color: '#08764F',
    fontSize: 29,
    lineHeight: 38,
    textAlign: 'center',
  },
  photoSourceSubtitle: {
    marginTop: 4,
    color: '#547267',
    fontSize: 17,
    textAlign: 'center',
  },
  photoSourceOptions: {
    width: '100%',
    marginTop: 22,
    flexDirection: 'row',
    direction: 'ltr',
    gap: 14,
  },
  photoSourceOption: {
    flex: 1,
    minHeight: 132,
    padding: 14,
    borderRadius: 27,
    backgroundColor: '#F2F7F4',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 9,
    ...shadow,
  },
  photoSourceIconBubble: {
    width: 58,
    height: 58,
    borderRadius: 29,
    backgroundColor: '#DCEAE2',
    alignItems: 'center',
    justifyContent: 'center',
  },
  photoSourceIcon: { width: 31, height: 31, resizeMode: 'contain' },
  photoSourceOptionText: {
    color: '#08764F',
    fontSize: 18,
    textAlign: 'center',
  },
  photoSourceCancel: {
    minWidth: 150,
    minHeight: 52,
    marginTop: 20,
    paddingHorizontal: 26,
    borderRadius: 26,
    backgroundColor: '#FF6554',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  photoSourceCancelText: { color: '#FFFFFF', fontSize: 19 },
  imageMessageCard: {
    width: '100%',
    minHeight: 58,
    marginTop: 12,
    overflow: 'hidden',
    borderRadius: 22,
    backgroundColor: '#EAF2ED',
    flexDirection: 'row',
    alignItems: 'center',
    ...shadow,
  },
  imageMessageCardRtl: { direction: 'rtl' },
  imageMessageAccent: {
    width: 7,
    alignSelf: 'stretch',
    backgroundColor: '#FF6554',
  },
  imageError: {
    flex: 1,
    paddingHorizontal: 14,
    paddingVertical: 11,
    color: '#C53A2D',
    fontSize: 14,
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
  addressHeaderActions: {
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    gap: 9,
  },
  addressExpandButton: {
    width: 42,
    height: 42,
    borderRadius: 21,
    backgroundColor: '#D6E7DD',
    alignItems: 'center',
    justifyContent: 'center',
  },
  addressChevron: {
    width: 30,
    height: 30,
    position: 'relative',
  },
  addressChevronExpanded: { transform: [{ rotate: '180deg' }] },
  addressChevronStroke: {
    position: 'absolute',
    top: 14,
    width: 11,
    height: 3,
    borderRadius: 2,
    backgroundColor: '#08764F',
  },
  addressChevronLeft: { left: 5, transform: [{ rotate: '45deg' }] },
  addressChevronRight: { right: 5, transform: [{ rotate: '-45deg' }] },
  sectionTitle: {
    color: '#08764F',
    fontSize: 24,
    textAlign: 'right',
    marginBottom: 10,
  },
  englishSectionTitle: { textAlign: 'left' },
  historyHeader: {
    width: '100%',
    flexDirection: 'row',
    direction: 'ltr',
    justifyContent: 'flex-end',
  },
  englishHistoryHeader: { justifyContent: 'flex-start' },
  add: { width: 42, height: 42 },
  addressGrid: {
    width: '100%',
    flexDirection: 'column',
    gap: 12,
  },
  address: {
    width: '100%',
    minHeight: 156,
    padding: 16,
    borderRadius: 22,
    backgroundColor: '#EAF2ED',
    alignItems: 'stretch',
    ...shadow,
  },
  addressHeading: {
    width: '100%',
    minHeight: 38,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    gap: 10,
  },
  addressHeadingRtl: { flexDirection: 'row-reverse' },
  addressIcon: { width: 38, height: 38, flexShrink: 0 },
  addressTitle: { flex: 1, minWidth: 0, color: '#FF6554', fontSize: 21 },
  addressTitleRtl: { textAlign: 'right', writingDirection: 'rtl' },
  englishAddressTitle: {
    marginTop: 0,
    lineHeight: 27,
    textAlign: 'left',
    writingDirection: 'ltr',
  },
  addressTitleViewport: {
    flex: 1,
    minWidth: 0,
    height: 30,
    overflow: 'hidden',
    justifyContent: 'center',
  },
  addressTitleMeasure: {
    position: 'absolute',
    left: 0,
    width: 10_000,
    opacity: 0,
  },
  addressTitleTrack: {
    position: 'absolute',
    left: 0,
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
  },
  addressText: {
    width: '100%',
    minHeight: 58,
    marginTop: 10,
    paddingHorizontal: 13,
    paddingVertical: 10,
    borderRadius: 16,
    backgroundColor: '#DCE9E2',
    color: '#315E4F',
    fontSize: 15,
    lineHeight: 21,
    textAlign: 'left',
    writingDirection: 'ltr',
  },
  addressTextRtl: { textAlign: 'right', writingDirection: 'rtl' },
  addressSummary: {
    marginTop: 2,
    color: '#547267',
    fontSize: 15,
    textAlign: 'left',
  },
  addressSummaryRtl: { textAlign: 'right', writingDirection: 'rtl' },
  addressActions: {
    width: '100%',
    marginTop: 12,
    flexDirection: 'row',
    direction: 'ltr',
    gap: 8,
  },
  addressAction: {
    flex: 1,
    minWidth: 0,
    minHeight: 44,
    paddingHorizontal: 8,
    borderRadius: 20,
    backgroundColor: '#08764F',
    alignItems: 'center',
    justifyContent: 'center',
  },
  addressActionText: { color: 'white', fontSize: 14, textAlign: 'center' },
  addressDefaultAction: { backgroundColor: '#D8EADF' },
  addressDefaultText: { color: '#08764F' },
  addressDeleteAction: { backgroundColor: '#FF6554' },
  addressDeleteText: { color: 'white', fontSize: 14, textAlign: 'center' },
  addressForm: {
    marginBottom: 13,
    padding: 11,
    borderRadius: 22,
    backgroundColor: '#DCE9E2',
  },
  gpsButton: {
    minHeight: 54,
    marginBottom: 8,
    paddingHorizontal: 14,
    borderRadius: 22,
    backgroundColor: '#08764F',
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 9,
    ...shadow,
  },
  gpsButtonCaptured: { backgroundColor: '#07913D' },
  gpsIcon: { width: 34, height: 34, resizeMode: 'contain' },
  gpsButtonText: {
    flexShrink: 1,
    color: 'white',
    fontSize: 15,
    textAlign: 'center',
  },
  gpsError: {
    marginBottom: 8,
    color: '#B32727',
    fontSize: 14,
    textAlign: 'center',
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
