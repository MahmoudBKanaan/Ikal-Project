import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render, waitFor } from '@testing-library/react-native';
import { router } from 'expo-router';
import { authApi } from './auth-api';
import { PasswordResetScreen } from './PasswordResetScreen';

jest.mock('expo-router', () => ({ router: { replace: jest.fn() } }));
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'ar' }));
jest.mock('./auth-api', () => ({ authApi: { requestPasswordReset: jest.fn(), confirmPasswordReset: jest.fn() } }));
const mockedApi = authApi as jest.Mocked<typeof authApi>;

describe('PasswordResetScreen', () => {
  beforeEach(() => { jest.clearAllMocks(); });
  it('requests an enumeration-safe reset and confirms with the emailed token', async () => {
    mockedApi.requestPasswordReset.mockResolvedValue({ accepted: true });
    mockedApi.confirmPasswordReset.mockResolvedValue({ confirmed: true });
    const screen = render(<PasswordResetScreen />);
    expect(screen.getByTestId('reset-email-placeholder').props.children).toBe('أكتب بريدك الإلكتروني');
    fireEvent(screen.getByTestId('reset-email'), 'focus');
    fireEvent(screen.getByTestId('reset-email'), 'blur');
    expect(screen.getByTestId('reset-email-placeholder')).toBeTruthy();
    fireEvent.changeText(screen.getByTestId('reset-email'), 'customer@example.test');
    expect(screen.queryByTestId('reset-email-placeholder')).toBeNull();
    fireEvent.press(screen.getByTestId('reset-send'));
    await waitFor(() => expect(mockedApi.requestPasswordReset).toHaveBeenCalledWith('customer@example.test'));
    fireEvent.changeText(screen.getByTestId('reset-password'), 'new-password-123');
    fireEvent.changeText(screen.getByTestId('reset-token'), 'one-time-token');
    fireEvent.press(screen.getByTestId('reset-submit'));
    await waitFor(() => expect(mockedApi.confirmPasswordReset).toHaveBeenCalledWith('one-time-token', 'new-password-123'));
    expect(router.replace).toHaveBeenCalledWith('/auth');
  });
});
