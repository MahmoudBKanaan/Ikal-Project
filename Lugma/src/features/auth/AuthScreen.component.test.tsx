import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render, waitFor } from '@testing-library/react-native';
import { StyleSheet } from 'react-native';
import { router } from 'expo-router';
import { authApi } from './auth-api';
import { AuthScreen } from './AuthScreen';

jest.mock('expo-router', () => ({ router: { replace: jest.fn(), push: jest.fn() } }));
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'ar' }));
jest.mock('./auth-api', () => ({ authApi: {
  register: jest.fn(), login: jest.fn(), requestWhatsAppOtp: jest.fn(), verifyWhatsAppOtp: jest.fn(),
} }));

const mockedApi = authApi as jest.Mocked<typeof authApi>;
const mockReplace = router.replace as jest.Mock;

describe('AuthScreen', () => {
  beforeEach(() => { jest.clearAllMocks(); });

  it('validates consent and submits a backend registration', async () => {
    mockedApi.register.mockResolvedValue({ userId: 'u', customerId: 'c', userType: 'CUSTOMER', customerStatus: 'ACTIVE', emailVerificationRequired: true });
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
    expect(screen.getByText('يجب الموافقة على الشروط وسياسة الخصوصية.')).toBeTruthy();
    fireEvent.press(screen.getByTestId('register-consent'));
    fireEvent.press(screen.getByTestId('register-submit'));
    await waitFor(() => expect(mockedApi.register).toHaveBeenCalledWith({ displayName: 'عميل لقمة', phone: '+966551234567', email: 'customer@example.test', password: 'safe-password-123' }));
    expect(screen.getByTestId('auth-tab-login').props.accessibilityState).toEqual({ selected: true });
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
    expect(mockReplace).toHaveBeenCalledWith('/location');
  });

  it('requests and verifies a WhatsApp OTP for a Saudi mobile login', async () => {
    mockedApi.requestWhatsAppOtp.mockResolvedValue({ verificationId: 'verification', expiresAt: '2026-01-01T00:00:00Z' });
    mockedApi.verifyWhatsAppOtp.mockResolvedValue({ userId: 'u', customerId: 'c', ikalCompanyId: 'i', passwordResetRequired: false });
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));
    fireEvent.changeText(screen.getByTestId('login-identifier'), '0551234567');
    fireEvent.press(screen.getByTestId('login-send-otp'));
    await waitFor(() => expect(mockedApi.requestWhatsAppOtp).toHaveBeenCalledWith('+966551234567'));
    fireEvent.changeText(screen.getByTestId('login-otp'), '123456');
    fireEvent.press(screen.getByTestId('login-submit'));
    await waitFor(() => expect(mockedApi.verifyWhatsAppOtp).toHaveBeenCalledWith('verification', '123456'));
    expect(mockReplace).toHaveBeenCalledWith('/location');
  });
});
