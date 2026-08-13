import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render, waitFor } from '@testing-library/react-native';
import { router } from 'expo-router';
import { StyleSheet } from 'react-native';
import { ApiError } from '@/shared/api/errors';
import { authApi } from './auth-api';
import { PasswordResetScreen } from './PasswordResetScreen';

jest.mock('expo-router', () => ({ router: { replace: jest.fn() } }));
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'ar' }));
jest.mock('./auth-api', () => ({ authApi: { requestPasswordReset: jest.fn(), confirmPasswordReset: jest.fn(), login: jest.fn() } }));
const mockedApi = authApi as jest.Mocked<typeof authApi>;

function renderedTestIds(node: unknown): string[] {
  if (!node || typeof node !== 'object') return [];
  const rendered = node as { props?: { testID?: string }; children?: unknown[] };
  return [
    ...(rendered.props?.testID ? [rendered.props.testID] : []),
    ...(rendered.children ?? []).flatMap(renderedTestIds),
  ];
}

describe('PasswordResetScreen', () => {
  beforeEach(() => { jest.clearAllMocks(); });
  it('places a reset error immediately beneath the primary reset button', () => {
    const screen = render(<PasswordResetScreen />);
    fireEvent.press(screen.getByTestId('reset-submit'));

    const status = screen.getByTestId('reset-status');
    const order = renderedTestIds(screen.toJSON());
    expect(status.props.accessibilityRole).toBe('alert');
    expect(order.indexOf('reset-status')).toBe(order.indexOf('reset-submit') + 1);
  });

  it('matches the Arabic login page social button size and position', () => {
    const screen = render(<PasswordResetScreen />);

    expect(StyleSheet.flatten(screen.getByTestId('social-google').props.style)).toMatchObject({
      width: 'auto', flex: 1, aspectRatio: 1.52,
    });
    expect(StyleSheet.flatten(screen.getByTestId('social-apple').props.style)).toMatchObject({
      width: 'auto', flex: 1, aspectRatio: 1.52,
    });
    expect(StyleSheet.flatten(screen.getByTestId('social-buttons-row').props.style)).toMatchObject({
      alignSelf: 'center', width: '96.2%', gap: 11.2,
    });
  });

  it('requests an enumeration-safe reset and confirms with the emailed token', async () => {
    mockedApi.requestPasswordReset.mockResolvedValue({ accepted: true, developmentToken: 'one-time-token' });
    mockedApi.confirmPasswordReset.mockResolvedValue({ confirmed: true });
    mockedApi.login.mockResolvedValue({ userId: 'u', customerId: 'c', ikalCompanyId: 'i', passwordResetRequired: false });
    const screen = render(<PasswordResetScreen />);
    expect(screen.getByTestId('reset-email-placeholder').props.children).toBe('أكتب بريدك الإلكتروني');
    expect(screen.getByTestId('reset-token').props.placeholder).toBe('رمز الإستعادة المرسل');
    fireEvent(screen.getByTestId('reset-email'), 'focus');
    fireEvent(screen.getByTestId('reset-email'), 'blur');
    expect(screen.getByTestId('reset-email-placeholder')).toBeTruthy();
    fireEvent.changeText(screen.getByTestId('reset-email'), 'customer@example.test');
    expect(screen.queryByTestId('reset-email-placeholder')).toBeNull();
    fireEvent.press(screen.getByTestId('reset-send'));
    await waitFor(() => expect(mockedApi.requestPasswordReset).toHaveBeenCalledWith('customer@example.test'));
    await waitFor(() => expect(screen.getByTestId('reset-token').props.value).toBe('one-time-token'));
    expect(screen.getByTestId('reset-status').props.children).toBe('تم إنشاء رمز الاستعادة وإدخاله تلقائياً.');
    fireEvent.changeText(screen.getByTestId('reset-password'), 'new-password-123');
    fireEvent.press(screen.getByTestId('reset-submit'));
    await waitFor(() => expect(mockedApi.confirmPasswordReset).toHaveBeenCalledWith('customer@example.test', 'one-time-token', 'new-password-123'));
    expect(mockedApi.login).toHaveBeenCalledWith('customer@example.test', 'new-password-123');
    expect(router.replace).toHaveBeenCalledWith('/location');
  });

  it('shows a particular error when update is pressed with an unregistered email', async () => {
    mockedApi.confirmPasswordReset.mockRejectedValue(new ApiError(
      'security.customer_login.email_not_registered',
      'No account is registered with this email address.',
      401,
    ));
    const screen = render(<PasswordResetScreen />);
    fireEvent.changeText(screen.getByTestId('reset-email'), 'missing@example.test');
    fireEvent.changeText(screen.getByTestId('reset-password'), 'new-password-123');
    fireEvent.changeText(screen.getByTestId('reset-token'), 'entered-reset-code');

    fireEvent.press(screen.getByTestId('reset-submit'));

    await waitFor(() => expect(mockedApi.confirmPasswordReset).toHaveBeenCalledWith(
      'missing@example.test', 'entered-reset-code', 'new-password-123'));
    expect(screen.getByTestId('reset-status').props.children).toBe('البريد الإلكتروني غير مسجل.');
    expect(mockedApi.login).not.toHaveBeenCalled();
  });
});
