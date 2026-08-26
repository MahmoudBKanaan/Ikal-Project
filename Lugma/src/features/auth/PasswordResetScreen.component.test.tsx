import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render, waitFor } from '@testing-library/react-native';
import { router } from 'expo-router';
import { StyleSheet } from 'react-native';
import { ApiError } from '@/shared/api/errors';
import { authApi } from './auth-api';
import { PasswordResetScreen } from './PasswordResetScreen';

let mockLocale: 'ar' | 'en' = 'ar';

jest.mock('expo-router', () => ({ router: { replace: jest.fn() } }));
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));
jest.mock('./auth-api', () => ({
  authApi: {
    requestPasswordReset: jest.fn(),
    confirmPasswordReset: jest.fn(),
    login: jest.fn(),
  },
}));
const mockedApi = authApi as jest.Mocked<typeof authApi>;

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

describe('PasswordResetScreen', () => {
  beforeEach(() => {
    mockLocale = 'ar';
    jest.clearAllMocks();
  });

  it('puts English reset text on the left and every field icon on the right', () => {
    mockLocale = 'en';
    const screen = render(<PasswordResetScreen />);

    for (const field of ['reset-email', 'reset-password', 'reset-token']) {
      const children = screen.getByTestId(`${field}-field`).props.children;
      expect(children[0].props.testID).toBe(field);
      expect(children.at(-1).props.testID).toBe(`${field}-icon`);
      expect(
        StyleSheet.flatten(screen.getByTestId(field).props.style),
      ).toMatchObject({ textAlign: 'left', writingDirection: 'ltr' });
    }

    expect(
      StyleSheet.flatten(screen.getByTestId('reset-token').props.style),
    ).toMatchObject({ textAlignVertical: 'center' });
  });

  it('uses the enlarged English reset-field placeholder text', () => {
    mockLocale = 'en';
    const screen = render(<PasswordResetScreen />);

    for (const field of ['reset-email', 'reset-password', 'reset-token']) {
      expect(
        StyleSheet.flatten(screen.getByTestId(field).props.style),
      ).toMatchObject({ fontSize: 12.35 });
    }
  });

  it('leaves the Arabic reset-token vertical alignment unchanged', () => {
    const screen = render(<PasswordResetScreen />);
    expect(
      StyleSheet.flatten(screen.getByTestId('reset-token').props.style)
        .textAlignVertical,
    ).toBeUndefined();
  });

  it('applies the English-only reset action label sizes', () => {
    mockLocale = 'en';
    const english = render(<PasswordResetScreen />);
    expect(
      StyleSheet.flatten(
        english.getByText('Update password').props.style,
      ),
    ).toMatchObject({ fontSize: 20.088 });
    expect(
      StyleSheet.flatten(
        english.getByText('Want to create a new account?').props.style,
      ),
    ).toMatchObject({ fontSize: 20 });
    english.unmount();

    mockLocale = 'ar';
    const arabic = render(<PasswordResetScreen />);
    expect(
      StyleSheet.flatten(
        arabic.getByText('حدث كلمة المرور').props.style,
      ),
    ).toMatchObject({ fontSize: 27 });
    expect(
      StyleSheet.flatten(arabic.getByText('تريد إنشاء حساب جديد؟').props.style),
    ).toMatchObject({ fontSize: 25 });
  });

  it('uses a smaller left-label and right-icon guest button only in English', () => {
    mockLocale = 'en';
    const english = render(<PasswordResetScreen />);
    expect(english.getByText('Guest Login')).toBeTruthy();
    const englishOrder = renderedTestIds(english.toJSON());
    expect(englishOrder.indexOf('guest-button-text')).toBeLessThan(
      englishOrder.indexOf('guest-button-icon'),
    );
    expect(
      StyleSheet.flatten(english.getByTestId('guest-button-text').props.style),
    ).toMatchObject({ fontSize: 24, textAlign: 'left' });
    english.unmount();

    mockLocale = 'ar';
    const arabic = render(<PasswordResetScreen />);
    expect(arabic.getByText('تصفح كضيف')).toBeTruthy();
    const arabicOrder = renderedTestIds(arabic.toJSON());
    expect(arabicOrder.indexOf('guest-button-icon')).toBeLessThan(
      arabicOrder.indexOf('guest-button-text'),
    );
    expect(
      StyleSheet.flatten(arabic.getByTestId('guest-button-text').props.style),
    ).toMatchObject({ fontSize: 30 });
  });

  it('enlarges both English reset-page social buttons by twenty percent', () => {
    mockLocale = 'en';
    const screen = render(<PasswordResetScreen />);
    expect(
      StyleSheet.flatten(screen.getByTestId('social-google').props.style),
    ).toMatchObject({ width: '46.8%', aspectRatio: 1.52 });
    expect(
      StyleSheet.flatten(screen.getByTestId('social-apple').props.style),
    ).toMatchObject({ width: '46.8%', aspectRatio: 1.52 });
  });

  it('loops the English bottom-card text on one line from right to left', () => {
    mockLocale = 'en';
    const screen = render(<PasswordResetScreen />);
    expect(
      screen.getByTestId('security-notice-viewport').props.accessibilityHint,
    ).toBe('Scrolls continuously from right to left');
    expect(screen.getByTestId('security-notice-text').props.numberOfLines).toBe(
      1,
    );
    expect(
      screen.getByTestId('security-notice-marquee').props.children,
    ).toHaveLength(4);
    expect(screen.queryByTestId('security-notice-static-text')).toBeNull();
  });
  it('places a reset error immediately beneath the primary reset button', () => {
    const screen = render(<PasswordResetScreen />);
    fireEvent.press(screen.getByTestId('reset-submit'));

    const status = screen.getByTestId('reset-status');
    const order = renderedTestIds(screen.toJSON());
    expect(status.props.accessibilityRole).toBe('alert');
    expect(order.indexOf('reset-status')).toBe(
      order.indexOf('reset-submit') + 1,
    );
  });

  it('matches the Arabic login page social button size and position', () => {
    const screen = render(<PasswordResetScreen />);

    expect(
      StyleSheet.flatten(screen.getByTestId('social-google').props.style),
    ).toMatchObject({
      width: 'auto',
      flex: 1,
      aspectRatio: 1.52,
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('social-apple').props.style),
    ).toMatchObject({
      width: 'auto',
      flex: 1,
      aspectRatio: 1.52,
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('social-buttons-row').props.style),
    ).toMatchObject({
      alignSelf: 'center',
      width: '96.2%',
      gap: 11.2,
    });
  });

  it('requests an enumeration-safe reset and confirms with the emailed token', async () => {
    mockedApi.requestPasswordReset.mockResolvedValue({
      accepted: true,
      developmentToken: 'one-time-token',
    });
    mockedApi.confirmPasswordReset.mockResolvedValue({ confirmed: true });
    const screen = render(<PasswordResetScreen />);
    expect(screen.getByTestId('reset-email-placeholder').props.children).toBe(
      'أكتب بريدك الإلكتروني',
    );
    expect(screen.getByTestId('reset-token').props.placeholder).toBe(
      'رمز الإستعادة المرسل',
    );
    fireEvent(screen.getByTestId('reset-email'), 'focus');
    fireEvent(screen.getByTestId('reset-email'), 'blur');
    expect(screen.getByTestId('reset-email-placeholder')).toBeTruthy();
    fireEvent.changeText(
      screen.getByTestId('reset-email'),
      'customer@example.test',
    );
    expect(screen.queryByTestId('reset-email-placeholder')).toBeNull();
    fireEvent.press(screen.getByTestId('reset-send'));
    await waitFor(() =>
      expect(mockedApi.requestPasswordReset).toHaveBeenCalledWith(
        'customer@example.test',
      ),
    );
    await waitFor(() =>
      expect(screen.getByTestId('reset-token').props.value).toBe(
        'one-time-token',
      ),
    );
    expect(screen.getByTestId('reset-status').props.children).toBe(
      'تم إنشاء رمز الاستعادة وإدخاله تلقائياً.',
    );
    fireEvent.changeText(
      screen.getByTestId('reset-password'),
      'new-password-123',
    );
    fireEvent.press(screen.getByTestId('reset-submit'));
    await waitFor(() =>
      expect(mockedApi.confirmPasswordReset).toHaveBeenCalledWith(
        'customer@example.test',
        'one-time-token',
        'new-password-123',
      ),
    );
    expect(mockedApi.login).not.toHaveBeenCalled();
    expect(router.replace).toHaveBeenCalledWith('/auth');
  });

  it('shows a particular error when update is pressed with an unregistered email', async () => {
    mockedApi.confirmPasswordReset.mockRejectedValue(
      new ApiError(
        'security.customer_login.email_not_registered',
        'No account is registered with this email address.',
        401,
      ),
    );
    const screen = render(<PasswordResetScreen />);
    fireEvent.changeText(
      screen.getByTestId('reset-email'),
      'missing@example.test',
    );
    fireEvent.changeText(
      screen.getByTestId('reset-password'),
      'new-password-123',
    );
    fireEvent.changeText(
      screen.getByTestId('reset-token'),
      'entered-reset-code',
    );

    fireEvent.press(screen.getByTestId('reset-submit'));

    await waitFor(() =>
      expect(mockedApi.confirmPasswordReset).toHaveBeenCalledWith(
        'missing@example.test',
        'entered-reset-code',
        'new-password-123',
      ),
    );
    expect(screen.getByTestId('reset-status').props.children).toBe(
      'البريد الإلكتروني غير مسجل.',
    );
    expect(mockedApi.login).not.toHaveBeenCalled();
  });

  it('shows the shared Luqma-themed notice for unavailable social login', () => {
    const screen = render(<PasswordResetScreen />);
    fireEvent.press(screen.getByTestId('social-apple'));

    expect(screen.getByTestId('auth-notice-card')).toBeTruthy();
    expect(screen.getByText('قريباً')).toBeTruthy();
    expect(
      StyleSheet.flatten(screen.getByTestId('auth-notice-card').props.style),
    ).toMatchObject({ backgroundColor: '#E5F0EA', elevation: 14 });
  });

  it('returns to sign-in after reset without attempting automatic login', async () => {
    mockedApi.confirmPasswordReset.mockResolvedValue({ confirmed: true });
    const screen = render(<PasswordResetScreen />);
    fireEvent.changeText(
      screen.getByTestId('reset-email'),
      'customer@example.test',
    );
    fireEvent.changeText(
      screen.getByTestId('reset-password'),
      'new-password-123',
    );
    fireEvent.changeText(
      screen.getByTestId('reset-token'),
      'entered-reset-code',
    );

    fireEvent.press(screen.getByTestId('reset-submit'));

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith('/auth'));
    expect(mockedApi.login).not.toHaveBeenCalled();
  });
});
