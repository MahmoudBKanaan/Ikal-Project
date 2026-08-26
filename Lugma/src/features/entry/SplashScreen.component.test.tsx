import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { act, fireEvent, render, waitFor } from '@testing-library/react-native';
import { StyleSheet } from 'react-native';
import { router } from 'expo-router';
import { setLocale } from '@/shared/i18n';
import { authApi } from '@/features/auth/auth-api';
import { resolveAuthenticatedDestination } from '@/features/catalog/authenticated-destination';
import { SplashScreen } from './SplashScreen';
import { readEntryPreferences } from './preferences';
import { loadStartupContent } from './startup-service';

jest.mock('expo-router', () => ({ router: { replace: jest.fn() } }));
jest.mock('@/shared/i18n', () => ({
  getLocale: jest.fn(() => 'ar'),
  setLocale: jest.fn(async () => false),
}));
jest.mock('@/features/auth/auth-api', () => ({ authApi: { restoreSession: jest.fn(() => new Promise(() => undefined)) } }));
jest.mock('@/features/catalog/authenticated-destination', () => ({ resolveAuthenticatedDestination: jest.fn() }));
jest.mock('./preferences', () => ({ readEntryPreferences: jest.fn(() => new Promise(() => undefined)) }));
jest.mock('./startup-service', () => ({ loadStartupContent: jest.fn(() => new Promise(() => undefined)) }));
const mockReplace = router.replace as jest.Mock;
const mockSetLocale = setLocale as jest.Mock;
const mockReadEntryPreferences = readEntryPreferences as jest.MockedFunction<typeof readEntryPreferences>;
const mockLoadStartupContent = loadStartupContent as jest.MockedFunction<typeof loadStartupContent>;
const mockRestoreSession = authApi.restoreSession as jest.MockedFunction<typeof authApi.restoreSession>;
const mockResolveAuthenticatedDestination = resolveAuthenticatedDestination as jest.MockedFunction<typeof resolveAuthenticatedDestination>;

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

  it('stops waiting and offers retry when a startup dependency never settles', async () => {
    jest.useFakeTimers();
    try {
      const screen = render(<SplashScreen />);
      await act(async () => {
        jest.advanceTimersByTime(12_001);
      });
      expect(screen.getByText('تعذر الاتصال بخوادم لقمة. حاول مرة أخرى.')).toBeTruthy();
      expect(screen.getByText('إعادة المحاولة')).toBeTruthy();
      expect(mockReplace).not.toHaveBeenCalled();
    } finally {
      jest.useRealTimers();
    }
  });

  it('skips completed entry screens and opens login when no session exists', async () => {
    mockReadEntryPreferences.mockResolvedValueOnce({ locale: 'en', onboardingCompleted: true });
    mockLoadStartupContent.mockResolvedValueOnce({ brandAvailable: true, mobileConfigAvailable: true, onboardingAvailable: true, degraded: false });
    mockRestoreSession.mockResolvedValueOnce(false);
    render(<SplashScreen />);
    await waitFor(() => expect(mockReplace).toHaveBeenCalledWith('/auth'), { timeout: 2_500 });
  });

  it('runs language then onboarding only for an unauthenticated first installation', async () => {
    mockReadEntryPreferences.mockResolvedValueOnce({ locale: null, onboardingCompleted: false });
    mockLoadStartupContent.mockResolvedValueOnce({ brandAvailable: true, mobileConfigAvailable: true, onboardingAvailable: true, degraded: false });
    mockRestoreSession.mockResolvedValueOnce(false);
    render(<SplashScreen />);
    await waitFor(() => expect(mockReplace).toHaveBeenCalledWith({ pathname: '/language', params: { selected: 'ar' } }), { timeout: 2_500 });
  });

  it('opens onboarding when language exists but onboarding is incomplete', async () => {
    mockReadEntryPreferences.mockResolvedValueOnce({ locale: 'en', onboardingCompleted: false });
    mockLoadStartupContent.mockResolvedValueOnce({ brandAvailable: true, mobileConfigAvailable: true, onboardingAvailable: true, degraded: false });
    mockRestoreSession.mockResolvedValueOnce(false);
    render(<SplashScreen />);
    await waitFor(() => expect(mockReplace).toHaveBeenCalledWith('/onboarding'), { timeout: 2_500 });
  });

  it('restores a backend-validated session and opens the persisted outlet home', async () => {
    mockReadEntryPreferences.mockResolvedValueOnce({ locale: 'ar', onboardingCompleted: true });
    mockLoadStartupContent.mockResolvedValueOnce({ brandAvailable: true, mobileConfigAvailable: true, onboardingAvailable: true, degraded: false });
    mockRestoreSession.mockResolvedValueOnce(true);
    mockResolveAuthenticatedDestination.mockResolvedValueOnce('/home');
    render(<SplashScreen />);
    await waitFor(() => expect(mockReplace).toHaveBeenCalledWith('/home'), { timeout: 2_500 });
  });

  it('never replays entry screens when a backend-validated session survives preference loss', async () => {
    mockReadEntryPreferences.mockResolvedValueOnce({ locale: null, onboardingCompleted: false });
    mockLoadStartupContent.mockResolvedValueOnce({ brandAvailable: true, mobileConfigAvailable: true, onboardingAvailable: true, degraded: false });
    mockRestoreSession.mockResolvedValueOnce(true);
    mockResolveAuthenticatedDestination.mockResolvedValueOnce('/home');
    render(<SplashScreen />);
    await waitFor(() => expect(mockReplace).toHaveBeenCalledWith('/home'), { timeout: 2_500 });
    expect(mockReplace).not.toHaveBeenCalledWith(expect.objectContaining({ pathname: '/language' }));
    expect(mockReplace).not.toHaveBeenCalledWith('/onboarding');
  });

  it('opens the location selector when the restored session has no outlet', async () => {
    mockReadEntryPreferences.mockResolvedValueOnce({ locale: 'ar', onboardingCompleted: true });
    mockLoadStartupContent.mockResolvedValueOnce({ brandAvailable: true, mobileConfigAvailable: true, onboardingAvailable: true, degraded: false });
    mockRestoreSession.mockResolvedValueOnce(true);
    mockResolveAuthenticatedDestination.mockResolvedValueOnce('/location');
    render(<SplashScreen />);
    await waitFor(() => expect(mockReplace).toHaveBeenCalledWith('/location'), { timeout: 2_500 });
  });

  it('uses the enlarged cloud and centered loading-icon shadows', () => {
    const screen = render(<SplashScreen />);
    expect(screen.getByTestId('saudi-vector-runner')).toBeTruthy();
    expect(screen.getByTestId('burger-vector-runner')).toBeTruthy();
    expect(StyleSheet.flatten(screen.getByTestId('loading-cloud').props.style)).toMatchObject({ width: '91.2%', height: 132 });
    expect(StyleSheet.flatten(screen.getByTestId('loading-icon-shadow-0').props.style)).toMatchObject({ shadowOffset: { width: 0, height: 0 } });
  });
});
