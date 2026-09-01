import { useMutation, useQuery } from '@tanstack/react-query';
import { router } from 'expo-router';
import { useCallback, useMemo, useState } from 'react';
import {
  Image,
  KeyboardAvoidingView,
  Modal,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  View,
} from 'react-native';
import { useCartStore, type CartLineInput } from '@/features/cart/store';
import { CatalogImage } from '@/features/catalog/CatalogImage';
import {
  activePrice,
  localizedItemName,
  type CatalogItem,
} from '@/features/catalog/catalog-api';
import { catalogAssets, catalogFallbackImage } from '@/features/catalog/assets';
import { SelectorChevron } from '@/features/catalog/CommerceChrome';
import { localizedOutletName } from '@/features/catalog/outlet-api';
import { useCatalogContext } from '@/features/catalog/store';
import { useCatalog } from '@/features/catalog/use-catalog';
import { useOutlets } from '@/features/catalog/use-outlets';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { loadSession } from '@/shared/auth/session-store';
import { createIdempotencyKey } from '@/shared/api/idempotency';
import { ApiError } from '@/shared/api/errors';
import { useConnectivity } from '@/shared/connectivity/ConnectivityProvider';
import { getLocale } from '@/shared/i18n';
import { AppText as Text } from '@/shared/ui/AppText';
import {
  createOrder,
  isResolvedAddress,
  loadAddresses,
  loadCheckoutQuote,
  loadProfile,
  type CheckoutQuote,
  type CreateOrderContext,
  type CustomerAddress,
  type CustomerProfile,
} from './commerce-api';
import { DeliveryLocationPicker } from './DeliveryLocationPicker';
import { localizedLocationName } from './location-display';
import { vatLabel } from './vat-label';
import { resolveCheckoutPriceScope } from './checkout-price-scope';

type Fulfilment = 'PICKUP' | 'DELIVERY';
type PaymentMethod = 'cash' | 'mada';
type CheckoutAccount = {
  addresses: CustomerAddress[];
  profile: CustomerProfile;
};
interface CheckoutRow {
  line: CartLineInput;
  index: number;
  entry?: CatalogItem;
}

export const DELIVERY_OUTSIDE_SERVICE_ZONE_CODE =
  'delivery.address_outside_service_zone';

export function deliveryOutsideServiceZoneMessage(rtl: boolean): string {
  return rtl
    ? 'لا يمكنك إكمال الطلب لأن عنوان التوصيل الخاص بك خارج نطاق الخدمة.'
    : 'You cannot complete the order because your delivery address is outside the service zone.';
}

function checkoutFailureMessage(
  error: unknown,
  rtl: boolean,
  fallback: string,
): string {
  if (
    error instanceof ApiError &&
    error.serverCode === DELIVERY_OUTSIDE_SERVICE_ZONE_CODE
  ) {
    return deliveryOutsideServiceZoneMessage(rtl);
  }
  return fallback;
}

export function CheckoutScreen() {
  const { isOnline } = useConnectivity();
  const locale = getLocale();
  const rtl = locale === 'ar';
  const catalog = useCatalog();
  const outlets = useOutlets();
  const outletId = useCatalogContext((state) => state.outletId);
  const lines = useCartStore((state) => state.lines);
  const setContext = useCartStore((state) => state.setContext);
  const setQuantity = useCartStore((state) => state.setQuantity);
  const orderNote = useCartStore((state) => state.orderNote);
  const offerCode = useCartStore((state) => state.couponCode);
  const clear = useCartStore((state) => state.clear);
  const [fulfilment, setFulfilment] = useState<Fulfilment>('DELIVERY');
  const [selectedAddressId, setSelectedAddressId] = useState<string>();
  const [addressMenuOpen, setAddressMenuOpen] = useState(false);
  const [addressFormOpen, setAddressFormOpen] = useState(false);
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('cash');
  const [paymentNotice, setPaymentNotice] = useState<string>();
  const [orderNotice, setOrderNotice] = useState<string>();
  const [attemptId] = useState(() => createIdempotencyKey('MOBILE'));

  const account = useQuery({
    queryKey: ['mobile', 'customer', 'checkout-account', locale],
    queryFn: async (): Promise<CheckoutAccount | null> => {
      if (!(await loadSession())) return null;
      const [addresses, profile] = await Promise.all([
        loadAddresses(),
        loadProfile(),
      ]);
      return { addresses, profile };
    },
    retry: false,
  });
  const addresses = account.data?.addresses ?? [];
  const selectedAddress =
    addresses.find((value) => value.id === selectedAddressId) ??
    addresses.find((value) => value.defaultAddress) ??
    addresses[0];
  const rows = useMemo<CheckoutRow[]>(
    () =>
      lines.map((line, index) => ({
        line,
        index,
        entry: catalog.data?.items.find(
          (value) => value.item.id === line.menuItemId,
        ),
      })),
    [catalog.data?.items, lines],
  );
  const orderContext = useMemo<CreateOrderContext | null>(() => {
    const first = rows[0]?.entry;
    const salesChannelId = catalog.data?.salesChannelId;
    const firstPrice = first
      ? activePrice(first, outletId, salesChannelId)
      : undefined;
    const catalogItems = catalog.data?.items ?? [];
    const firstScope = resolveCheckoutPriceScope(
      catalogItems,
      firstPrice,
      outletId,
      salesChannelId,
    );
    if (
      !first?.item.brandId ||
      !firstPrice ||
      !firstScope ||
      !rows.length ||
      rows.some((row) => {
        const price = row.entry
          ? activePrice(row.entry, outletId, salesChannelId)
          : undefined;
        const scope = resolveCheckoutPriceScope(
          catalogItems,
          price,
          outletId,
          salesChannelId,
        );
        return (
          !row.entry ||
          row.entry.item.brandId !== first.item.brandId ||
          !price ||
          !scope ||
          scope.outletId !== firstScope.outletId ||
          scope.salesChannelId !== firstScope.salesChannelId
        );
      })
    )
      return null;
    if (
      fulfilment === 'DELIVERY' &&
      (!selectedAddress || !isResolvedAddress(selectedAddress))
    )
      return null;
    return {
      brandId: first.item.brandId,
      outletId: firstScope.outletId,
      salesChannelId: firstScope.salesChannelId,
      orderType: fulfilment,
      deliveryAddressId:
        fulfilment === 'DELIVERY' ? selectedAddress?.id : undefined,
      paymentMethod: 'CASH',
      externalOrderId: attemptId,
      customerNote: orderNote,
      offerCode,
      lines,
    };
  }, [
    attemptId,
    catalog.data?.items,
    catalog.data?.salesChannelId,
    fulfilment,
    lines,
    orderNote,
    offerCode,
    outletId,
    rows,
    selectedAddress,
  ]);
  const quote = useQuery({
    queryKey: ['mobile', 'customer', 'checkout-quote', orderContext],
    queryFn: () => loadCheckoutQuote(orderContext!),
    enabled: account.data != null && orderContext != null,
    retry: false,
  });
  const cashAvailable = quote.data?.paymentMethods.includes('CASH') ?? false;
  const canSubmit =
    isOnline &&
    account.data != null &&
    orderContext != null &&
    quote.data != null &&
    !quote.isError &&
    paymentMethod === 'cash' &&
    cashAvailable;
  const order = useMutation({
    mutationFn: () => {
      if (!orderContext) throw new Error('Checkout context is incomplete');
      return createOrder(orderContext);
    },
    onSuccess: (created) => {
      clear();
      router.replace(`/orders/${created.id}?created=true` as never);
    },
    onError: (error) =>
      setOrderNotice(
        checkoutFailureMessage(
          error,
          rtl,
          rtl
            ? 'رفض الخادم الطلب. حدّث الأسعار وتحقق من العنوان وتوفر الأصناف.'
            : 'The backend rejected the order. Refresh the quote and check the address and item availability.',
        ),
      ),
  });
  const outlet = outlets.data?.find((value) => value.id === outletId);
  const changeFulfilment = (value: Fulfilment) => {
    setAddressFormOpen(false);
    setFulfilment(value);
    setPaymentMethod('cash');
    setPaymentNotice(undefined);
    setOrderNotice(undefined);
    if (outletId)
      setContext(
        outletId,
        value === 'DELIVERY' ? 'MOBILE_DELIVERY' : 'MOBILE_PICKUP',
      );
  };

  return (
    <ScreenBackground source={catalogAssets.checkoutBackground} mirror>
      <View
        accessibilityElementsHidden={addressFormOpen}
        importantForAccessibility={
          addressFormOpen ? 'no-hide-descendants' : 'auto'
        }
        pointerEvents={addressFormOpen ? 'none' : 'auto'}
        style={styles.root}
        testID="checkout-canvas"
      >
        <CheckoutHeader rtl={rtl} />
        <ScrollView
          bounces={false}
          contentContainerStyle={styles.page}
          keyboardShouldPersistTaps="handled"
          showsVerticalScrollIndicator={false}
        >
          <View style={styles.checkoutPanel}>
            <FulfilmentTabs
              fulfilment={fulfilment}
              onChange={changeFulfilment}
              rtl={rtl}
            />
            {account.isLoading ? (
              <StateMessage
                text={rtl ? 'جارٍ تحميل حسابك…' : 'Loading your account…'}
                rtl={rtl}
              />
            ) : account.isError ? (
              <StateMessage
                alert
                rtl={rtl}
                text={
                  rtl
                    ? 'تعذر تحميل بيانات حسابك. حاول مرة أخرى.'
                    : 'Your account details could not be loaded. Try again.'
                }
              />
            ) : account.data == null ? (
              <SignInState rtl={rtl} />
            ) : fulfilment === 'DELIVERY' ? (
              <>
                {selectedAddress && !isResolvedAddress(selectedAddress) ? (
                  <StateMessage
                    alert
                    rtl={rtl}
                    text={
                      rtl
                        ? 'حدّث هذا العنوان باختيار مدينة وحي رسميين قبل التوصيل.'
                        : 'Update this address by selecting an official city and neighborhood before delivery.'
                    }
                  />
                ) : null}
                <AddressSection
                  addresses={addresses}
                  selected={selectedAddress}
                  menuOpen={addressMenuOpen}
                  onToggleMenu={() => setAddressMenuOpen((value) => !value)}
                  onSelect={(id) => {
                    setSelectedAddressId(id);
                    setAddressMenuOpen(false);
                    setOrderNotice(undefined);
                  }}
                  onAdd={() => {
                    setAddressMenuOpen(false);
                    setAddressFormOpen(true);
                  }}
                  locale={locale}
                  rtl={rtl}
                />
              </>
            ) : (
              <PickupSection
                label={
                  outlet
                    ? localizedOutletName(outlet, locale)
                    : rtl
                      ? 'الفرع المختار'
                      : 'Selected outlet'
                }
                rtl={rtl}
              />
            )}
            {account.data ? (
              <CustomerFacts
                estimate={quote.data?.estimatedFulfillmentMinutes}
                profile={account.data.profile}
                rtl={rtl}
              />
            ) : null}
          </View>
          <OrderSummary
            rows={rows}
            quote={quote.data}
            quoteLoading={quote.isLoading || quote.isFetching}
            locale={locale}
            rtl={rtl}
            onQuantity={setQuantity}
          />
          <PaymentSection
            selected={paymentMethod}
            cashAvailable={cashAvailable}
            notice={paymentNotice}
            onSelect={(value) => {
              if (value === 'mada') {
                setPaymentMethod('cash');
                setPaymentNotice(
                  rtl
                    ? 'طريقة الدفع هذه غير مطبقة حاليًا، وستتوفر قريبًا.'
                    : 'This payment method is not currently implemented. It is coming soon.',
                );
                return;
              }
              setPaymentMethod('cash');
              setPaymentNotice(undefined);
            }}
            rtl={rtl}
          />
          <TotalsSection
            quote={quote.data}
            loading={quote.isLoading || quote.isFetching}
            error={
              quote.isError
                ? (quote.error ?? new Error('Checkout quote failed'))
                : undefined
            }
            notice={orderNotice}
            canSubmit={canSubmit}
            submitting={order.isPending}
            onRetry={() => void quote.refetch()}
            onSubmit={() => order.mutate()}
            rtl={rtl}
          />
        </ScrollView>
      </View>
      <Modal
        animationType="fade"
        hardwareAccelerated
        navigationBarTranslucent
        onRequestClose={() => setAddressFormOpen(false)}
        statusBarTranslucent
        transparent
        visible={addressFormOpen && fulfilment === 'DELIVERY'}
      >
        <DeliveryLocationModal
          initialAddress={selectedAddress}
          rtl={rtl}
          onClose={() => setAddressFormOpen(false)}
          onSaved={async (created) => {
            setSelectedAddressId(created.id);
            setAddressFormOpen(false);
            await account.refetch();
          }}
        />
      </Modal>
    </ScreenBackground>
  );
}

function DeliveryLocationModal({
  initialAddress,
  rtl,
  onClose,
  onSaved,
}: {
  initialAddress?: CustomerAddress;
  rtl: boolean;
  onClose(): void;
  onSaved(address: CustomerAddress): Promise<void>;
}) {
  const [mapInteracting, setMapInteracting] = useState(false);
  const cancel = useCallback(() => {
    setMapInteracting(false);
    onClose();
  }, [onClose]);
  const save = useCallback(
    async (address: CustomerAddress) => {
      setMapInteracting(false);
      await onSaved(address);
    },
    [onSaved],
  );

  return (
    <KeyboardAvoidingView
      behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
      keyboardVerticalOffset={0}
      style={styles.locationModalKeyboard}
      testID="delivery-location-keyboard-avoider"
    >
      <View style={styles.locationModalBackdrop}>
        <ScrollView
          automaticallyAdjustKeyboardInsets
          bounces={false}
          contentContainerStyle={styles.locationModalContent}
          keyboardDismissMode={
            Platform.OS === 'ios' ? 'interactive' : 'on-drag'
          }
          keyboardShouldPersistTaps="handled"
          nestedScrollEnabled
          scrollEnabled={!mapInteracting}
          showsVerticalScrollIndicator={false}
          style={styles.locationModalScroll}
          testID="delivery-location-modal-scroll"
        >
          <DeliveryLocationPicker
            initialAddress={initialAddress}
            onMapInteractionChange={setMapInteracting}
            rtl={rtl}
            onCancel={cancel}
            onSaved={save}
          />
        </ScrollView>
      </View>
    </KeyboardAvoidingView>
  );
}

function leaveCheckout() {
  if (router.canGoBack()) {
    router.back();
    return;
  }
  router.replace('/cart');
}

function CheckoutHeader({ rtl }: { rtl: boolean }) {
  return (
    <View
      testID="checkout-header"
      style={[styles.header, !rtl && styles.englishPhysicalReverse]}
    >
      <Image
        source={catalogAssets.cart}
        resizeMode="contain"
        style={[styles.cart, !rtl && styles.cartEnglish]}
        testID="checkout-cart-button"
      />
      <Text
        adjustsFontSizeToFit
        minimumFontScale={0.72}
        numberOfLines={1}
        style={[styles.title, !rtl && styles.titleEnglish]}
        testID="checkout-title"
      >
        {rtl ? 'الدفع وإتمام الطلب' : 'Order Completion'}
      </Text>
      <Pressable
        accessibilityLabel={rtl ? 'رجوع' : 'Back'}
        accessibilityRole="button"
        onPress={leaveCheckout}
        style={[styles.backButton, !rtl && styles.backButtonEnglish]}
        testID="checkout-return"
      >
        <Image
          source={catalogAssets.back}
          resizeMode="contain"
          style={[styles.back, !rtl && styles.backEnglish]}
          testID="checkout-return-icon"
        />
      </Pressable>
    </View>
  );
}

function FulfilmentTabs({
  fulfilment,
  onChange,
  rtl,
}: {
  fulfilment: Fulfilment;
  onChange(value: Fulfilment): void;
  rtl: boolean;
}) {
  return (
    <View
      accessibilityRole="radiogroup"
      style={[styles.tabs, !rtl && styles.englishPhysicalReverse]}
      testID="checkout-fulfilment-tabs"
    >
      <Pressable
        testID="fulfilment-delivery"
        accessibilityRole="radio"
        accessibilityState={{ checked: fulfilment === 'DELIVERY' }}
        onPress={() => onChange('DELIVERY')}
        style={[styles.tab, fulfilment === 'DELIVERY' && styles.tabSelected]}
      >
        <Text style={styles.tabText}>{rtl ? 'توصيل' : 'Delivery'}</Text>
      </Pressable>
      <Pressable
        testID="fulfilment-pickup"
        accessibilityRole="radio"
        accessibilityState={{ checked: fulfilment === 'PICKUP' }}
        onPress={() => onChange('PICKUP')}
        style={[styles.tab, fulfilment === 'PICKUP' && styles.tabSelected]}
      >
        <Text style={styles.tabText}>
          {rtl ? 'إستلام من الفرع' : 'Pick up'}
        </Text>
      </Pressable>
    </View>
  );
}

function AddressSection({
  addresses,
  selected,
  menuOpen,
  onToggleMenu,
  onSelect,
  onAdd,
  locale,
  rtl,
}: {
  addresses: CustomerAddress[];
  selected?: CustomerAddress;
  menuOpen: boolean;
  onToggleMenu(): void;
  onSelect(id: string): void;
  onAdd(): void;
  locale: 'ar' | 'en';
  rtl: boolean;
}) {
  return (
    <View>
      <Pressable
        testID="address-selector"
        accessibilityRole="button"
        accessibilityState={{ expanded: menuOpen }}
        onPress={onToggleMenu}
        style={[styles.addressSelector, !rtl && styles.englishPhysicalReverse]}
      >
        <AddressIcon />
        <Text
          numberOfLines={1}
          style={[styles.addressSelectorText, rtl && styles.rtlText]}
          testID="address-selector-label"
        >
          {localizedAddressSelectorLabel(selected?.label, rtl)}
        </Text>
        <View
          pointerEvents="none"
          style={styles.addressSelectorChevronSlot}
          testID="address-selector-chevron-slot"
        >
          <SelectorChevron
            expanded={menuOpen}
            testID="address-selector-chevron"
          />
        </View>
      </Pressable>
      {menuOpen ? (
        <View style={styles.addressMenu}>
          {addresses.map((address) => (
            <Pressable
              key={address.id}
              testID={`address-option-${address.id}`}
              accessibilityRole="radio"
              accessibilityState={{ checked: selected?.id === address.id }}
              onPress={() => onSelect(address.id)}
              style={[
                styles.addressOption,
                selected?.id === address.id && styles.addressOptionSelected,
              ]}
            >
              <Text
                style={[styles.addressOptionTitle, rtl && styles.rtlBlockText]}
              >
                {address.label}
              </Text>
              <Text
                style={[styles.addressOptionCopy, rtl && styles.rtlBlockText]}
              >
                {localizedLocationName(
                  {
                    name: address.city,
                    nameAr: address.cityAr ?? undefined,
                    nameEn: address.cityEn ?? undefined,
                  },
                  locale,
                )}{' '}
                ·{' '}
                {localizedLocationName(
                  {
                    name: address.district,
                    nameAr: address.districtAr ?? undefined,
                    nameEn: address.districtEn ?? undefined,
                  },
                  locale,
                )}{' '}
                · {address.addressLine}
              </Text>
            </Pressable>
          ))}
          {!addresses.length ? (
            <StateMessage
              text={rtl ? 'لا توجد عناوين محفوظة.' : 'No saved addresses.'}
              rtl={rtl}
            />
          ) : null}
        </View>
      ) : null}
      <View
        style={[
          styles.addressCard,
          !rtl && styles.englishPhysicalReverse,
          rtl && styles.rtlPhysicalRow,
        ]}
        testID="checkout-address-card"
      >
        <Image
          source={catalogAssets.checkoutAddress}
          resizeMode="contain"
          style={styles.addressSummaryIcon}
          testID="checkout-address-summary-icon"
        />
        <View style={styles.addressFacts}>
          <FactRow
            testID="checkout-city-row"
            label={rtl ? 'المدينة:' : 'City:'}
            value={
              selected
                ? localizedLocationName(
                    {
                      name: selected.city,
                      nameAr: selected.cityAr ?? undefined,
                      nameEn: selected.cityEn ?? undefined,
                    },
                    locale,
                  ) || '—'
                : '—'
            }
            rtl={rtl}
          />
          <FactRow
            testID="checkout-district-row"
            label={rtl ? 'الحي:' : 'District:'}
            value={
              selected
                ? localizedLocationName(
                    {
                      name: selected.district,
                      nameAr: selected.districtAr ?? undefined,
                      nameEn: selected.districtEn ?? undefined,
                    },
                    locale,
                  ) || '—'
                : '—'
            }
            rtl={rtl}
          />
          <FactRow
            testID="checkout-street-row"
            label={rtl ? 'الشارع:' : 'Street:'}
            value={selected?.addressLine ?? '—'}
            rtl={rtl}
          />
          <Pressable
            testID="add-address"
            accessibilityRole="button"
            onPress={onAdd}
            style={styles.addAddress}
          >
            <Text style={[styles.addAddressText, rtl && styles.rtlWriting]}>
              {selected
                ? rtl
                  ? 'تعديل موقع التوصيل'
                  : 'Edit delivery location'
                : rtl
                  ? 'إضافة موقع التوصيل'
                  : 'Add delivery location'}
            </Text>
          </Pressable>
        </View>
      </View>
    </View>
  );
}

function localizedAddressSelectorLabel(
  label: string | undefined,
  rtl: boolean,
): string {
  if (!rtl) return label ?? 'Your address';
  if (!label) return 'قائمة العناوين';
  if (/\p{Script=Arabic}/u.test(label)) return label;

  const standardLabels: Record<string, string> = {
    HOME: 'المنزل',
    WORK: 'العمل',
    OFFICE: 'المكتب',
  };
  return standardLabels[label.trim().toUpperCase()] ?? 'عنوان محفوظ';
}

function AddressIcon() {
  return (
    <View style={styles.addressSelectorIcon} testID="address-selector-icon">
      <View style={styles.addressSelectorPinTail} />
      <View style={styles.addressSelectorPinHead}>
        <Text style={styles.addressSelectorHome}>⌂</Text>
      </View>
      <Text style={styles.addressSelectorSparkle}>✦</Text>
    </View>
  );
}

function PickupSection({ label, rtl }: { label: string; rtl: boolean }) {
  return (
    <View
      style={[styles.pickupCard, !rtl && styles.englishPhysicalReverse]}
      testID="checkout-pickup-card"
    >
      <Image
        source={catalogAssets.locationStore}
        resizeMode="contain"
        style={styles.pickupIcon}
      />
      <View style={styles.pickupCopy}>
        <Text style={[styles.sectionTitle, rtl && styles.rtlBlockText]}>
          {rtl ? 'الإستلام من الفرع' : 'Pickup from outlet'}
        </Text>
        <Text style={[styles.highlightValue, rtl && styles.rtlBlockText]}>
          {label}
        </Text>
      </View>
    </View>
  );
}

function CustomerFacts({
  estimate,
  profile,
  rtl,
}: {
  estimate?: number;
  profile: CustomerProfile;
  rtl: boolean;
}) {
  return (
    <View style={styles.customerFacts}>
      <FactRow
        testID="checkout-estimate-row"
        label={rtl ? 'وقت التجهيز المتوقع' : 'Expected preparation time'}
        value={
          estimate ? (rtl ? `${estimate} دقيقة` : `${estimate} minutes`) : '—'
        }
        rtl={rtl}
      />
      <FactRow
        testID="checkout-customer-name-row"
        label={rtl ? 'إسمك:' : 'Your name:'}
        value={profile.fullName || '—'}
        rtl={rtl}
      />
      <FactRow
        testID="checkout-customer-phone-row"
        label={rtl ? 'رقم جوالك:' : 'Mobile number:'}
        value={profile.phone || '—'}
        rtl={rtl}
      />
    </View>
  );
}

function FactRow({
  label,
  value,
  rtl,
  testID,
}: {
  label: string;
  value: string;
  rtl: boolean;
  testID?: string;
}) {
  return (
    <View
      testID={testID}
      style={[
        styles.factRow,
        !rtl && styles.englishPhysicalReverse,
        rtl && styles.rtlPhysicalRow,
        rtl && styles.rtlFactRow,
      ]}
    >
      <Text
        style={[
          styles.factValue,
          rtl && styles.rtlText,
          rtl && styles.rtlFactValue,
        ]}
      >
        {value}
      </Text>
      <Text
        style={[
          styles.factLabel,
          rtl && styles.rtlText,
          rtl && styles.rtlFactLabel,
        ]}
      >
        {label}
      </Text>
    </View>
  );
}

function OrderSummary({
  rows,
  quote,
  quoteLoading,
  locale,
  rtl,
  onQuantity,
}: {
  rows: CheckoutRow[];
  quote?: CheckoutQuote;
  quoteLoading: boolean;
  locale: 'ar' | 'en';
  rtl: boolean;
  onQuantity(key: string, quantity: number): void;
}) {
  return (
    <View style={styles.sectionPanel}>
      <Text style={[styles.sectionTitle, rtl && styles.rtlBlockText]}>
        {rtl ? 'ملخص الطلب:' : 'Order summary'}
      </Text>
      {!rows.length ? (
        <View style={styles.emptyCart}>
          <Text style={[styles.stateText, rtl && styles.rtlBlockText]}>
            {rtl ? 'سلتك فارغة.' : 'Your cart is empty.'}
          </Text>
          <Pressable
            onPress={() => router.replace('/menu')}
            style={styles.saveAddress}
          >
            <Text style={[styles.saveAddressText, rtl && styles.rtlWriting]}>
              {rtl ? 'تصفح القائمة' : 'Browse menu'}
            </Text>
          </Pressable>
        </View>
      ) : null}
      {rows.map((row) => {
        const serverLine = quote?.lines[row.index];
        return (
          <View
            key={row.line.key}
            style={[
              styles.orderLine,
              !rtl && styles.englishPhysicalReverse,
              rtl && styles.rtlPhysicalRow,
            ]}
            testID={`checkout-order-line-${row.line.key}`}
          >
            <View style={styles.linePrice}>
              <Image
                source={catalogAssets.currency}
                resizeMode="contain"
                style={styles.currency}
              />
              <Text style={styles.linePriceText}>
                {quoteLoading ? '…' : (serverLine?.totalPrice ?? '—')}
              </Text>
            </View>
            <View
              testID={`checkout-quantity-${row.line.key}`}
              style={[
                styles.quantity,
                rtl ? styles.rtlPhysicalRow : styles.englishCounterOrder,
              ]}
            >
              <Pressable
                accessibilityLabel={rtl ? 'زيادة الكمية' : 'Increase quantity'}
                onPress={() => onQuantity(row.line.key, row.line.quantity + 1)}
                style={styles.quantityAdd}
              >
                <Text style={styles.quantityAddText}>+</Text>
              </Pressable>
              <Text style={styles.quantityValue}>{row.line.quantity}</Text>
              <Pressable
                accessibilityLabel={rtl ? 'تقليل الكمية' : 'Decrease quantity'}
                onPress={() => onQuantity(row.line.key, row.line.quantity - 1)}
                style={styles.quantitySubtract}
              >
                <Text style={styles.quantitySubtractText}>−</Text>
              </Pressable>
            </View>
            <Text
              numberOfLines={2}
              style={[styles.lineName, rtl && styles.rtlText]}
            >
              {row.entry
                ? localizedItemName(row.entry.item, locale)
                : rtl
                  ? 'صنف غير متاح'
                  : 'Unavailable item'}
            </Text>
            {row.entry ? (
              <CatalogImage
                item={row.entry.item}
                fallbackIndex={row.index}
                style={styles.thumb}
              />
            ) : (
              <Image
                source={catalogFallbackImage(row.index)}
                style={styles.thumb}
              />
            )}
          </View>
        );
      })}
    </View>
  );
}

function PaymentSection({
  selected,
  cashAvailable,
  notice,
  onSelect,
  rtl,
}: {
  selected: PaymentMethod;
  cashAvailable: boolean;
  notice?: string;
  onSelect(value: PaymentMethod): void;
  rtl: boolean;
}) {
  return (
    <View style={styles.sectionPanel}>
      <Text style={[styles.sectionTitle, rtl && styles.rtlBlockText]}>
        {rtl ? 'طريقة الدفع:' : 'Payment method'}
      </Text>
      <View
        accessibilityRole="radiogroup"
        style={[styles.paymentTabs, !rtl && styles.englishPhysicalReverse]}
        testID="checkout-payment-tabs"
      >
        <Pressable
          testID="payment-cash"
          accessibilityRole="radio"
          accessibilityState={{
            checked: selected === 'cash',
            disabled: !cashAvailable,
          }}
          disabled={!cashAvailable}
          onPress={() => onSelect('cash')}
          style={[
            styles.paymentTab,
            selected === 'cash' && styles.paymentSelected,
            !cashAvailable && styles.disabled,
          ]}
        >
          <Text style={[styles.paymentText, rtl && styles.rtlWriting]}>
            {rtl ? 'كاش عند الإستلام' : 'Cash on receipt'}
          </Text>
        </Pressable>
        <Pressable
          testID="payment-mada"
          accessibilityRole="radio"
          accessibilityState={{ checked: false, disabled: true }}
          onPress={() => onSelect('mada')}
          style={[styles.paymentTab, styles.disabled]}
        >
          <Image
            source={catalogAssets.mada}
            resizeMode="contain"
            style={styles.mada}
          />
        </Pressable>
      </View>
      {notice ? (
        <View style={styles.paymentUnavailableCard}>
          <Text
            accessibilityRole="alert"
            style={[styles.paymentUnavailableText, rtl && styles.rtlBlockText]}
          >
            {notice}
          </Text>
        </View>
      ) : null}
    </View>
  );
}

function TotalsSection({
  quote,
  loading,
  error,
  notice,
  canSubmit,
  submitting,
  onRetry,
  onSubmit,
  rtl,
}: {
  quote?: CheckoutQuote;
  loading: boolean;
  error?: unknown;
  notice?: string;
  canSubmit: boolean;
  submitting: boolean;
  onRetry(): void;
  onSubmit(): void;
  rtl: boolean;
}) {
  return (
    <View style={styles.sectionPanel}>
      <MoneyRow
        testID="checkout-subtotal-row"
        label={rtl ? 'المجموع الفرعي' : 'Subtotal'}
        value={loading ? '…' : (quote?.subtotal ?? '—')}
        rtl={rtl}
      />
      <MoneyRow
        label={rtl ? 'الخصم' : 'Discount'}
        value={loading ? '…' : (quote?.discountTotal ?? '—')}
        rtl={rtl}
      />
      {quote?.appliedOffers?.map((offer) => (
        <View
          key={offer.id}
          style={styles.appliedOffer}
          testID={`checkout-offer-${offer.id}`}
        >
          <Text style={[styles.appliedOfferTitle, rtl && styles.rtlBlockText]}>
            {rtl ? offer.titleAr : offer.titleEn}
          </Text>
          <Text
            style={[styles.appliedOfferExplanation, rtl && styles.rtlBlockText]}
          >
            {rtl ? offer.explanationAr : offer.explanationEn}
          </Text>
        </View>
      ))}
      <MoneyRow
        label={rtl ? 'التوصيل' : 'Delivery'}
        value={loading ? '…' : (quote?.deliveryFee ?? '—')}
        rtl={rtl}
      />
      <MoneyRow
        testID="checkout-tax-row"
        label={vatLabel(rtl, quote?.taxRate)}
        value={loading ? '…' : (quote?.taxTotal ?? '—')}
        rtl={rtl}
      />
      <MoneyRow
        label={rtl ? 'الإجمالي' : 'Total'}
        value={loading ? '…' : (quote?.grandTotal ?? '—')}
        strong
        rtl={rtl}
      />
      {error ? (
        <View style={styles.quoteError}>
          <Text
            accessibilityRole="alert"
            style={[styles.notice, rtl && styles.rtlBlockText]}
          >
            {checkoutFailureMessage(
              error,
              rtl,
              rtl
                ? 'تعذر تسعير الطلب من الخادم. تحقق من العرض المختار وتوفر الأصناف.'
                : 'The backend could not price this order. Check the selected offer and item availability.',
            )}
          </Text>
          <Pressable onPress={onRetry} style={styles.retry}>
            <Text style={[styles.retryText, rtl && styles.rtlWriting]}>
              {rtl ? 'إعادة المحاولة' : 'Retry'}
            </Text>
          </Pressable>
        </View>
      ) : null}
      {notice ? (
        <Text
          accessibilityRole="alert"
          style={[styles.notice, rtl && styles.rtlBlockText]}
        >
          {notice}
        </Text>
      ) : null}
      <Pressable
        testID="confirm-order"
        accessibilityRole="button"
        accessibilityState={{ disabled: !canSubmit || submitting }}
        disabled={!canSubmit || submitting}
        onPress={onSubmit}
        style={[styles.confirm, (!canSubmit || submitting) && styles.disabled]}
      >
        <Text style={[styles.confirmText, rtl && styles.rtlWriting]}>
          {submitting
            ? rtl
              ? 'جارٍ تأكيد الطلب…'
              : 'Confirming order…'
            : rtl
              ? 'تأكيد الطلب'
              : 'Confirm order'}
        </Text>
      </Pressable>
    </View>
  );
}

function MoneyRow({
  label,
  value,
  rtl,
  testID,
  strong = false,
}: {
  label: string;
  value: string;
  rtl: boolean;
  testID?: string;
  strong?: boolean;
}) {
  return (
    <View
      testID={testID}
      style={[
        styles.moneyRow,
        !rtl && styles.englishPhysicalReverse,
        rtl && styles.rtlPhysicalRow,
        strong && styles.moneyRowStrong,
      ]}
    >
      <View style={styles.moneyValue}>
        <Image
          source={catalogAssets.currency}
          resizeMode="contain"
          style={styles.moneyCurrency}
        />
        <Text
          style={[
            styles.moneyAmount,
            strong && styles.moneyAmountStrong,
            rtl && styles.rtlText,
          ]}
        >
          {value}
        </Text>
      </View>
      <Text
        style={[
          styles.moneyLabel,
          strong && styles.moneyLabelStrong,
          rtl && styles.rtlText,
        ]}
      >
        {label}
      </Text>
    </View>
  );
}

function SignInState({ rtl }: { rtl: boolean }) {
  return (
    <View style={styles.signInState}>
      <StateMessage
        rtl={rtl}
        text={
          rtl
            ? 'سجل الدخول لاستخدام عنوانك ووضع الطلب بأمان.'
            : 'Sign in to use your address and place the order securely.'
        }
      />
      <Pressable
        onPress={() => router.push('/auth')}
        style={styles.saveAddress}
      >
        <Text style={[styles.saveAddressText, rtl && styles.rtlWriting]}>
          {rtl ? 'تسجيل الدخول' : 'Sign in'}
        </Text>
      </Pressable>
    </View>
  );
}

function StateMessage({
  text,
  alert = false,
  rtl = false,
}: {
  text: string;
  alert?: boolean;
  rtl?: boolean;
}) {
  return (
    <Text
      accessibilityRole={alert ? 'alert' : undefined}
      style={[styles.stateText, rtl && styles.rtlBlockText]}
    >
      {text}
    </Text>
  );
}

const shadow = {
  shadowColor: '#18251E',
  shadowOffset: { width: 0, height: 5 },
  shadowOpacity: 0.27,
  shadowRadius: 7,
  elevation: 7,
} as const;
const fixedRow = { flexDirection: 'row' as const };
// Keep the Return control on the designed physical right. Native Yoga would
// otherwise inherit the app-wide RTL direction and flip the header.
const headerRow = Platform.select({
  web: { flexDirection: 'row' as const },
  default: { direction: 'ltr' as const, flexDirection: 'row' as const },
});
const styles = StyleSheet.create({
  root: { flex: 1 },
  rtlText: { textAlign: 'right', writingDirection: 'rtl' },
  rtlWriting: { writingDirection: 'rtl' },
  rtlBlockText: {
    width: '100%',
    alignSelf: 'stretch',
    textAlign: 'right',
    writingDirection: 'rtl',
  },
  locationModalKeyboard: { flex: 1 },
  locationModalBackdrop: {
    flex: 1,
    paddingHorizontal: 14,
    paddingVertical: 24,
    justifyContent: 'center',
    backgroundColor: 'rgba(14, 35, 25, 0.72)',
  },
  locationModalScroll: {
    width: '100%',
    maxWidth: 620,
    maxHeight: '96%',
    alignSelf: 'center',
  },
  locationModalContent: {
    flexGrow: 1,
    justifyContent: 'center',
    paddingBottom: 32,
  },
  header: {
    height: 102,
    paddingHorizontal: 14,
    ...headerRow,
    alignItems: 'center',
    backgroundColor: 'rgba(255,255,255,0.48)',
    zIndex: 20,
  },
  rtlPhysicalRow: { flexDirection: 'row-reverse' },
  englishPhysicalReverse: {
    direction: 'ltr',
    flexDirection: 'row-reverse',
  },
  cart: { width: 64, height: 64 },
  cartEnglish: { width: 57.6, height: 57.6 },
  title: {
    flex: 1,
    minWidth: 0,
    color: '#08764F',
    fontSize: 27,
    textAlign: 'center',
  },
  titleEnglish: { fontSize: 29.7 },
  backButton: {
    width: 54,
    height: 54,
    borderRadius: 27,
    backgroundColor: '#E7F0EB',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  back: { width: 39, height: 39 },
  backButtonEnglish: {
    width: 48.6,
    height: 48.6,
    borderRadius: 24.3,
    marginRight: 12,
  },
  backEnglish: {
    width: 35.1,
    height: 35.1,
    transform: [{ scaleX: -1 }],
  },
  page: { padding: 16, paddingBottom: 50, gap: 17 },
  checkoutPanel: {
    padding: 17,
    borderRadius: 32,
    backgroundColor: '#E2EDE6F7',
    ...shadow,
  },
  tabs: { ...fixedRow, gap: 10, marginBottom: 16 },
  tab: {
    flex: 1,
    minHeight: 58,
    paddingHorizontal: 8,
    borderRadius: 26,
    alignItems: 'center',
    justifyContent: 'center',
  },
  tabSelected: { backgroundColor: '#F1F6F2', ...shadow },
  tabText: { color: '#08764F', fontSize: 20, textAlign: 'center' },
  addressSelector: {
    minHeight: 66,
    paddingHorizontal: 15,
    borderRadius: 27,
    backgroundColor: '#EAF2ED',
    ...fixedRow,
    alignItems: 'center',
    gap: 10,
    ...shadow,
  },
  addressSelectorIcon: {
    width: 46,
    height: 46,
    borderRadius: 23,
    backgroundColor: '#F7E7B9',
    alignItems: 'center',
    justifyContent: 'center',
    transform: [{ rotate: '-3deg' }],
  },
  addressSelectorPinTail: {
    position: 'absolute',
    width: 12,
    height: 12,
    bottom: 6,
    borderRadius: 3,
    backgroundColor: '#08764F',
    transform: [{ rotate: '45deg' }],
  },
  addressSelectorPinHead: {
    zIndex: 1,
    width: 29,
    height: 29,
    borderRadius: 15,
    backgroundColor: '#08764F',
    alignItems: 'center',
    justifyContent: 'center',
  },
  addressSelectorHome: {
    marginTop: -2,
    color: '#FFF8E8',
    fontSize: 21,
    lineHeight: 24,
    fontWeight: '800',
  },
  addressSelectorSparkle: {
    position: 'absolute',
    zIndex: 2,
    top: 1,
    right: 2,
    color: '#FF6150',
    fontSize: 14,
    lineHeight: 16,
    transform: [{ rotate: '14deg' }],
  },
  addressSelectorText: {
    flex: 1,
    color: '#08764F',
    fontSize: 24,
    textAlign: 'right',
  },
  addressSelectorChevronSlot: {
    width: 34,
    height: 34,
    flexShrink: 0,
    alignSelf: 'center',
    alignItems: 'center',
    justifyContent: 'center',
  },
  addressMenu: {
    marginTop: 8,
    padding: 8,
    borderRadius: 24,
    backgroundColor: '#DCEAE2',
    ...shadow,
  },
  addressOption: {
    minHeight: 58,
    padding: 10,
    marginBottom: 6,
    borderRadius: 19,
    backgroundColor: '#EAF2ED',
  },
  addressOptionSelected: { borderWidth: 2, borderColor: '#08764F' },
  addressOptionTitle: { color: '#08764F', fontSize: 18, textAlign: 'right' },
  addressOptionCopy: { color: '#FF6150', fontSize: 13, textAlign: 'right' },
  addressCard: {
    marginTop: 14,
    padding: 12,
    borderRadius: 29,
    backgroundColor: '#EAF2ED',
    ...fixedRow,
    gap: 11,
    ...shadow,
  },
  addressSummaryIcon: { width: '38%', aspectRatio: 1, alignSelf: 'center' },
  addressFacts: { flex: 1, gap: 8, justifyContent: 'center' },
  factRow: {
    minHeight: 49,
    paddingHorizontal: 14,
    borderRadius: 22,
    backgroundColor: '#EAF2ED',
    ...fixedRow,
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 8,
    ...shadow,
  },
  factLabel: { flex: 1, color: '#08764F', fontSize: 17, textAlign: 'right' },
  factValue: {
    maxWidth: '55%',
    color: '#FF6150',
    fontSize: 16,
    textAlign: 'left',
  },
  rtlFactRow: { justifyContent: 'flex-start' },
  rtlFactLabel: { flex: 0, flexShrink: 0 },
  rtlFactValue: { flex: 1, maxWidth: '100%' },
  addAddress: {
    minHeight: 47,
    borderRadius: 21,
    backgroundColor: '#EAF2ED',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  addAddressText: { color: '#08764F', fontSize: 17 },
  saveAddress: {
    minHeight: 49,
    paddingHorizontal: 24,
    borderRadius: 23,
    backgroundColor: '#08764F',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  saveAddressText: { color: 'white', fontSize: 18 },
  pickupCard: {
    minHeight: 120,
    padding: 16,
    borderRadius: 28,
    backgroundColor: '#EAF2ED',
    ...fixedRow,
    alignItems: 'center',
    gap: 15,
    ...shadow,
  },
  pickupIcon: { width: 80, height: 80 },
  pickupCopy: { flex: 1 },
  highlightValue: { color: '#FF6150', fontSize: 21, textAlign: 'right' },
  customerFacts: { marginTop: 15, gap: 10 },
  sectionPanel: {
    padding: 17,
    borderRadius: 32,
    backgroundColor: '#E2EDE6F7',
    ...shadow,
  },
  sectionTitle: {
    marginBottom: 13,
    color: '#08764F',
    fontSize: 27,
    textAlign: 'right',
  },
  orderLine: {
    minHeight: 86,
    marginBottom: 12,
    padding: 9,
    borderRadius: 27,
    backgroundColor: '#EAF2ED',
    ...fixedRow,
    alignItems: 'center',
    gap: 8,
    ...shadow,
  },
  linePrice: { ...fixedRow, alignItems: 'center', minWidth: 61 },
  currency: { width: 25, height: 25 },
  linePriceText: { color: '#FF6150', fontSize: 20 },
  quantity: {
    width: 90,
    height: 44,
    paddingHorizontal: 5,
    borderRadius: 19,
    backgroundColor: '#DCE9E2',
    ...fixedRow,
    alignItems: 'center',
    justifyContent: 'space-between',
    ...shadow,
  },
  englishCounterOrder: { flexDirection: 'row-reverse' },
  quantityAdd: {
    width: 28,
    height: 28,
    borderRadius: 14,
    backgroundColor: '#08764F',
    alignItems: 'center',
    justifyContent: 'center',
  },
  quantityAddText: { color: 'white', fontSize: 21, lineHeight: 23 },
  quantitySubtract: { width: 25, alignItems: 'center' },
  quantitySubtractText: { color: '#08764F', fontSize: 25 },
  quantityValue: { color: '#08764F', fontSize: 22 },
  lineName: { flex: 1, color: '#FF6150', fontSize: 17, textAlign: 'right' },
  thumb: { width: 64, height: 64, borderRadius: 16 },
  emptyCart: { alignItems: 'center', gap: 12 },
  paymentTabs: { ...fixedRow, gap: 12 },
  paymentTab: {
    flex: 1,
    minHeight: 62,
    borderRadius: 26,
    backgroundColor: '#EAF2ED',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  paymentSelected: { borderWidth: 2, borderColor: '#08764F' },
  paymentText: { color: '#08764F', fontSize: 18, textAlign: 'center' },
  mada: { width: '75%', height: 48 },
  paymentUnavailableCard: {
    minHeight: 58,
    marginTop: 12,
    paddingHorizontal: 16,
    paddingVertical: 12,
    borderRadius: 23,
    backgroundColor: '#F7E5E0',
    justifyContent: 'center',
    ...shadow,
  },
  paymentUnavailableText: {
    color: '#9D443D',
    fontSize: 15,
    lineHeight: 22,
    textAlign: 'center',
  },
  moneyRow: {
    minHeight: 49,
    marginBottom: 8,
    paddingHorizontal: 16,
    borderRadius: 21,
    backgroundColor: '#EAF2ED',
    ...fixedRow,
    alignItems: 'center',
    justifyContent: 'space-between',
    ...shadow,
  },
  appliedOffer: {
    marginBottom: 9,
    padding: 12,
    borderRadius: 20,
    backgroundColor: '#D8EADF',
  },
  appliedOfferTitle: { color: '#08764F', fontSize: 18, textAlign: 'right' },
  appliedOfferExplanation: {
    color: '#667D72',
    fontSize: 14,
    textAlign: 'right',
  },
  moneyRowStrong: { minHeight: 58, borderWidth: 2, borderColor: '#93B4A6' },
  moneyValue: { ...fixedRow, alignItems: 'center', gap: 5 },
  moneyCurrency: { width: 25, height: 25 },
  moneyAmount: { color: '#FF6150', fontSize: 21 },
  moneyAmountStrong: { fontSize: 25 },
  moneyLabel: { color: '#08764F', fontSize: 19 },
  moneyLabelStrong: { fontSize: 22 },
  quoteError: { alignItems: 'center' },
  retry: {
    paddingHorizontal: 22,
    minHeight: 42,
    borderRadius: 20,
    backgroundColor: '#08764F',
    justifyContent: 'center',
  },
  retryText: { color: 'white', fontSize: 16 },
  notice: {
    color: '#9D443D',
    fontSize: 14,
    lineHeight: 20,
    textAlign: 'center',
    marginTop: 8,
  },
  confirm: {
    minHeight: 70,
    marginTop: 16,
    borderRadius: 32,
    backgroundColor: '#FF604F',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  confirmText: { color: 'white', fontSize: 28 },
  disabled: { opacity: 0.43 },
  signInState: { alignItems: 'center', gap: 12 },
  stateText: {
    color: '#7E4942',
    fontSize: 15,
    lineHeight: 21,
    textAlign: 'center',
    padding: 10,
  },
});
