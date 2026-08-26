import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { act, fireEvent, render, waitFor } from '@testing-library/react-native';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { StyleSheet } from 'react-native';
import { router } from 'expo-router';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { catalogAssets } from '@/features/catalog/assets';
import { authAssets } from '@/features/auth/assets';
import { NOTIFICATION_PREFERENCE_KEY } from './notification-preferences';
import { SettingsScreen } from './SettingsScreen';
import { resetSupportDraft } from './support-draft-store';

let mockLocale = 'en';
jest.mock('expo-router', () => ({
  router: { back: jest.fn(), push: jest.fn(), replace: jest.fn() },
  useLocalSearchParams: () => ({ orderId: 'order' }),
}));
jest.mock('@/shared/i18n', () => ({
  getLocale: () => mockLocale,
  setLocale: jest.fn(async () => false),
}));
jest.mock('@/features/catalog/use-catalog', () => ({
  useCatalog: () => ({ data: { items: [{ item: { brandId: 'brand' } }] } }),
}));
jest.mock('expo-document-picker', () => ({
  __esModule: true,
  getDocumentAsync: jest.fn(),
}));
jest.mock('./commerce-api', () => ({
  __esModule: true,
  sendComplaint: jest.fn(),
  logoutCustomer: jest.fn(async () => undefined),
  loadSavedPaymentMethods: jest.fn(),
  makeDefaultPaymentMethod: jest.fn(),
  deleteSavedPaymentMethod: jest.fn(),
}));
jest.mock('@/shared/auth/biometric-login', () => ({
  biometricAvailability: jest.fn(async () => ({
    hardware: false,
    enrolled: false,
    supported: false,
  })),
  loadBiometricEnrollment: jest.fn(async () => null),
  authenticateBiometric: jest.fn(),
  createBiometricEnrollment: jest.fn(),
  saveBiometricEnrollment: jest.fn(),
  clearBiometricEnrollment: jest.fn(),
  biometricPlatform: () => 'ANDROID',
}));
jest.mock('@/shared/auth/session-store', () => ({
  loadSession: jest.fn(async () => null),
}));
jest.mock('@/features/auth/auth-api', () => ({
  authApi: { enrollBiometric: jest.fn(), disableBiometric: jest.fn() },
}));

describe('SettingsScreen complaint flow', () => {
  const sendComplaintMock = () =>
    jest.requireMock<{
      sendComplaint: jest.MockedFunction<
        (...args: unknown[]) => Promise<unknown>
      >;
    }>('./commerce-api').sendComplaint;
  const documentPickerMock = () =>
    jest.requireMock<{
      getDocumentAsync: jest.MockedFunction<() => Promise<unknown>>;
    }>('expo-document-picker').getDocumentAsync;
  const paymentApi = () =>
    jest.requireMock<{
      loadSavedPaymentMethods: jest.MockedFunction<() => Promise<unknown[]>>;
      makeDefaultPaymentMethod: jest.MockedFunction<
        (id: string) => Promise<unknown>
      >;
      deleteSavedPaymentMethod: jest.MockedFunction<
        (id: string) => Promise<void>
      >;
    }>('./commerce-api');
  const renderSettings = (supportInitiallyOpen = false) => {
    const client = new QueryClient({
      defaultOptions: {
        mutations: { retry: false, gcTime: Infinity },
        queries: { retry: false, gcTime: Infinity },
      },
    });
    return render(
      <QueryClientProvider client={client}>
        <SettingsScreen supportInitiallyOpen={supportInitiallyOpen} />
      </QueryClientProvider>,
    );
  };
  beforeEach(async () => {
    act(() => resetSupportDraft());
    await AsyncStorage.clear();
    mockLocale = 'en';
    jest.mocked(router.push).mockClear();
    jest.mocked(router.back).mockClear();
    sendComplaintMock().mockReset().mockResolvedValue({ id: 'complaint-1' });
    documentPickerMock()
      .mockReset()
      .mockResolvedValue({ canceled: true, assets: [] });
    paymentApi().loadSavedPaymentMethods.mockReset().mockResolvedValue([]);
    paymentApi().makeDefaultPaymentMethod.mockReset().mockResolvedValue({});
    paymentApi()
      .deleteSavedPaymentMethod.mockReset()
      .mockResolvedValue(undefined);
  });
  it('opens the cart from the settings header', async () => {
    const screen = renderSettings();
    await act(async () => {
      await Promise.resolve();
    });
    fireEvent.press(screen.getByTestId('settings-cart-button'));
    expect(router.push).toHaveBeenCalledWith('/cart');
  });
  it('orders the English header from return to cart and mirrors the return icon', async () => {
    const screen = renderSettings();
    await act(async () => {
      await Promise.resolve();
    });

    expect(
      StyleSheet.flatten(screen.getByTestId('settings-header').props.style),
    ).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('settings-return-icon').props.style,
      ),
    ).toMatchObject({ transform: [{ scaleX: -1 }] });

    fireEvent.press(screen.getByTestId('settings-return-button'));
    expect(router.back).toHaveBeenCalledTimes(1);
  });
  it('reduces the four English settings-card titles by ten percent', async () => {
    const screen = renderSettings();
    await act(async () => {
      await Promise.resolve();
    });

    [
      'Language',
      'Notifications',
      'Biometric unlock',
      'Saved payment methods',
    ].forEach((title) => {
      expect(
        StyleSheet.flatten(screen.getByText(title).props.style),
      ).toMatchObject({ fontSize: 22.5 });
    });
  });
  it('uses the login fingerprint icon for the biometric card', async () => {
    const screen = renderSettings();
    await act(async () => {
      await Promise.resolve();
    });

    expect(screen.getByTestId('biometric-card-icon').props.source).toBe(
      authAssets.login.fingerprint,
    );
    expect(screen.getByTestId('biometric-card-icon').props.source).not.toBe(
      catalogAssets.settings.language,
    );
  });
  it('uses the complaint artwork and persists the notification switch', async () => {
    const screen = renderSettings();
    expect(screen.getByTestId('complaint-icon').props.source).toBe(
      catalogAssets.complaint,
    );

    const notificationToggle = screen.getByTestId('notification-toggle');
    await waitFor(() =>
      expect(notificationToggle.props.accessibilityState.checked).toBe(true),
    );
    expect(screen.getByTestId('notification-toggle-icon').props.source).toBe(
      catalogAssets.settings.toggleOn,
    );
    expect(
      StyleSheet.flatten(
        screen.getByTestId('notification-toggle-icon').props.style,
      ),
    ).toMatchObject({ transform: [{ scaleX: -1 }] });
    fireEvent.press(notificationToggle);

    await waitFor(() =>
      expect(
        screen.getByTestId('notification-toggle').props.accessibilityState
          .checked,
      ).toBe(false),
    );
    await expect(
      AsyncStorage.getItem(NOTIFICATION_PREFERENCE_KEY),
    ).resolves.toBe('false');
    expect(screen.getByText('Notifications disabled')).toBeTruthy();
    expect(screen.getByTestId('notification-toggle-icon').props.source).toBe(
      catalogAssets.settings.toggleOff,
    );
    expect(
      StyleSheet.flatten(
        screen.getByTestId('notification-toggle-icon').props.style,
      ),
    ).toMatchObject({ transform: [{ scaleX: -1 }] });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('biometric-toggle-icon').props.style,
      ),
    ).toMatchObject({ transform: [{ scaleX: -1 }] });
  });
  it('opens customer support and sends a complete complaint payload', async () => {
    const screen = renderSettings();
    await waitFor(() =>
      expect(screen.getByTestId('payment-methods-empty')).toBeTruthy(),
    );
    fireEvent.press(screen.getByTestId('open-support'));
    fireEvent.changeText(
      screen.getByTestId('complaint-subject'),
      'Late delivery',
    );
    fireEvent.changeText(
      screen.getByTestId('complaint-description'),
      'The order arrived late',
    );
    fireEvent.press(screen.getByTestId('submit-complaint'));
    await waitFor(() =>
      expect(sendComplaintMock()).toHaveBeenCalledWith(
        expect.objectContaining({
          brandId: 'brand',
          orderId: 'order',
          category: 'DELIVERY',
          subject: 'Late delivery',
          description: 'The order arrived late',
        }),
        [],
      ),
    );
  });
  it('renders backend payment methods and supports default and delete actions', async () => {
    paymentApi().loadSavedPaymentMethods.mockResolvedValue([
      {
        id: 'card-1',
        method: 'MADA',
        cardBrand: 'MADA',
        maskedNumber: '•••• 4242',
        expiryMonth: 8,
        expiryYear: 2029,
        defaultMethod: true,
        createdAt: '2026-01-01T00:00:00Z',
      },
      {
        id: 'card-2',
        method: 'CARD',
        cardBrand: 'VISA',
        maskedNumber: '•••• 1111',
        expiryMonth: 2,
        expiryYear: 2030,
        defaultMethod: false,
        createdAt: '2026-01-02T00:00:00Z',
      },
    ]);
    const screen = renderSettings();
    await waitFor(() =>
      expect(screen.getByTestId('payment-method-card-2')).toBeTruthy(),
    );
    expect(screen.getByText('•••• 4242')).toBeTruthy();
    expect(screen.getByText('Expires 08/29')).toBeTruthy();
    fireEvent.press(screen.getByTestId('default-payment-method-card-2'));
    await waitFor(() =>
      expect(paymentApi().makeDefaultPaymentMethod).toHaveBeenCalledWith(
        'card-2',
        expect.anything(),
      ),
    );
    fireEvent.press(screen.getByTestId('delete-payment-method-card-1'));
    await waitFor(() =>
      expect(paymentApi().deleteSavedPaymentMethod).toHaveBeenCalledWith(
        'card-1',
        expect.anything(),
      ),
    );
  });
  it('aligns Arabic payment method details to the right edge of their container', async () => {
    mockLocale = 'ar';
    paymentApi().loadSavedPaymentMethods.mockResolvedValue([
      {
        id: 'card-ar',
        method: 'MADA',
        cardBrand: 'MADA',
        maskedNumber: '•••• 4242',
        expiryMonth: 8,
        expiryYear: 2029,
        defaultMethod: true,
        createdAt: '2026-01-01T00:00:00Z',
      },
    ]);
    const screen = renderSettings();

    await waitFor(() =>
      expect(screen.getByTestId('payment-method-card-ar')).toBeTruthy(),
    );
    expect(
      StyleSheet.flatten(
        screen.getByTestId('payment-method-details-card-ar').props.style,
      ),
    ).toMatchObject({ alignItems: 'flex-end', direction: 'rtl' });
    [
      'payment-method-brand-card-ar',
      'payment-method-number-card-ar',
      'payment-method-expiry-card-ar',
    ].forEach((testID) => {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({
        width: '100%',
        alignSelf: 'stretch',
        textAlign: 'right',
        writingDirection: 'rtl',
      });
    });
  });
  it('aligns Arabic payment panel messages to the right edge', async () => {
    mockLocale = 'ar';
    const screen = renderSettings();
    await waitFor(() =>
      expect(screen.getByTestId('payment-methods-empty')).toBeTruthy(),
    );

    expect(
      StyleSheet.flatten(
        screen.getByTestId('payment-methods-empty').props.style,
      ),
    ).toMatchObject({
      maxWidth: '100%',
      alignSelf: 'flex-start',
      textAlign: 'right',
      writingDirection: 'rtl',
      fontSize: 20.8,
      lineHeight: 29.9,
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('payment-methods-safety').props.style,
      ),
    ).toMatchObject({
      maxWidth: '100%',
      alignSelf: 'flex-start',
      textAlign: 'right',
      writingDirection: 'rtl',
      fontSize: 15.6,
      lineHeight: 23.4,
    });
  });
  it('uses RTL direction and mirrored content rows in Arabic', () => {
    mockLocale = 'ar';
    const screen = renderSettings(true);
    expect(
      StyleSheet.flatten(screen.getByTestId('settings-root').props.style),
    ).toMatchObject({ direction: 'rtl' });
    expect(
      StyleSheet.flatten(
        screen.getAllByTestId('setting-section-heading')[0]?.props.style,
      ),
    ).toMatchObject({ flexDirection: 'row-reverse' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('settings-utility-panel').props.style,
      ),
    ).toMatchObject({ flexDirection: 'row-reverse' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('support-modal-card').props.contentContainerStyle,
      ),
    ).toMatchObject({ direction: 'rtl' });
    expect(
      StyleSheet.flatten(
        screen.getByText('يتطلب جهازًا ببصمة مسجّلة').props.style,
      ),
    ).toMatchObject({
      fontSize: 18.2,
      textAlign: 'right',
      writingDirection: 'rtl',
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('biometric-toggle-visual').props.style,
      ),
    ).toMatchObject({ elevation: 5, shadowOpacity: 0.3 });
    expect(
      StyleSheet.flatten(screen.getByTestId('biometric-toggle').props.style),
    ).toMatchObject({
      minHeight: 72,
      paddingHorizontal: 12,
      borderRadius: 25,
      backgroundColor: '#EAF2ED',
      flexDirection: 'row-reverse',
      elevation: 7,
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('notification-toggle-icon').props.style,
      ),
    ).not.toHaveProperty('transform');
    expect(
      StyleSheet.flatten(
        screen.getByTestId('biometric-toggle-icon').props.style,
      ),
    ).not.toHaveProperty('transform');
  });
  it('gives both settings switches a visible elevated surface', () => {
    const screen = renderSettings();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('notification-toggle-visual').props.style,
      ),
    ).toMatchObject({
      width: 63,
      height: 28,
      elevation: 5,
      shadowOpacity: 0.3,
      borderRadius: 14,
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('biometric-toggle-visual').props.style,
      ),
    ).toMatchObject({
      width: 63,
      height: 28,
      elevation: 5,
      shadowOpacity: 0.3,
      borderRadius: 14,
    });
  });
  it('opens an explicit problem list and selects one category', () => {
    const screen = renderSettings(true);
    fireEvent.press(screen.getByTestId('complaint-category'));
    expect(screen.getByTestId('complaint-category-list')).toBeTruthy();
    fireEvent.press(screen.getByTestId('complaint-category-PAYMENT'));
    expect(screen.queryByTestId('complaint-category-list')).toBeNull();
    expect(screen.getByText('Category: Payment')).toBeTruthy();
  });
  it('reverses every affected English support-form row while keeping English LTR', async () => {
    documentPickerMock().mockResolvedValue({
      canceled: false,
      assets: [
        {
          uri: 'file:///layout-proof.pdf',
          name: 'layout-proof.pdf',
          mimeType: 'application/pdf',
          size: 2048,
        },
      ],
    });
    const screen = renderSettings(true);

    [
      'complaint-category',
      'pick-complaint-attachments',
      'submit-complaint',
    ].forEach((testID) => {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({
        direction: 'ltr',
        flexDirection: 'row-reverse',
      });
    });

    fireEvent.press(screen.getByTestId('complaint-category'));
    expect(
      StyleSheet.flatten(
        screen.getByTestId('complaint-category-DELIVERY').props.style,
      ),
    ).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });

    fireEvent.press(screen.getByTestId('pick-complaint-attachments'));
    await waitFor(() =>
      expect(screen.getByTestId('complaint-attachment-0')).toBeTruthy(),
    );
    expect(
      StyleSheet.flatten(
        screen.getByTestId('complaint-attachment-0').props.style,
      ),
    ).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('complaint-subject').props.style),
    ).toMatchObject({ textAlign: 'left' });
    expect(
      StyleSheet.flatten(screen.getByTestId('support-send-icon').props.style),
    ).toMatchObject({
      width: 47,
      height: 47,
      transform: [{ scaleX: -1 }],
    });
  });
  it('keeps every Arabic support-form row in its existing physical order', () => {
    mockLocale = 'ar';
    const screen = renderSettings(true);

    [
      'complaint-category',
      'pick-complaint-attachments',
      'submit-complaint',
    ].forEach((testID) => {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({
        direction: 'ltr',
        flexDirection: 'row-reverse',
      });
    });

    fireEvent.press(screen.getByTestId('complaint-category'));
    expect(
      StyleSheet.flatten(
        screen.getByTestId('complaint-category-DELIVERY').props.style,
      ),
    ).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row-reverse',
    });
    expect(screen.getByText('إرسال رسالة')).toBeTruthy();
    expect(
      StyleSheet.flatten(screen.getByTestId('support-send-icon').props.style),
    ).toMatchObject({ width: 47, height: 47 });
    expect(
      StyleSheet.flatten(screen.getByTestId('support-send-icon').props.style)
        .transform,
    ).toBeUndefined();
    expect(
      StyleSheet.flatten(screen.getByTestId('complaint-subject').props.style),
    ).toMatchObject({ textAlign: 'right' });
  });
  it('keeps the support card open while idle and closes only explicitly', () => {
    jest.useFakeTimers();
    const screen = renderSettings(true);
    act(() => jest.advanceTimersByTime(15_000));
    expect(screen.getByTestId('support-modal-card')).toBeTruthy();
    fireEvent.press(screen.getByLabelText('Close'));
    expect(screen.queryByTestId('support-modal-card')).toBeNull();
    jest.useRealTimers();
  });
  it('closes from the backdrop and restores the complete session draft', async () => {
    documentPickerMock().mockResolvedValue({
      canceled: false,
      assets: [
        {
          uri: 'file:///draft.pdf',
          name: 'draft.pdf',
          mimeType: 'application/pdf',
          size: 2048,
        },
      ],
    });
    const screen = renderSettings(true);
    fireEvent.press(screen.getByTestId('complaint-category'));
    fireEvent.press(screen.getByTestId('complaint-category-PAYMENT'));
    fireEvent.changeText(
      screen.getByTestId('complaint-subject'),
      'Cached subject',
    );
    fireEvent.changeText(
      screen.getByTestId('complaint-description'),
      'Cached description',
    );
    fireEvent.press(screen.getByTestId('pick-complaint-attachments'));
    await waitFor(() => expect(screen.getByText('draft.pdf')).toBeTruthy());

    fireEvent.press(screen.getByTestId('support-modal-backdrop'));
    expect(screen.queryByTestId('support-modal-card')).toBeNull();
    fireEvent.press(screen.getByTestId('open-support'));

    expect(screen.getByTestId('complaint-subject').props.value).toBe(
      'Cached subject',
    );
    expect(screen.getByTestId('complaint-description').props.value).toBe(
      'Cached description',
    );
    expect(screen.getByText('Category: Payment')).toBeTruthy();
    expect(screen.getByText('draft.pdf')).toBeTruthy();
  });
  it('renders a centered font-independent category arrow', () => {
    const screen = renderSettings(true);
    expect(
      StyleSheet.flatten(
        screen.getByTestId('complaint-category-arrow').props.style,
      ),
    ).toMatchObject({
      width: 34,
      height: 34,
      borderRadius: 17,
      alignItems: 'center',
      justifyContent: 'center',
    });
  });
  it('picks, reviews, removes, and submits complaint attachments', async () => {
    documentPickerMock().mockResolvedValue({
      canceled: false,
      assets: [
        {
          uri: 'file:///receipt.pdf',
          name: 'receipt.pdf',
          mimeType: 'application/pdf',
          size: 2048,
        },
        {
          uri: 'file:///meal.jpg',
          name: 'meal.jpg',
          mimeType: 'image/jpeg',
          size: 4096,
        },
      ],
    });
    const screen = renderSettings(true);
    fireEvent.press(screen.getByTestId('pick-complaint-attachments'));
    await waitFor(() => expect(screen.getByText('receipt.pdf')).toBeTruthy());
    fireEvent.press(screen.getByTestId('remove-complaint-attachment-1'));
    expect(screen.queryByText('meal.jpg')).toBeNull();
    fireEvent.changeText(
      screen.getByTestId('complaint-subject'),
      'Missing item',
    );
    fireEvent.changeText(
      screen.getByTestId('complaint-description'),
      'The drink was missing',
    );
    fireEvent.press(screen.getByTestId('submit-complaint'));
    await waitFor(() =>
      expect(sendComplaintMock()).toHaveBeenCalledWith(
        expect.objectContaining({ subject: 'Missing item' }),
        [
          {
            uri: 'file:///receipt.pdf',
            name: 'receipt.pdf',
            mimeType: 'application/pdf',
            size: 2048,
          },
        ],
      ),
    );
    await waitFor(() =>
      expect(screen.getByText('Message sent successfully')).toBeTruthy(),
    );
    expect(screen.queryByText('receipt.pdf')).toBeNull();
  });
  it('rejects oversized selections before submission', async () => {
    documentPickerMock().mockResolvedValue({
      canceled: false,
      assets: [
        {
          uri: 'file:///huge.pdf',
          name: 'huge.pdf',
          mimeType: 'application/pdf',
          size: 10 * 1024 * 1024 + 1,
        },
      ],
    });
    const screen = renderSettings(true);
    fireEvent.press(screen.getByTestId('pick-complaint-attachments'));
    await waitFor(() =>
      expect(
        screen.getByText('Each file must be 10 MB or smaller.'),
      ).toBeTruthy(),
    );
    expect(screen.queryByText('huge.pdf')).toBeNull();
  });
  it('keeps complaint content when upload or sending fails', async () => {
    sendComplaintMock().mockRejectedValue(new Error('scan rejected'));
    const screen = renderSettings(true);
    fireEvent.changeText(
      screen.getByTestId('complaint-subject'),
      'Damaged order',
    );
    fireEvent.changeText(
      screen.getByTestId('complaint-description'),
      'The package was damaged',
    );
    fireEvent.press(screen.getByTestId('submit-complaint'));
    await waitFor(() =>
      expect(
        screen.getByText(
          'The message or an attachment could not be sent. Please try again.',
        ),
      ).toBeTruthy(),
    );
    expect(screen.getByTestId('complaint-subject').props.value).toBe(
      'Damaged order',
    );
    expect(screen.getByTestId('complaint-description').props.value).toBe(
      'The package was damaged',
    );
  });
});
