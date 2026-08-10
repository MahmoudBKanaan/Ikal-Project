import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render, waitFor } from '@testing-library/react-native';
import { StyleSheet } from 'react-native';
import { router } from 'expo-router';
import { setLocale } from '@/shared/i18n';
import { SplashScreen } from './SplashScreen';
import { readEntryPreferences } from './preferences';
import { loadStartupContent } from './startup-service';

jest.mock('expo-router', () => ({ router: { replace: jest.fn() } }));
jest.mock('@/shared/i18n', () => ({ setLocale: jest.fn(async () => false) }));
jest.mock('./preferences', () => ({ readEntryPreferences: jest.fn(() => new Promise(() => undefined)) }));
jest.mock('./startup-service', () => ({ loadStartupContent: jest.fn(() => new Promise(() => undefined)) }));
const mockReplace = router.replace as jest.Mock;
const mockSetLocale = setLocale as jest.Mock;
const mockReadEntryPreferences = readEntryPreferences as jest.MockedFunction<typeof readEntryPreferences>;
const mockLoadStartupContent = loadStartupContent as jest.MockedFunction<typeof loadStartupContent>;

describe('SplashScreen', () => {
  beforeEach(() => { jest.clearAllMocks(); });
  it('records English but does not navigate before the backend bootstrap succeeds', async () => {
    const screen = render(<SplashScreen />);
    fireEvent.press(screen.getByLabelText('Continue in English'));
    await waitFor(() => expect(mockSetLocale).toHaveBeenCalledWith('en'));
    expect(screen.getByText('Loading...')).toBeTruthy();
    expect(screen.getByText('Connecting to Luqma servers. Please wait.')).toBeTruthy();
    expect(mockReplace).not.toHaveBeenCalled();
  });

  it('navigates to language after backend startup succeeds even when onboarding was completed', async () => {
    mockReadEntryPreferences.mockResolvedValueOnce({ locale: 'en', onboardingCompleted: true });
    mockLoadStartupContent.mockResolvedValueOnce({ brandAvailable: true, mobileConfigAvailable: true, onboardingAvailable: true, degraded: false });
    render(<SplashScreen />);
    await waitFor(() => expect(mockReplace).toHaveBeenCalledWith({ pathname: '/language', params: { selected: 'en' } }), { timeout: 2_500 });
  });

  it('uses the enlarged cloud and centered loading-icon shadows', () => {
    const screen = render(<SplashScreen />);
    expect(screen.getByTestId('saudi-vector-runner')).toBeTruthy();
    expect(screen.getByTestId('burger-vector-runner')).toBeTruthy();
    expect(StyleSheet.flatten(screen.getByTestId('loading-cloud').props.style)).toMatchObject({ width: '91.2%', height: 132 });
    expect(StyleSheet.flatten(screen.getByTestId('loading-icon-shadow-0').props.style)).toMatchObject({ shadowOffset: { width: 0, height: 0 } });
  });
});
