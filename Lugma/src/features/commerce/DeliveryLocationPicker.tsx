import * as Location from 'expo-location';
import Constants from 'expo-constants';
import MapView, { Marker, type LatLng } from 'react-native-maps';
import { memo, useEffect, useRef, useState } from 'react';
import {
  Image,
  Platform,
  Pressable,
  StyleSheet,
  View,
  type LayoutChangeEvent,
  type NativeSyntheticEvent,
  type NativeTouchEvent,
} from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { AppTextInput as TextInput } from '@/shared/ui/AppTextInput';
import { getLocale } from '@/shared/i18n';
import {
  createAddress,
  updateAddress,
  type CreateAddressInput,
  type CustomerAddress,
  type LocationRecord,
} from './commerce-api';
import { LocationSearchField } from './LocationSearchField';
import {
  cityRecordFromAddress,
  neighborhoodBelongsToCity,
  neighborhoodRecordFromAddress,
} from './location-display';
import { useLocationSearch } from './use-location-search';
import { resolveCanonicalLocation } from './canonical-location-resolution';

const ABHA_CENTER: LatLng = { latitude: 18.2164, longitude: 42.5053 };
const LOCATION_DELTA = { latitudeDelta: 0.018, longitudeDelta: 0.018 };
const nativeMapAvailable =
  Platform.OS !== 'android' ||
  Constants.expoConfig?.extra?.googleMapsEnabled === true;
const FALLBACK_MAP_ZOOM = 15;
const MAP_TILE_SIZE = 256;

function worldTileCoordinate(coordinate: LatLng) {
  const scale = 2 ** FALLBACK_MAP_ZOOM;
  const latitude = Math.max(-85.0511, Math.min(85.0511, coordinate.latitude));
  const latitudeRadians = (latitude * Math.PI) / 180;
  return {
    x: ((coordinate.longitude + 180) / 360) * scale,
    y:
      ((1 -
        Math.log(Math.tan(latitudeRadians) + 1 / Math.cos(latitudeRadians)) /
          Math.PI) /
        2) *
      scale,
  };
}

function coordinateFromFallbackPress(
  center: LatLng,
  locationX: number,
  locationY: number,
  width: number,
  height: number,
): LatLng {
  const scale = 2 ** FALLBACK_MAP_ZOOM;
  const world = worldTileCoordinate(center);
  const x = world.x + (locationX - width / 2) / MAP_TILE_SIZE;
  const y = world.y + (locationY - height / 2) / MAP_TILE_SIZE;
  return {
    longitude: (x / scale) * 360 - 180,
    latitude:
      (Math.atan(Math.sinh(Math.PI * (1 - (2 * y) / scale))) * 180) / Math.PI,
  };
}

interface DeliveryLocationPickerProps {
  initialAddress?: CustomerAddress;
  rtl: boolean;
  onCancel(): void;
  onMapInteractionChange?(active: boolean): void;
  onSaved(address: CustomerAddress): Promise<void>;
}

function initialCoordinate(address?: CustomerAddress): LatLng | undefined {
  return typeof address?.latitude === 'number' &&
    typeof address.longitude === 'number'
    ? { latitude: address.latitude, longitude: address.longitude }
    : undefined;
}

function addressLineFromGeocode(address: Location.LocationGeocodedAddress) {
  if (address.formattedAddress?.trim()) return address.formattedAddress.trim();
  return [address.streetNumber, address.street ?? address.name]
    .filter((part): part is string => Boolean(part?.trim()))
    .join(' ');
}

export const DeliveryLocationPicker = memo(function DeliveryLocationPicker({
  initialAddress,
  rtl,
  onCancel,
  onMapInteractionChange,
  onSaved,
}: DeliveryLocationPickerProps) {
  const locale = getLocale();
  const [label, setLabel] = useState(initialAddress?.label ?? '');
  const [selectedCity, setSelectedCity] = useState<LocationRecord | null>(() =>
    initialAddress ? cityRecordFromAddress(initialAddress, locale) : null,
  );
  const [selectedNeighborhood, setSelectedNeighborhood] =
    useState<LocationRecord | null>(() =>
      initialAddress
        ? neighborhoodRecordFromAddress(initialAddress, locale)
        : null,
    );
  const locationSearch = useLocationSearch(selectedCity?.id);
  const [addressLine, setAddressLine] = useState(
    initialAddress?.addressLine ?? '',
  );
  const [coordinate, setCoordinate] = useState<LatLng | undefined>(() =>
    initialCoordinate(initialAddress),
  );
  const [fallbackMapCenter, setFallbackMapCenter] = useState<LatLng>(
    () => initialCoordinate(initialAddress) ?? ABHA_CENTER,
  );
  const [locationPermissionGranted, setLocationPermissionGranted] =
    useState(false);
  const [automaticLocationCaptured, setAutomaticLocationCaptured] =
    useState(false);
  const [locating, setLocating] = useState(false);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState<string>();
  const [fallbackMapSize, setFallbackMapSize] = useState({
    width: 1,
    height: 1,
  });
  const geocodeRequest = useRef(0);
  const geocodeTimer = useRef<ReturnType<typeof setTimeout> | undefined>(
    undefined,
  );
  const nativeMapRef = useRef<MapView>(null);
  const fallbackMapCenterRef = useRef(fallbackMapCenter);
  const pendingFallbackMapCenter = useRef<LatLng | undefined>(undefined);
  const fallbackAnimationFrame = useRef<number | undefined>(undefined);
  const fallbackGesture = useRef({
    center: fallbackMapCenter,
    startX: 0,
    startY: 0,
    moved: false,
  });
  const ignoreNextFallbackPress = useRef(false);

  const commitFallbackMapCenter = (next: LatLng) => {
    if (fallbackAnimationFrame.current != null) {
      cancelAnimationFrame(fallbackAnimationFrame.current);
      fallbackAnimationFrame.current = undefined;
    }
    pendingFallbackMapCenter.current = undefined;
    fallbackMapCenterRef.current = next;
    setFallbackMapCenter(next);
  };

  const scheduleFallbackMapCenter = (next: LatLng) => {
    fallbackMapCenterRef.current = next;
    pendingFallbackMapCenter.current = next;
    if (fallbackAnimationFrame.current != null) return;
    fallbackAnimationFrame.current = requestAnimationFrame(() => {
      fallbackAnimationFrame.current = undefined;
      const pending = pendingFallbackMapCenter.current;
      pendingFallbackMapCenter.current = undefined;
      if (pending) setFallbackMapCenter(pending);
    });
  };

  const reverseGeocode = async (next: LatLng, requestId: number) => {
    try {
      const [result] = await Location.reverseGeocodeAsync(next);
      if (!result || requestId !== geocodeRequest.current) return;
      const nextAddressLine = addressLineFromGeocode(result);
      if (nextAddressLine) setAddressLine(nextAddressLine);
      const canonical = await resolveCanonicalLocation(result);
      if (requestId !== geocodeRequest.current) return;
      setSelectedCity(canonical.city);
      setSelectedNeighborhood(canonical.neighborhood);
      locationSearch.setCityQuery('');
      locationSearch.setNeighborhoodQuery('');
      if (!canonical.city || !canonical.neighborhood) {
        setMessage(
          rtl
            ? 'تم تحديد الإحداثيات. اختر المدينة والحي المعتمدين لإكمال العنوان.'
            : 'Coordinates found. Select the official city and neighborhood to complete the address.',
        );
      } else {
        setMessage(undefined);
      }
    } catch {
      if (requestId !== geocodeRequest.current) return;
      setMessage(
        rtl
          ? 'تم تحديد الموقع. أكمل تفاصيل العنوان يدويًا.'
          : 'Location selected. Complete the address details manually.',
      );
    }
  };

  const scheduleReverseGeocode = (next: LatLng) => {
    const requestId = ++geocodeRequest.current;
    if (geocodeTimer.current) clearTimeout(geocodeTimer.current);
    geocodeTimer.current = setTimeout(() => {
      geocodeTimer.current = undefined;
      void reverseGeocode(next, requestId);
    }, 250);
  };

  useEffect(
    () => () => {
      if (geocodeTimer.current) clearTimeout(geocodeTimer.current);
      if (fallbackAnimationFrame.current != null)
        cancelAnimationFrame(fallbackAnimationFrame.current);
    },
    [],
  );

  const chooseCoordinate = (
    next: LatLng,
    options: { recenterNativeMap?: boolean } = {},
  ) => {
    setCoordinate(next);
    commitFallbackMapCenter(next);
    setMessage(undefined);
    scheduleReverseGeocode(next);
    if (options.recenterNativeMap) {
      nativeMapRef.current?.animateToRegion?.(
        { ...next, ...LOCATION_DELTA },
        250,
      );
    }
  };

  const locateCurrentPosition = async () => {
    if (locating) return;
    setLocating(true);
    setMessage(undefined);
    try {
      const permission = await Location.requestForegroundPermissionsAsync();
      if (!permission.granted) {
        setMessage(
          rtl
            ? 'لم يتم السماح بالموقع. اختر النقطة على الخريطة أو فعّل الإذن من الإعدادات.'
            : 'Location permission was denied. Pick a point on the map or enable permission in settings.',
        );
        return;
      }
      if (!(await Location.hasServicesEnabledAsync())) {
        setMessage(
          rtl
            ? 'فعّل خدمات الموقع في الجهاز ثم حاول مرة أخرى.'
            : 'Enable device location services and try again.',
        );
        return;
      }
      setLocationPermissionGranted(true);
      const result = await Location.getCurrentPositionAsync({
        accuracy: Location.Accuracy.High,
      });
      const next = {
        latitude: result.coords.latitude,
        longitude: result.coords.longitude,
      };
      setCoordinate(next);
      setAutomaticLocationCaptured(true);
      commitFallbackMapCenter(next);
      nativeMapRef.current?.animateToRegion?.(
        { ...next, ...LOCATION_DELTA },
        250,
      );
      const requestId = ++geocodeRequest.current;
      if (geocodeTimer.current) {
        clearTimeout(geocodeTimer.current);
        geocodeTimer.current = undefined;
      }
      await reverseGeocode(next, requestId);
    } catch {
      setMessage(
        rtl
          ? 'تعذر تحديد موقعك الآن. اختر النقطة على الخريطة.'
          : 'Your location could not be determined. Pick a point on the map.',
      );
    } finally {
      setLocating(false);
    }
  };

  const selectFallbackCoordinate = (
    event: NativeSyntheticEvent<NativeTouchEvent>,
  ) => {
    if (ignoreNextFallbackPress.current) {
      ignoreNextFallbackPress.current = false;
      return;
    }
    chooseCoordinate(
      coordinateFromFallbackPress(
        fallbackMapCenterRef.current,
        event.nativeEvent.locationX,
        event.nativeEvent.locationY,
        fallbackMapSize.width,
        fallbackMapSize.height,
      ),
    );
  };

  const startFallbackPan = (event: NativeSyntheticEvent<NativeTouchEvent>) => {
    onMapInteractionChange?.(true);
    fallbackGesture.current = {
      center: fallbackMapCenterRef.current,
      startX: event.nativeEvent.locationX,
      startY: event.nativeEvent.locationY,
      moved: false,
    };
  };

  const moveFallbackMap = (event: NativeSyntheticEvent<NativeTouchEvent>) => {
    const gesture = fallbackGesture.current;
    const deltaX = event.nativeEvent.locationX - gesture.startX;
    const deltaY = event.nativeEvent.locationY - gesture.startY;
    if (!gesture.moved && Math.hypot(deltaX, deltaY) < 4) return;
    gesture.moved = true;
    scheduleFallbackMapCenter(
      coordinateFromFallbackPress(
        gesture.center,
        fallbackMapSize.width / 2 - deltaX,
        fallbackMapSize.height / 2 - deltaY,
        fallbackMapSize.width,
        fallbackMapSize.height,
      ),
    );
  };

  const finishFallbackPan = () => {
    if (fallbackGesture.current.moved) {
      ignoreNextFallbackPress.current = true;
      chooseCoordinate(fallbackMapCenterRef.current);
      setTimeout(() => {
        ignoreNextFallbackPress.current = false;
      }, 0);
    }
    onMapInteractionChange?.(false);
  };

  const cancelFallbackPan = () => onMapInteractionChange?.(false);

  const measureFallbackMap = (event: LayoutChangeEvent) => {
    const { width, height } = event.nativeEvent.layout;
    if (width > 0 && height > 0) setFallbackMapSize({ width, height });
  };

  const submit = async () => {
    if (
      !label.trim() ||
      !addressLine.trim() ||
      !selectedCity ||
      !selectedNeighborhood
    ) {
      setMessage(
        rtl
          ? 'اختر مدينة وحياً معتمدين وأكمل تفاصيل العنوان.'
          : 'Select an official city and neighborhood and complete the address details.',
      );
      return;
    }
    if (!automaticLocationCaptured || !coordinate) {
      setMessage(
        rtl
          ? 'استخدم زر تحديد الموقع التلقائي وفعّل خدمات الموقع أولاً.'
          : 'Use the automatic GPS button and enable location services first.',
      );
      return;
    }
    setSaving(true);
    setMessage(undefined);
    const input: CreateAddressInput = {
      label: label.trim(),
      cityId: selectedCity.id,
      neighborhoodId: selectedNeighborhood.id,
      addressLine: addressLine.trim(),
      latitude: Number(coordinate.latitude.toFixed(6)),
      longitude: Number(coordinate.longitude.toFixed(6)),
    };
    try {
      const saved = initialAddress
        ? await updateAddress(initialAddress.id, input)
        : await createAddress(input);
      await onSaved(saved);
    } catch {
      setMessage(
        rtl
          ? 'رفض الخادم حفظ العنوان. تحقق من التفاصيل وحاول مرة أخرى.'
          : 'The backend rejected the address. Check the details and try again.',
      );
    } finally {
      setSaving(false);
    }
  };

  const fields = [
    {
      testID: 'delivery-location-label',
      value: label,
      set: setLabel,
      ar: 'اسم العنوان (المنزل، العمل...)',
      en: 'Address label (Home, Work...)',
    },
    {
      testID: 'delivery-location-address-line',
      value: addressLine,
      set: setAddressLine,
      ar: 'الشارع، رقم المبنى والتفاصيل',
      en: 'Street, building number and details',
    },
  ];
  const canSave = Boolean(
    label.trim() &&
    addressLine.trim() &&
    selectedCity &&
    selectedNeighborhood &&
    neighborhoodBelongsToCity(selectedNeighborhood, selectedCity.id) &&
    automaticLocationCaptured &&
    coordinate,
  );

  return (
    <View style={styles.root} testID="delivery-location-picker">
      <Text style={styles.title}>
        {rtl ? 'حدد موقع التوصيل' : 'Choose delivery location'}
      </Text>
      <Text style={styles.help}>
        {rtl
          ? 'تحديد GPS التلقائي مطلوب. بعد ذلك يمكنك تحريك الخريطة لضبط مدخل المبنى.'
          : 'Automatic GPS is required. You can then adjust the building entrance on the map.'}
      </Text>
      <View
        onTouchCancel={() => onMapInteractionChange?.(false)}
        onTouchEnd={() => onMapInteractionChange?.(false)}
        onTouchStart={() => onMapInteractionChange?.(true)}
        style={styles.mapFrame}
        testID="delivery-location-map-gesture-surface"
      >
        {nativeMapAvailable ? (
          <MapView
            ref={nativeMapRef}
            accessibilityLabel={
              rtl ? 'خريطة اختيار موقع التوصيل' : 'Delivery location map'
            }
            initialRegion={{
              ...(coordinate ?? ABHA_CENTER),
              ...LOCATION_DELTA,
            }}
            onPress={(event) => chooseCoordinate(event.nativeEvent.coordinate)}
            onPanDrag={() => onMapInteractionChange?.(true)}
            onRegionChangeComplete={() => onMapInteractionChange?.(false)}
            showsUserLocation={locationPermissionGranted}
            style={styles.map}
            testID="delivery-location-map"
          >
            {coordinate ? (
              <Marker
                coordinate={coordinate}
                draggable
                onDragEnd={(event) =>
                  chooseCoordinate(event.nativeEvent.coordinate)
                }
                title={rtl ? 'موقع التوصيل' : 'Delivery location'}
              />
            ) : null}
          </MapView>
        ) : (
          <Pressable
            accessibilityLabel={
              rtl ? 'خريطة اختيار موقع التوصيل' : 'Delivery location map'
            }
            onLayout={measureFallbackMap}
            onMoveShouldSetResponder={() => true}
            onPress={selectFallbackCoordinate}
            onResponderGrant={startFallbackPan}
            onResponderMove={moveFallbackMap}
            onResponderRelease={finishFallbackPan}
            onResponderTerminate={cancelFallbackPan}
            onStartShouldSetResponder={() => true}
            style={styles.map}
            testID="delivery-location-map"
          >
            <View pointerEvents="none" style={styles.map}>
              {(() => {
                const center = worldTileCoordinate(fallbackMapCenter);
                const scale = 2 ** FALLBACK_MAP_ZOOM;
                const centerTileX = Math.floor(center.x);
                const centerTileY = Math.floor(center.y);
                return [-1, 0, 1].flatMap((offsetY) =>
                  [-1, 0, 1].map((offsetX) => {
                    const rawX = centerTileX + offsetX;
                    const x = ((rawX % scale) + scale) % scale;
                    const y = Math.max(
                      0,
                      Math.min(scale - 1, centerTileY + offsetY),
                    );
                    return (
                      <Image
                        key={`${x}:${y}`}
                        source={{
                          uri: `https://a.basemaps.cartocdn.com/light_all/${FALLBACK_MAP_ZOOM}/${x}/${y}.png`,
                        }}
                        style={[
                          styles.fallbackTile,
                          {
                            left:
                              fallbackMapSize.width / 2 +
                              (rawX - center.x) * MAP_TILE_SIZE,
                            top:
                              fallbackMapSize.height / 2 +
                              (y - center.y) * MAP_TILE_SIZE,
                          },
                        ]}
                      />
                    );
                  }),
                );
              })()}
            </View>
            <View pointerEvents="none" style={styles.fallbackPin}>
              <Text style={styles.fallbackPinText}>●</Text>
            </View>
            <Text pointerEvents="none" style={styles.mapAttribution}>
              © OpenStreetMap © CARTO
            </Text>
          </Pressable>
        )}
        {Platform.OS === 'web' ? (
          <Text style={styles.webHint}>
            {rtl
              ? 'استخدم موقعك الحالي لتحديد الإحداثيات.'
              : 'Use your current location to set the coordinates.'}
          </Text>
        ) : null}
      </View>
      <Pressable
        accessibilityRole="button"
        disabled={locating}
        onPress={() => void locateCurrentPosition()}
        style={[
          styles.locateButton,
          !rtl && styles.locateButtonEnglish,
          locating && styles.disabled,
        ]}
        testID="use-current-delivery-location"
      >
        <Text
          style={[styles.locateIcon, !rtl && styles.locateIconEnglish]}
          testID="delivery-location-locate-icon"
        >
          ◎
        </Text>
        <Text
          adjustsFontSizeToFit
          minimumFontScale={0.75}
          numberOfLines={rtl ? 2 : 1}
          style={[styles.locateText, !rtl && styles.locateTextEnglish]}
          testID="delivery-location-locate-label"
        >
          {locating
            ? rtl
              ? 'جارٍ تحديد موقعك…'
              : 'Locating…'
            : automaticLocationCaptured
              ? rtl
                ? 'تم تحديد الموقع تلقائياً'
                : 'Automatic location captured'
              : rtl
                ? 'استخدم موقعي الحالي (مطلوب)'
                : 'Use my current location (required)'}
        </Text>
      </Pressable>
      {coordinate ? (
        <Text style={styles.coordinates} testID="delivery-location-coordinates">
          {coordinate.latitude.toFixed(6)}, {coordinate.longitude.toFixed(6)}
        </Text>
      ) : null}
      <TextInput
        editable={!saving}
        onChangeText={setLabel}
        placeholder={rtl ? fields[0]?.ar : fields[0]?.en}
        placeholderTextColor="#6A8B7D"
        style={[styles.field, { textAlign: rtl ? 'right' : 'left' }]}
        testID="delivery-location-label"
        value={label}
      />
      <LocationSearchField
        testID="delivery-location-city"
        label={rtl ? 'المدينة' : 'City'}
        query={locationSearch.cityQuery}
        selected={selectedCity}
        results={locationSearch.cities}
        loading={locationSearch.cityLoading}
        error={locationSearch.cityError}
        emptyLabel={rtl ? 'لا توجد مدن مطابقة' : 'No matching cities'}
        disabled={saving}
        locale={locale}
        rtl={rtl}
        onQueryChange={(value) => {
          setSelectedCity(null);
          setSelectedNeighborhood(null);
          locationSearch.setNeighborhoodQuery('');
          locationSearch.setCityQuery(value);
        }}
        onSelect={(city) => {
          setSelectedCity(city);
          setSelectedNeighborhood((current) =>
            neighborhoodBelongsToCity(current, city.id) ? current : null,
          );
          locationSearch.setCityQuery('');
          locationSearch.setNeighborhoodQuery('');
        }}
        onRetry={locationSearch.retryCities}
      />
      <LocationSearchField
        testID="delivery-location-district"
        label={rtl ? 'الحي' : 'Neighborhood'}
        query={locationSearch.neighborhoodQuery}
        selected={selectedNeighborhood}
        results={locationSearch.neighborhoods}
        loading={locationSearch.neighborhoodLoading}
        error={locationSearch.neighborhoodError}
        emptyLabel={rtl ? 'لا توجد أحياء مطابقة' : 'No matching neighborhoods'}
        disabled={saving || !selectedCity}
        locale={locale}
        rtl={rtl}
        onQueryChange={(value) => {
          setSelectedNeighborhood(null);
          locationSearch.setNeighborhoodQuery(value);
        }}
        onSelect={(neighborhood) => {
          setSelectedNeighborhood(neighborhood);
          locationSearch.setNeighborhoodQuery('');
        }}
        onRetry={locationSearch.retryNeighborhoods}
      />
      <TextInput
        editable={!saving}
        onChangeText={setAddressLine}
        placeholder={rtl ? fields[1]?.ar : fields[1]?.en}
        placeholderTextColor="#6A8B7D"
        style={[styles.field, { textAlign: rtl ? 'right' : 'left' }]}
        testID="delivery-location-address-line"
        value={addressLine}
      />
      {message ? (
        <Text accessibilityRole="alert" style={styles.message}>
          {message}
        </Text>
      ) : null}
      <View style={styles.actions}>
        <Pressable
          accessibilityRole="button"
          disabled={saving}
          onPress={onCancel}
          style={styles.cancelButton}
          testID="cancel-delivery-location"
        >
          <Text
            style={styles.actionIcon}
            testID="delivery-location-cancel-icon"
          >
            ×
          </Text>
          <Text
            adjustsFontSizeToFit
            minimumFontScale={0.75}
            numberOfLines={2}
            style={styles.cancelText}
            testID="delivery-location-cancel-label"
          >
            {rtl ? 'إلغاء' : 'Cancel'}
          </Text>
        </Pressable>
        <Pressable
          accessibilityRole="button"
          accessibilityState={{
            disabled: saving || !canSave,
          }}
          disabled={saving || !canSave}
          onPress={() => void submit()}
          style={[styles.saveButton, (saving || !canSave) && styles.disabled]}
          testID="save-delivery-location"
        >
          <Text
            style={styles.actionIconLight}
            testID="delivery-location-save-icon"
          >
            ✓
          </Text>
          <Text
            adjustsFontSizeToFit
            minimumFontScale={0.75}
            numberOfLines={2}
            style={styles.saveText}
            testID="delivery-location-save-label"
          >
            {saving
              ? rtl
                ? 'جارٍ الحفظ…'
                : 'Saving…'
              : rtl
                ? 'حفظ واستخدام العنوان'
                : 'Save and use address'}
          </Text>
        </Pressable>
      </View>
    </View>
  );
});

const shadow = {
  shadowColor: '#18372B',
  shadowOpacity: 0.2,
  shadowRadius: 8,
  shadowOffset: { width: 0, height: 4 },
  elevation: 5,
};

const styles = StyleSheet.create({
  root: {
    marginTop: 12,
    padding: 14,
    borderRadius: 25,
    backgroundColor: '#DCEAE2',
    gap: 10,
  },
  title: { color: '#08764F', fontSize: 22, textAlign: 'center' },
  help: { color: '#355F4E', fontSize: 14, textAlign: 'center' },
  mapFrame: {
    height: 230,
    overflow: 'hidden',
    borderRadius: 24,
    backgroundColor: '#CFDDD4',
    ...shadow,
  },
  map: { position: 'absolute', top: 0, right: 0, bottom: 0, left: 0 },
  fallbackTile: {
    position: 'absolute',
    width: MAP_TILE_SIZE,
    height: MAP_TILE_SIZE,
  },
  fallbackPin: {
    position: 'absolute',
    left: '50%',
    top: '50%',
    width: 34,
    height: 34,
    marginLeft: -17,
    marginTop: -28,
    borderRadius: 17,
    backgroundColor: '#08764F',
    borderWidth: 5,
    borderColor: '#FFFFFF',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  fallbackPinText: { color: '#08764F', fontSize: 1 },
  mapAttribution: {
    position: 'absolute',
    right: 4,
    bottom: 3,
    paddingHorizontal: 4,
    borderRadius: 4,
    backgroundColor: 'rgba(255,255,255,0.78)',
    color: '#355F4E',
    fontSize: 9,
  },
  webHint: {
    margin: 'auto',
    padding: 20,
    color: '#355F4E',
    textAlign: 'center',
  },
  locateButton: {
    minHeight: 88,
    overflow: 'hidden',
    paddingHorizontal: 12,
    paddingVertical: 9,
    borderRadius: 23,
    backgroundColor: '#EAF2ED',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 3,
    ...shadow,
  },
  locateButtonEnglish: {
    direction: 'ltr',
    flexDirection: 'row',
    gap: 8,
  },
  locateIcon: {
    color: '#08764F',
    fontSize: 30,
    lineHeight: 32,
    textAlign: 'center',
  },
  locateIconEnglish: { fontSize: 36, lineHeight: 38.4 },
  locateText: {
    width: '100%',
    flexShrink: 1,
    color: '#08764F',
    fontSize: 17,
    lineHeight: 21,
    textAlign: 'center',
  },
  locateTextEnglish: {
    width: 'auto',
    fontSize: 15.3,
    lineHeight: 18.9,
    textAlign: 'left',
    writingDirection: 'ltr',
  },
  coordinates: {
    color: '#486C5D',
    fontSize: 13,
    textAlign: 'center',
    fontVariant: ['tabular-nums'],
  },
  field: {
    minHeight: 52,
    paddingHorizontal: 16,
    borderRadius: 21,
    backgroundColor: '#F0F5F1',
    color: '#08764F',
    fontSize: 16,
  },
  message: { color: '#B6382B', fontSize: 14, textAlign: 'center' },
  actions: { flexDirection: 'row', alignItems: 'stretch', gap: 9 },
  cancelButton: {
    flex: 1,
    minWidth: 0,
    minHeight: 88,
    overflow: 'hidden',
    paddingHorizontal: 10,
    paddingVertical: 9,
    borderRadius: 23,
    backgroundColor: '#EAF2ED',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 3,
  },
  actionIcon: {
    color: '#08764F',
    fontSize: 29,
    lineHeight: 31,
    textAlign: 'center',
  },
  actionIconLight: {
    color: '#FFFFFF',
    fontSize: 27,
    lineHeight: 31,
    textAlign: 'center',
  },
  cancelText: {
    width: '100%',
    flexShrink: 1,
    color: '#08764F',
    fontSize: 16,
    lineHeight: 20,
    textAlign: 'center',
  },
  saveButton: {
    flex: 1,
    minWidth: 0,
    minHeight: 88,
    overflow: 'hidden',
    paddingHorizontal: 10,
    paddingVertical: 9,
    borderRadius: 23,
    backgroundColor: '#08764F',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 3,
    ...shadow,
  },
  saveText: {
    width: '100%',
    flexShrink: 1,
    color: '#FFFFFF',
    fontSize: 16,
    lineHeight: 20,
    textAlign: 'center',
  },
  disabled: { opacity: 0.55 },
});
