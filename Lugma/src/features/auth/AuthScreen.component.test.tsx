import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render, waitFor } from '@testing-library/react-native';
import { StyleSheet } from 'react-native';
import { router } from 'expo-router';
import { ApiError, type ApiErrorCode } from '@/shared/api/errors';
import { authApi } from './auth-api';
import {
  authenticateBiometric,
  loadBiometricEnrollment,
} from '@/shared/auth/biometric-login';
import { passwordManager } from '@/shared/auth/password-manager';
import { resolveAuthenticatedDestination } from '@/features/catalog/authenticated-destination';
import { AuthScreen } from './AuthScreen';

let mockLocale: 'ar' | 'en' = 'ar';
let mockAuthMode: string | undefined = 'register';

jest.mock('expo-router', () => ({
  router: { replace: jest.fn(), push: jest.fn() },
  useLocalSearchParams: () => ({ mode: mockAuthMode }),
}));
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
jest.mock('./auth-api', () => ({
  authApi: {
    register: jest.fn(),
    login: jest.fn(),
    requestWhatsAppOtp: jest.fn(),
    verifyWhatsAppOtp: jest.fn(),
    requestBiometricChallenge: jest.fn(),
    biometricLogin: jest.fn(),
  },
}));
jest.mock('@/shared/auth/biometric-login', () => ({
  loadBiometricEnrollment: jest.fn(async () => null),
  authenticateBiometric: jest.fn(async () => false),
}));
jest.mock('@/shared/auth/password-manager', () => ({
  passwordManager: {
    isNativePickerAvailable: true,
    save: jest.fn(),
    load: jest.fn(),
    get: jest.fn(),
  },
}));
jest.mock('@/features/catalog/authenticated-destination', () => ({
  resolveAuthenticatedDestination: jest.fn(),
}));

const mockedApi = authApi as jest.Mocked<typeof authApi>;
const mockedPasswordManager = passwordManager as jest.Mocked<
  typeof passwordManager
>;
const mockedLoadEnrollment = loadBiometricEnrollment as jest.MockedFunction<
  typeof loadBiometricEnrollment
>;
const mockedAuthenticate = authenticateBiometric as jest.MockedFunction<
  typeof authenticateBiometric
>;
const mockReplace = router.replace as jest.Mock;
const mockResolveAuthenticatedDestination =
  resolveAuthenticatedDestination as jest.MockedFunction<
    typeof resolveAuthenticatedDestination
  >;

function renderedTestIds(node: unknown): string[] {
  if (!node || typeof node !== 'object') return [];
  const rendered = node as {
    props?: { testID?: string };
    children?: unknown[];
  };
  return [
    ...(rendered.props?.testID ? [rendered.props.testID] : []),
    ...(rendered.children ?? []).flatMap(renderedTestIds),
  ];
}

describe('AuthScreen', () => {
  beforeEach(() => {
    mockLocale = 'ar';
    mockAuthMode = 'register';
    jest.clearAllMocks();
    mockedPasswordManager.save.mockResolvedValue('saved');
    mockedPasswordManager.load.mockResolvedValue(null);
    mockedPasswordManager.get.mockResolvedValue(null);
    mockedLoadEnrollment.mockResolvedValue(null);
    mockedAuthenticate.mockResolvedValue(false);
    mockResolveAuthenticatedDestination.mockResolvedValue('/location');
  });

  it('defaults a later logged-out launch to sign-in', () => {
    mockAuthMode = undefined;
    const screen = render(<AuthScreen />);

    expect(screen.getByTestId('auth-tab-login').props.accessibilityState).toEqual({
      selected: true,
    });
    expect(screen.getByTestId('login-identifier')).toBeTruthy();
    expect(screen.queryByTestId('register-name')).toBeNull();
  });

  it('reduces only the English authentication tab labels by twenty percent', () => {
    mockLocale = 'en';
    const english = render(<AuthScreen />);
    expect(
      StyleSheet.flatten(english.getByText('Sign in').props.style),
    ).toMatchObject({ fontSize: 20 });
    expect(
      StyleSheet.flatten(english.getByText('New account').props.style),
    ).toMatchObject({ fontSize: 20 });
    english.unmount();

    mockLocale = 'ar';
    const arabic = render(<AuthScreen />);
    expect(
      StyleSheet.flatten(arabic.getByText('تسجيل الدخول').props.style),
    ).toMatchObject({ fontSize: 25 });
    expect(
      StyleSheet.flatten(arabic.getByText('حساب جديد').props.style),
    ).toMatchObject({ fontSize: 25 });
  });

  it('puts English registration and login text on the left and icons on the right', () => {
    mockLocale = 'en';
    const screen = render(<AuthScreen />);

    const registrationChildren = screen.getByTestId('register-name-field').props
      .children;
    expect(registrationChildren[0].props.testID).toBe('register-name');
    expect(registrationChildren.at(-1).props.testID).toBe('register-name-icon');
    expect(
      StyleSheet.flatten(screen.getByTestId('register-name').props.style),
    ).toMatchObject({ textAlign: 'left', writingDirection: 'ltr' });

    fireEvent.press(screen.getByTestId('auth-tab-login'));
    const loginChildren = screen.getByTestId('login-identifier-field').props
      .children;
    expect(loginChildren[0].props.testID).toBe('login-identifier');
    expect(loginChildren.at(-1).props.testID).toBe('login-identifier-icon');
    expect(
      StyleSheet.flatten(screen.getByTestId('login-identifier').props.style),
    ).toMatchObject({ textAlign: 'left', writingDirection: 'ltr' });
  });

  it('enlarges English auth placeholders without changing entered values', () => {
    mockLocale = 'en';
    const screen = render(<AuthScreen />);

    expect(
      StyleSheet.flatten(screen.getByTestId('register-name').props.style),
    ).toMatchObject({ fontSize: 12.35 });

    fireEvent.changeText(screen.getByTestId('register-name'), 'Test User');
    expect(
      StyleSheet.flatten(screen.getByTestId('register-name').props.style),
    ).toMatchObject({ fontSize: 19 });

    fireEvent.press(screen.getByTestId('auth-tab-login'));
    expect(
      StyleSheet.flatten(screen.getByTestId('login-identifier').props.style),
    ).toMatchObject({ fontSize: 12.35 });
  });

  it('reduces only the English registration mobile and email icons by twenty percent', () => {
    mockLocale = 'en';
    const screen = render(<AuthScreen />);

    expect(
      StyleSheet.flatten(screen.getByTestId('register-phone-icon').props.style),
    ).toMatchObject({ width: 47, height: 47, transform: [{ scale: 0.8 }] });
    expect(
      StyleSheet.flatten(screen.getByTestId('register-email-icon').props.style),
    ).toMatchObject({ width: 47, height: 47, transform: [{ scale: 0.8 }] });
    expect(
      StyleSheet.flatten(screen.getByTestId('register-name-icon').props.style)
        .transform,
    ).toBeUndefined();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('register-password-icon').props.style,
      ).transform,
    ).toBeUndefined();
  });

  it('uses the concise English registration mobile placeholder', () => {
    mockLocale = 'en';
    const screen = render(<AuthScreen />);

    expect(screen.getByTestId('register-phone').props.placeholder).toBe(
      'Mobile number',
    );
  });

  it('uses the concise English sign-in identity placeholder', () => {
    mockLocale = 'en';
    const screen = render(<AuthScreen />);

    fireEvent.press(screen.getByTestId('auth-tab-login'));
    expect(screen.getByTestId('login-identifier').props.placeholder).toBe(
      'Name, email, or mobile?',
    );
  });

  it('uses smaller English consent copy with working orange legal links', () => {
    mockLocale = 'en';
    const screen = render(<AuthScreen />);

    expect(
      StyleSheet.flatten(
        screen.getByTestId('service-agreement-text').props.style,
      ),
    ).toMatchObject({
      flexShrink: 1,
      fontSize: 9.72,
      lineHeight: 14.4,
      textAlign: 'left',
      writingDirection: 'ltr',
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('register-consent').props.style),
    ).toMatchObject({
      flexDirection: 'row',
      gap: 5,
      justifyContent: 'flex-start',
    });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('register-consent-control').props.style,
      ),
    ).toMatchObject({ width: 24, height: 24, borderRadius: 6.4 });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('register-consent-checkmark').props.style,
      ),
    ).toMatchObject({ fontSize: 15.2 });
    for (const testID of [
      'service-agreement-terms-0',
      'service-agreement-privacy-0',
    ]) {
      expect(
        StyleSheet.flatten(screen.getByTestId(testID).props.style),
      ).toMatchObject({ color: '#F28C28' });
    }

    fireEvent.press(screen.getByTestId('service-agreement-terms-0'));
    expect(router.push).toHaveBeenLastCalledWith({
      pathname: '/legal',
      params: { type: 'TERMS_AND_CONDITIONS' },
    });
    expect(
      screen.getByTestId('register-consent').props.accessibilityState.checked,
    ).toBe(false);

    fireEvent.press(screen.getByTestId('service-agreement-privacy-0'));
    expect(router.push).toHaveBeenLastCalledWith({
      pathname: '/legal',
      params: { type: 'PRIVACY_POLICY' },
    });
    expect(
      screen.getByTestId('register-consent').props.accessibilityState.checked,
    ).toBe(false);
  });

  it('places only the Arabic registration consent control on the right', () => {
    mockLocale = 'ar';
    const screen = render(<AuthScreen />);

    expect(
      StyleSheet.flatten(screen.getByTestId('register-consent').props.style),
    ).toMatchObject({ flexDirection: 'row-reverse', gap: 6 });
  });

  it('uses a smaller left-label and right-icon guest button in both English auth modes', () => {
    mockLocale = 'en';
    const screen = render(<AuthScreen />);

    const expectEnglishGuestButton = () => {
      expect(screen.getByText('Guest Login')).toBeTruthy();
      const order = renderedTestIds(screen.toJSON());
      expect(order.indexOf('guest-button-text')).toBeLessThan(
        order.indexOf('guest-button-icon'),
      );
      expect(
        StyleSheet.flatten(screen.getByTestId('guest-button-text').props.style),
      ).toMatchObject({ fontSize: 24, textAlign: 'left' });
    };

    expectEnglishGuestButton();
    fireEvent.press(screen.getByTestId('auth-tab-login'));
    expectEnglishGuestButton();
  });

  it('enlarges both English social buttons by twenty percent in both auth modes', () => {
    mockLocale = 'en';
    const screen = render(<AuthScreen />);

    const expectLargeEnglishSocialButtons = () => {
      expect(
        StyleSheet.flatten(screen.getByTestId('social-google').props.style),
      ).toMatchObject({ width: '46.8%', aspectRatio: 1.52 });
      expect(
        StyleSheet.flatten(screen.getByTestId('social-apple').props.style),
      ).toMatchObject({ width: '46.8%', aspectRatio: 1.52 });
    };

    expectLargeEnglishSocialButtons();
    fireEvent.press(screen.getByTestId('auth-tab-login'));
    expectLargeEnglishSocialButtons();
  });

  it('loops the English bottom-card text on one line from right to left in both auth modes', () => {
    mockLocale = 'en';
    const screen = render(<AuthScreen />);

    const expectEnglishSecurityMarquee = () => {
      expect(
        screen.getByTestId('security-notice-viewport').props.accessibilityHint,
      ).toBe('Scrolls continuously from right to left');
      expect(
        screen.getByTestId('security-notice-text').props.numberOfLines,
      ).toBe(1);
      expect(
        screen.getByTestId('security-notice-marquee').props.children,
      ).toHaveLength(4);
      expect(screen.queryByTestId('security-notice-static-text')).toBeNull();
    };

    expectEnglishSecurityMarquee();
    fireEvent.press(screen.getByTestId('auth-tab-login'));
    expectEnglishSecurityMarquee();
  });

  it('creates the account, opens sign-in, and prefills only the normalized email', async () => {
    mockedApi.register.mockResolvedValue({
      userId: 'u',
      customerId: 'c',
      userType: 'CUSTOMER',
      customerStatus: 'ACTIVE',
      emailVerificationRequired: false,
    });
    const screen = render(<AuthScreen />);
    expect(screen.getByTestId('register-name-placeholder').props.children).toBe(
      'أكتب إسمك الكريم',
    );
    fireEvent(screen.getByTestId('register-name'), 'focus');
    fireEvent(screen.getByTestId('register-name'), 'blur');
    expect(screen.getByTestId('register-name-placeholder')).toBeTruthy();
    expect(
      StyleSheet.flatten(screen.getByTestId('social-google').props.style),
    ).toMatchObject({ width: 'auto', flex: 1, aspectRatio: 1.52 });
    expect(
      StyleSheet.flatten(screen.getByTestId('social-apple').props.style),
    ).toMatchObject({ width: 'auto', flex: 1, aspectRatio: 1.52 });
    expect(
      StyleSheet.flatten(screen.getByTestId('social-buttons-row').props.style),
    ).toMatchObject({ width: '96.2%', gap: 11.2 });
    expect(
      StyleSheet.flatten(screen.getByTestId('guest-button').props.style),
    ).toMatchObject({
      direction: 'ltr',
      flexDirection: 'row',
      minHeight: 82,
      width: '76.96%',
      maxWidth: '76.96%',
      borderRadius: 29,
      paddingHorizontal: 18,
    });
    expect(screen.getByTestId('guest-button-icon')).toBeTruthy();
    const guestOrder = renderedTestIds(screen.toJSON());
    expect(guestOrder.indexOf('guest-button-icon')).toBeLessThan(
      guestOrder.indexOf('guest-button-text'),
    );
    expect(
      StyleSheet.flatten(screen.getByTestId('guest-button-text').props.style),
    ).toMatchObject({ fontSize: 30 });
    expect(screen.getByTestId('security-notice-static-text')).toBeTruthy();
    expect(screen.queryByTestId('security-notice-marquee')).toBeNull();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('service-agreement-text').props.style,
      ),
    ).toMatchObject({ fontSize: 16.038, lineHeight: 21.87 });
    expect(screen.queryByTestId('service-agreement-marquee')).toBeNull();
    expect(
      StyleSheet.flatten(
        screen.getByTestId('service-agreement-terms-0').props.style,
      ),
    ).toMatchObject({ color: '#F28C28' });
    expect(
      StyleSheet.flatten(
        screen.getByTestId('service-agreement-privacy-0').props.style,
      ),
    ).toMatchObject({ color: '#F28C28' });
    fireEvent.press(screen.getByTestId('service-agreement-terms-0'));
    expect(router.push).toHaveBeenCalledWith({
      pathname: '/legal',
      params: { type: 'TERMS_AND_CONDITIONS' },
    });
    fireEvent.press(screen.getByTestId('service-agreement-privacy-0'));
    expect(router.push).toHaveBeenCalledWith({
      pathname: '/legal',
      params: { type: 'PRIVACY_POLICY' },
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('register-phone-icon').props.style),
    ).toMatchObject({ width: 47, height: 47, transform: [{ scale: 0.9 }] });
    expect(
      StyleSheet.flatten(screen.getByTestId('register-email-icon').props.style),
    ).toMatchObject({ width: 47, height: 47, transform: [{ scale: 0.9 }] });
    fireEvent.changeText(screen.getByTestId('register-name'), 'عميل لقمة');
    expect(screen.queryByTestId('register-name-placeholder')).toBeNull();
    fireEvent.changeText(screen.getByTestId('register-phone'), '0551234567');
    fireEvent.changeText(
      screen.getByTestId('register-email'),
      'customer@example.test',
    );
    fireEvent.changeText(
      screen.getByTestId('register-password'),
      'safe-password-123',
    );
    fireEvent.press(screen.getByTestId('register-submit'));
    const registrationStatus = screen.getByTestId('register-status');
    expect(registrationStatus.props.children).toBe(
      'يجب الموافقة على الشروط وسياسة الخصوصية.',
    );
    expect(registrationStatus.props.accessibilityRole).toBe('alert');
    const registrationOrder = renderedTestIds(screen.toJSON());
    expect(registrationOrder.indexOf('register-status')).toBe(
      registrationOrder.indexOf('register-submit') + 1,
    );
    fireEvent.press(screen.getByTestId('register-consent'));
    fireEvent.press(screen.getByTestId('register-submit'));
    await waitFor(() =>
      expect(mockedApi.register).toHaveBeenCalledWith({
        displayName: 'عميل لقمة',
        phone: '+966551234567',
        email: 'customer@example.test',
        password: 'safe-password-123',
        consentAccepted: true,
      }),
    );
    expect(mockedApi.login).not.toHaveBeenCalled();
    expect(mockedPasswordManager.save).not.toHaveBeenCalled();
    expect(router.replace).toHaveBeenCalledWith('/auth');
    expect(
      screen.getByTestId('auth-tab-login').props.accessibilityState,
    ).toEqual({ selected: true });
    expect(screen.getByTestId('login-identifier').props.value).toBe(
      'customer@example.test',
    );
    expect(screen.getByTestId('login-password').props.value).toBe('');
    expect(screen.getByTestId('login-status').props.children).toBe(
      'تم إنشاء الحساب. سجل الدخول للمتابعة.',
    );
  });

  it('does not attempt automatic login while backend email verification is required', async () => {
    mockedApi.register.mockResolvedValue({
      userId: 'u',
      customerId: 'c',
      userType: 'CUSTOMER',
      customerStatus: 'PENDING',
      emailVerificationRequired: true,
    });
    const screen = render(<AuthScreen />);
    fireEvent.changeText(screen.getByTestId('register-name'), 'عميل لقمة');
    fireEvent.changeText(screen.getByTestId('register-phone'), '0551234567');
    fireEvent.changeText(
      screen.getByTestId('register-email'),
      'customer@example.test',
    );
    fireEvent.changeText(
      screen.getByTestId('register-password'),
      'safe-password-123',
    );
    fireEvent.press(screen.getByTestId('register-consent'));
    fireEvent.press(screen.getByTestId('register-submit'));

    await waitFor(() => expect(mockedApi.register).toHaveBeenCalled());
    expect(mockedApi.login).not.toHaveBeenCalled();
    expect(router.replace).toHaveBeenCalledWith('/auth');
    expect(
      screen.getByTestId('auth-tab-login').props.accessibilityState,
    ).toEqual({
      selected: true,
    });
    expect(screen.getByTestId('login-identifier').props.value).toBe(
      'customer@example.test',
    );
    expect(screen.getByTestId('login-password').props.value).toBe('');
    expect(screen.getByTestId('login-status').props.children).toBe(
      'تم إنشاء الحساب. تحقق من بريدك الإلكتروني قبل تسجيل الدخول.',
    );
  });

  it.each([
    [
      'displayName',
      'register-name',
      'اسم المستخدم مستخدم في حساب آخر. اختر اسم مستخدم آخر.',
    ],
    [
      'email',
      'register-email',
      'البريد الإلكتروني مستخدم في حساب آخر. اختر بريداً إلكترونياً آخر.',
    ],
    [
      'phone',
      'register-phone',
      'رقم الجوال مستخدم في حساب آخر. اختر رقم جوال آخر.',
    ],
  ])(
    'shows and marks the specific duplicate %s field',
    async (field, testId, message) => {
      mockedApi.register.mockRejectedValue(
        new ApiError(
          'VALIDATION',
          message,
          422,
          undefined,
          undefined,
          'business.rule_violation',
          [{ field, code: 'AlreadyUsed', message }],
        ),
      );
      const screen = render(<AuthScreen />);
      fireEvent.changeText(screen.getByTestId('register-name'), 'عميل لقمة');
      fireEvent.changeText(screen.getByTestId('register-phone'), '0551234567');
      fireEvent.changeText(
        screen.getByTestId('register-email'),
        'customer@example.test',
      );
      fireEvent.changeText(
        screen.getByTestId('register-password'),
        'safe-password-123',
      );
      fireEvent.press(screen.getByTestId('register-consent'));
      fireEvent.press(screen.getByTestId('register-submit'));

      await waitFor(() =>
        expect(screen.getByTestId('register-status').props.children).toBe(
          message,
        ),
      );
      expect(
        screen.getByTestId(`${testId}-field`).props.accessibilityLabel,
      ).toBe('invalid');
      expect(mockedApi.login).not.toHaveBeenCalled();
    },
  );

  it('submits email/password login and opens home only after backend success', async () => {
    mockedApi.login.mockResolvedValue({
      userId: 'u',
      customerId: 'c',
      ikalCompanyId: 'i',
      passwordResetRequired: false,
    });
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));
    expect(
      StyleSheet.flatten(
        screen.getByTestId('login-identifier-field').props.style,
      ),
    ).toMatchObject({ direction: 'ltr', flexDirection: 'row' });
    expect(
      screen.getByTestId('login-identifier-field').props.children[0].props
        .testID,
    ).toBe('login-identifier-icon');
    expect(
      StyleSheet.flatten(screen.getByTestId('login-identifier').props.style),
    ).toMatchObject({ textAlign: 'right', writingDirection: 'rtl' });
    fireEvent.changeText(
      screen.getByTestId('login-identifier'),
      'customer@example.test',
    );
    fireEvent.changeText(
      screen.getByTestId('login-password'),
      'safe-password-123',
    );
    fireEvent.press(screen.getByTestId('login-submit'));
    expect(mockReplace).not.toHaveBeenCalled();
    await waitFor(() =>
      expect(mockedApi.login).toHaveBeenCalledWith(
        'customer@example.test',
        'safe-password-123',
      ),
    );
    expect(mockedPasswordManager.save).toHaveBeenCalledWith(
      'customer@example.test',
      'safe-password-123',
    );
    expect(mockReplace).toHaveBeenCalledWith('/location');
  });

  it('opens home after login when the device already has a branch or usable location permission', async () => {
    mockedApi.login.mockResolvedValue({
      userId: 'u',
      customerId: 'c',
      ikalCompanyId: 'i',
      passwordResetRequired: false,
    });
    mockResolveAuthenticatedDestination.mockResolvedValue('/home');
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));
    fireEvent.changeText(
      screen.getByTestId('login-identifier'),
      'returning@example.test',
    );
    fireEvent.changeText(
      screen.getByTestId('login-password'),
      'safe-password-123',
    );
    fireEvent.press(screen.getByTestId('login-submit'));
    await waitFor(() => expect(mockReplace).toHaveBeenCalledWith('/home'));
  });

  it('signs in through fingerprint after a backend challenge', async () => {
    mockedLoadEnrollment.mockResolvedValue({
      deviceId: '11111111-1111-1111-1111-111111111111',
      secret: 'device-secret-value-32-chars-min',
    });
    mockedAuthenticate.mockResolvedValue(true);
    mockedApi.requestBiometricChallenge.mockResolvedValue({
      challengeId: 'challenge',
      expiresAt: '2026-08-15T12:02:00Z',
    });
    mockedApi.biometricLogin.mockResolvedValue({
      userId: 'u',
      customerId: 'c',
      ikalCompanyId: 'i',
      passwordResetRequired: false,
    });
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));
    await waitFor(() =>
      expect(screen.getByTestId('login-fingerprint')).toBeTruthy(),
    );
    fireEvent.press(screen.getByTestId('login-fingerprint'));
    await waitFor(() =>
      expect(mockedApi.biometricLogin).toHaveBeenCalledWith(
        '11111111-1111-1111-1111-111111111111',
        'challenge',
        'device-secret-value-32-chars-min',
      ),
    );
    expect(mockReplace).toHaveBeenCalledWith('/location');
  });

  it('places a login error immediately beneath the primary sign-in button', () => {
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));
    fireEvent.press(screen.getByTestId('login-submit'));

    const status = screen.getByTestId('login-status');
    const order = renderedTestIds(screen.toJSON());
    expect(status.props.accessibilityRole).toBe('alert');
    expect(order.indexOf('login-status')).toBe(
      order.indexOf('login-submit') + 1,
    );
  });

  it.each([
    [
      'security.customer_login.email_not_registered',
      'لا يوجد حساب مسجل بهذا البريد الإلكتروني.',
    ],
    [
      'security.customer_login.username_not_registered',
      'لا يوجد حساب مسجل باسم المستخدم هذا.',
    ],
    [
      'security.customer_login.mobile_not_registered',
      'لا يوجد حساب مسجل برقم الجوال هذا.',
    ],
    ['security.customer_login.wrong_password', 'كلمة المرور غير صحيحة.'],
    [
      'BACKEND_UNAVAILABLE',
      'تعذر الاتصال بالخادم. تحقق من تشغيل الخادم واتصالك ثم حاول مرة أخرى.',
    ],
  ])('shows the specific login error for %s', async (code, expectedMessage) => {
    mockedApi.login.mockRejectedValueOnce(
      new ApiError(code as ApiErrorCode, 'backend message'),
    );
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));
    fireEvent.changeText(
      screen.getByTestId('login-identifier'),
      'missing@example.test',
    );
    fireEvent.changeText(
      screen.getByTestId('login-password'),
      'wrong-password',
    );
    fireEvent.press(screen.getByTestId('login-submit'));

    await waitFor(() =>
      expect(screen.getByTestId('login-status').props.children).toBe(
        expectedMessage,
      ),
    );
    expect(mockReplace).not.toHaveBeenCalled();
  });

  it('marks login fields for system autofill without showing a key icon', () => {
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));

    expect(screen.getByTestId('login-identifier').props).toMatchObject({
      autoComplete: 'username',
      textContentType: 'username',
      importantForAutofill: 'yes',
    });
    expect(screen.getByTestId('login-password').props).toMatchObject({
      autoComplete: 'current-password',
      textContentType: 'password',
      importantForAutofill: 'yes',
    });
    expect(screen.getByTestId('login-otp').props).toMatchObject({
      autoComplete: 'off',
      textContentType: 'none',
      importantForAutofill: 'no',
    });

    expect(screen.queryByTestId('login-saved-account')).toBeNull();
  });

  it('automatically restores the protected saved login without opening the native picker', async () => {
    mockedPasswordManager.load.mockResolvedValue({
      identifier: 'returning@example.test',
      password: 'returning-password',
    });
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));

    await waitFor(() =>
      expect(screen.getByTestId('login-identifier').props.value).toBe(
        'returning@example.test',
      ),
    );
    expect(screen.getByTestId('login-password').props.value).toBe(
      'returning-password',
    );
    expect(mockedPasswordManager.get).not.toHaveBeenCalled();
  });

  it('does not overwrite login data entered while protected credentials are loading', async () => {
    let resolveCredential!: (credential: {
      identifier: string;
      password: string;
    }) => void;
    mockedPasswordManager.load.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolveCredential = resolve;
        }),
    );
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));
    fireEvent.changeText(
      screen.getByTestId('login-identifier'),
      'typed@example.test',
    );
    fireEvent.changeText(
      screen.getByTestId('login-password'),
      'typed-password',
    );
    resolveCredential({
      identifier: 'saved@example.test',
      password: 'saved-password',
    });

    await waitFor(() => expect(mockedPasswordManager.load).toHaveBeenCalled());
    expect(screen.getByTestId('login-identifier').props.value).toBe(
      'typed@example.test',
    );
    expect(screen.getByTestId('login-password').props.value).toBe(
      'typed-password',
    );
  });

  it.each([
    ['display name', 'عميل لقمة', 'عميل لقمة'],
    ['Saudi mobile', '0551234567', '+966551234567'],
  ])(
    'submits %s and password through customer login',
    async (_label, entered, expected) => {
      mockedApi.login.mockResolvedValue({
        userId: 'u',
        customerId: 'c',
        ikalCompanyId: 'i',
        passwordResetRequired: false,
      });
      const screen = render(<AuthScreen />);
      fireEvent.press(screen.getByTestId('auth-tab-login'));
      fireEvent.changeText(screen.getByTestId('login-identifier'), entered);
      fireEvent.changeText(
        screen.getByTestId('login-password'),
        'safe-password-123',
      );
      fireEvent.press(screen.getByTestId('login-submit'));

      await waitFor(() =>
        expect(mockedApi.login).toHaveBeenCalledWith(
          expected,
          'safe-password-123',
        ),
      );
      expect(mockReplace).toHaveBeenCalledWith('/location');
    },
  );

  it('shows a Luqma-themed coming-soon card for unavailable login methods', () => {
    const screen = render(<AuthScreen />);
    fireEvent.press(screen.getByTestId('auth-tab-login'));

    fireEvent.press(screen.getByTestId('social-google'));
    expect(screen.getByTestId('auth-notice-card')).toBeTruthy();
    expect(screen.getByText('قريباً')).toBeTruthy();
    expect(
      screen.getByText('هذه الخاصية غير مطبقة حالياً. ستكون متاحة قريباً.'),
    ).toBeTruthy();
    expect(
      StyleSheet.flatten(screen.getByTestId('auth-notice-card').props.style),
    ).toMatchObject({
      borderRadius: 34,
      backgroundColor: '#E5F0EA',
      elevation: 14,
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('auth-notice-card').props.style),
    ).not.toHaveProperty('borderWidth');
    fireEvent.press(screen.getByTestId('auth-notice-close'));
    expect(screen.queryByTestId('auth-notice-card')).toBeNull();
    expect(mockedApi.requestWhatsAppOtp).not.toHaveBeenCalled();
    expect(mockedApi.verifyWhatsAppOtp).not.toHaveBeenCalled();
  });
});
