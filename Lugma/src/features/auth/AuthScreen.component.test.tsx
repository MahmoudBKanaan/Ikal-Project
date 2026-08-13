import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render, waitFor } from '@testing-library/react-native';
import { Alert, StyleSheet } from 'react-native';
import { router } from 'expo-router';
import { ApiError, type ApiErrorCode } from '@/shared/api/errors';
import { authApi } from './auth-api';
import { passwordManager } from '@/shared/auth/password-manager';
import { AuthScreen } from './AuthScreen';

jest.mock('expo-router', () => ({ router: { replace: jest.fn(), push: jest.fn() } }));
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'ar' }));
jest.mock('./auth-api', () => ({ authApi: {
  register: jest.fn(), login: jest.fn(), requestWhatsAppOtp: jest.fn(), verifyWhatsAppOtp: jest.fn(),
} }));
jest.mock('@/shared/auth/password-manager', () => ({ passwordManager: {
  isNativePickerAvailable: true,
  save: jest.fn(),
  get: jest.fn(),
} }));

const mockedApi = authApi as jest.Mocked<typeof authApi>;
const mockedPasswordManager = passwordManager as jest.Mocked<typeof passwordManager>;
const mockReplace = router.replace as jest.Mock;

function renderedTestIds(node: unknown): string[] {
  if (!node || typeof node !== 'object') return [];
  const rendered = node as { props?: { testID?: string }; children?: unknown[] };
  return [
    ...(rendered.props?.testID ? [rendered.props.testID] : []),
    ...(rendered.children ?? []).flatMap(renderedTestIds),
  ];
}

describe('AuthScreen', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    jest.spyOn(Alert, 'alert').mockImplementation(() => undefined);
    mockedPasswordManager.save.mockResolvedValue('saved');
    mockedPasswordManager.get.mockResolvedValue(null);
  });

  it('validates consent, registers, signs in automatically, and continues to location', async () => {
    mockedApi.register.mockResolvedValue({ userId: 'u', customerId: 'c', userType: 'CUSTOMER', customerStatus: 'ACTIVE', emailVerificationRequired: false });
    mockedApi.login.mockResolvedValue({ userId: 'u', customerId: 'c', ikalCompanyId: 'i', passwordResetRequired: false });
    const screen = render(<AuthScreen />);
    expect(screen.getByTestId('register-name-placeholder').props.children).toBe('أكتب إسمك الكريم');
    fireEvent(screen.getByTestId('register-name'), 'focus');
    fireEvent(screen.getByTestId('register-name'), 'blur');
    expect(screen.getByTestId('register-name-placeholder')).toBeTruthy();
    expect(StyleSheet.flatten(screen.getByTestId('social-google').props.style)).toMatchObject({ width: 'auto', flex: 1, aspectRatio: 1.52 });
    expect(StyleSheet.flatten(screen.getByTestId('social-apple').props.style)).toMatchObject({ width: 'auto', flex: 1, aspectRatio: 1.52 });
    expect(StyleSheet.flatten(screen.getByTestId('social-buttons-row').props.style)).toMatchObject({ width: '96.2%', gap: 11.2 });
    expect(StyleSheet.flatten(screen.getByTestId('guest-button').props.style)).toMatchObject({ direction: 'ltr', flexDirection: 'row', minHeight: 82, width: '76.96%', maxWidth: '76.96%', borderRadius: 29, paddingHorizontal: 18 });
    expect(screen.getByTestId('guest-button-icon')).toBeTruthy();
    expect(StyleSheet.flatten(screen.getByTestId('service-agreement-text').props.style)).toMatchObject({ fontSize: 16.038, lineHeight: 21.87 });
    expect(screen.queryByTestId('service-agreement-marquee')).toBeNull();
    expect(StyleSheet.flatten(screen.getByTestId('service-agreement-terms-0').props.style)).toMatchObject({ color: '#F28C28' });
    expect(StyleSheet.flatten(screen.getByTestId('service-agreement-privacy-0').props.style)).toMatchObject({ color: '#F28C28' });
    fireEvent.press(screen.getByTestId('service-agreement-terms-0'));
    expect(router.push).toHaveBeenCalledWith({ pathname: '/legal', params: { type: 'TERMS_AND_CONDITIONS' } });
    fireEvent.press(screen.getByTestId('service-agreement-privacy-0'));
    expect(router.push).toHaveBeenCalledWith({ pathname: '/legal', params: { type: 'PRIVACY_POLICY' } });
    expect(StyleSheet.flatten(screen.getByTestId('register-phone-icon').props.style)).toMatchObject({ width: 47, height: 47, transform: [{ scale: 0.9 }] });
    expect(StyleSheet.flatten(screen.getByTestId('register-email-icon').props.style)).toMatchObject({ width: 47, height: 47, transform: [{ scale: 0.9 }] });
    fireEvent.changeText(screen.getByTestId('register-name'), 'عميل لقمة');
    expect(screen.queryByTestId('register-name-placeholder')).toBeNull();
    fireEvent.changeText(screen.getByTestId('register-phone'), '0551234567');
    fireEvent.changeText(screen.getByTestId('register-email'), 'customer@example.test');
    fireEvent.changeText(screen.getByTestId('register-password'), 'safe-password-123');
    fireEvent.press(screen.getByTestId('register-submit'));
    const registrationStatus = screen.getByTestId('register-status');
    expect(registrationStatus.props.children).toBe('يجب الموافقة على الشروط وسياسة الخصوصية.');
    expect(registrationStatus.props.accessibilityRole).toBe('alert');
    const registrationOrder = renderedTestIds(screen.toJSON());
    expect(registrationOrder.indexOf('register-status')).toBe(registrationOrder.indexOf('register-submit') + 1);
    fireEvent.press(screen.getByTestId('register-consent'));
    fireEvent.press(screen.getByTestId('register-submit'));
    await waitFor(() => expect(mockedApi.register).toHaveBeenCalledWith({ displayName: 'عميل لقمة', phone: '+966551234567', email: 'customer@example.test', password: 'safe-password-123', consentAccepted: true }));
    await waitFor(() => expect(mockedApi.login).toHaveBeenCalledWith('customer@example.test', 'safe-password-123'));
    expect(mockedPasswordManager.save).toHaveBeenCalledWith('customer@example.test', 'safe-password-123');
    expect(router.replace).toHaveBeenCalledWith('/location');
    expect(screen.getByTestId('auth-tab-register').props.accessibilityState).toEqual({ selected: true });
  });

  it('does not attempt automatic login while backend email verification is required', async () => {
    mockedApi.register.mockResolvedValue({ userId: 'u', customerId: 'c', userType: 'CUSTOMER', customerStatus: 'PENDING', emailVerificationRequired: true });
    const screen = render(<AuthScreen />);
    fireEvent.changeText(screen.getByTestId('register-name'), 'عميل لقمة');
    fireEvent.changeText(screen.getByTestId('register-phone'), '0551234567');
    fireEvent.changeText(screen.getByTestId('register-email'), 'customer@example.test');
    fireEvent.changeText(screen.getByTestId('register-password'), 'safe-password-123');
    fireEvent.press(screen.getByTestId('register-consent'));
    fireEvent.press(screen.getByTestId('register-submit'));

    await waitFor(() => expect(mockedApi.register).toHaveBeenCalled());
    expect(mockedApi.login).not.toHaveBeenCalled();
    expect(router.replace).not.toHaveBeenCalled();
    expect(screen.getByTestId('register-status').props.children).toBe('تم إنشاء الحساب. تحقق من بريدك الإلكتروني قبل تسجيل الدخول.');
  });

  it.each([
    ['displayName', 'register-name', 'اسم المستخدم مستخدم في حساب آخر. اختر اسم مستخدم آخر.'],
    ['email', 'register-email', 'البريد الإلكتروني مستخدم في حساب آخر. اختر بريداً إلكترونياً آخر.'],
    ['phone', 'register-phone', 'رقم الجوال مستخدم في حساب آخر. اختر رقم جوال آخر.'],
  ])('shows and marks the specific duplicate %s field', async (field, testId, message) => {
    mockedApi.register.mockRejectedValue(new ApiError(
      'VALIDATION', message, 422, undefined, undefined, 'business.rule_violation',
      [{ field, code: 'AlreadyUsed', message }],
    ));
    const screen = render(<AuthScreen />);
    fireEvent.changeText(screen.getByTestId('register-name'), 'عميل لقمة');
    fireEvent.changeText(screen.getByTestId('register-phone'), '0551234567');
    fireEvent.changeText(screen.getByTestId('register-email'), 'customer@example.test');
    fireEvent.changeText(screen.getByTestId('register-password'), 'safe-password-123');
    fireEvent.press(screen.getByTestId('register-consent'));
    fireEvent.press(screen.getByTestId('register-submit'));

    await waitFor(() => expect(screen.getByTestId('register-status').props.children).toBe(message));
    expect(screen.getByTestId(`${testId}-field`).props.accessibilityLabel).toBe('invalid');
    expect(mockedApi.login).not.toHaveBeenCalled();
  });

  it('submits email/password login and opens home only after backend success', async () => {
    mockedApi.login.mockResolvedValue({ userId: 'u', customerId: 'c', ikalCompanyId: 'i', passwordResetRequired: false });
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));
    expect(StyleSheet.flatten(screen.getByTestId('login-identifier-field').props.style)).toMatchObject({ direction: 'ltr', flexDirection: 'row' });
    expect(screen.getByTestId('login-identifier-field').props.children[0].props.testID).toBe('login-identifier-icon');
    expect(StyleSheet.flatten(screen.getByTestId('login-identifier').props.style)).toMatchObject({ textAlign: 'right', writingDirection: 'rtl' });
    fireEvent.changeText(screen.getByTestId('login-identifier'), 'customer@example.test');
    fireEvent.changeText(screen.getByTestId('login-password'), 'safe-password-123');
    fireEvent.press(screen.getByTestId('login-submit'));
    expect(mockReplace).not.toHaveBeenCalled();
    await waitFor(() => expect(mockedApi.login).toHaveBeenCalledWith('customer@example.test', 'safe-password-123'));
    expect(mockedPasswordManager.save).toHaveBeenCalledWith('customer@example.test', 'safe-password-123');
    expect(mockReplace).toHaveBeenCalledWith('/location');
  });

  it('places a login error immediately beneath the primary sign-in button', () => {
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));
    fireEvent.press(screen.getByTestId('login-submit'));

    const status = screen.getByTestId('login-status');
    const order = renderedTestIds(screen.toJSON());
    expect(status.props.accessibilityRole).toBe('alert');
    expect(order.indexOf('login-status')).toBe(order.indexOf('login-submit') + 1);
  });

  it.each([
    ['security.customer_login.email_not_registered', 'لا يوجد حساب مسجل بهذا البريد الإلكتروني.'],
    ['security.customer_login.username_not_registered', 'لا يوجد حساب مسجل باسم المستخدم هذا.'],
    ['security.customer_login.mobile_not_registered', 'لا يوجد حساب مسجل برقم الجوال هذا.'],
    ['security.customer_login.wrong_password', 'كلمة المرور غير صحيحة.'],
    ['BACKEND_UNAVAILABLE', 'تعذر الاتصال بالخادم. تحقق من تشغيل الخادم واتصالك ثم حاول مرة أخرى.'],
  ])('shows the specific login error for %s', async (code, expectedMessage) => {
    mockedApi.login.mockRejectedValueOnce(new ApiError(code as ApiErrorCode, 'backend message'));
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));
    fireEvent.changeText(screen.getByTestId('login-identifier'), 'missing@example.test');
    fireEvent.changeText(screen.getByTestId('login-password'), 'wrong-password');
    fireEvent.press(screen.getByTestId('login-submit'));

    await waitFor(() => expect(screen.getByTestId('login-status').props.children).toBe(expectedMessage));
    expect(mockReplace).not.toHaveBeenCalled();
  });

  it('marks login fields for system autofill and can load a saved credential', async () => {
    mockedPasswordManager.get.mockResolvedValue({ identifier: 'saved@example.test', password: 'saved-password' });
    mockedApi.login.mockResolvedValue({ userId: 'u', customerId: 'c', ikalCompanyId: 'i', passwordResetRequired: false });
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));

    expect(screen.getByTestId('login-identifier').props).toMatchObject({
      autoComplete: 'username', textContentType: 'username', importantForAutofill: 'yes',
    });
    expect(screen.getByTestId('login-password').props).toMatchObject({
      autoComplete: 'current-password', textContentType: 'password', importantForAutofill: 'yes',
    });
    expect(screen.getByTestId('login-otp').props).toMatchObject({
      autoComplete: 'off', textContentType: 'none', importantForAutofill: 'no',
    });

    fireEvent.press(screen.getByTestId('login-saved-account'));
    await waitFor(() => expect(mockedPasswordManager.get).toHaveBeenCalled());
    expect(screen.getByTestId('login-identifier').props.value).toBe('saved@example.test');
    expect(screen.getByTestId('login-password').props.value).toBe('saved-password');
    fireEvent.press(screen.getByTestId('login-submit'));
    await waitFor(() => expect(mockedApi.login).toHaveBeenCalledWith('saved@example.test', 'saved-password'));
  });

  it.each([
    ['display name', 'عميل لقمة', 'عميل لقمة'],
    ['Saudi mobile', '0551234567', '+966551234567'],
  ])('submits %s and password through customer login', async (_label, entered, expected) => {
    mockedApi.login.mockResolvedValue({ userId: 'u', customerId: 'c', ikalCompanyId: 'i', passwordResetRequired: false });
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));
    fireEvent.changeText(screen.getByTestId('login-identifier'), entered);
    fireEvent.changeText(screen.getByTestId('login-password'), 'safe-password-123');
    fireEvent.press(screen.getByTestId('login-submit'));

    await waitFor(() => expect(mockedApi.login).toHaveBeenCalledWith(expected, 'safe-password-123'));
    expect(mockReplace).toHaveBeenCalledWith('/location');
  });

  it('shows a coming-soon window for WhatsApp, Google, and Apple login', () => {
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));

    fireEvent.press(screen.getByTestId('login-send-otp'));
    fireEvent.press(screen.getByTestId('social-google'));
    fireEvent.press(screen.getByTestId('social-apple'));

    expect(Alert.alert).toHaveBeenCalledTimes(3);
    expect(Alert.alert).toHaveBeenCalledWith(
      'قريباً',
      'هذه الخاصية غير مطبقة حالياً. ستكون متاحة قريباً.',
    );
    expect(mockedApi.requestWhatsAppOtp).not.toHaveBeenCalled();
    expect(mockedApi.verifyWhatsAppOtp).not.toHaveBeenCalled();
  });
});
