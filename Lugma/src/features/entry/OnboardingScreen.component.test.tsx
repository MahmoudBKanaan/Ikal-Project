import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { act, fireEvent, render, waitFor } from '@testing-library/react-native';
import { StyleSheet } from 'react-native';
import { router } from 'expo-router';
import { setLocale } from '@/shared/i18n';
import { getDeckBaseLeft, getPageAfterSwipe, OnboardingScreen } from './OnboardingScreen';

jest.mock('expo-router', () => ({ router: { replace: jest.fn(), push: jest.fn() } }));
jest.mock('@/shared/i18n', () => ({ getLocale: () => 'ar', setLocale: jest.fn(async () => false) }));
const mockSetLocale = setLocale as jest.Mock;
const mockReplace = router.replace as jest.Mock;

describe('OnboardingScreen', () => {
  beforeEach(async () => { jest.clearAllMocks(); await AsyncStorage.clear(); });
  it('renders the Arabic labels at their specified sizes', () => {
    const screen = render(<OnboardingScreen />);
    expect(StyleSheet.flatten(screen.getByTestId('welcome-skip-text').props.style)).toMatchObject({ fontSize: 24 });
    expect(StyleSheet.flatten(screen.getByTestId('welcome-language-text').props.style)).toMatchObject({ fontSize: 22.8 });
    expect(StyleSheet.flatten(screen.getByTestId('onboarding-next-text').props.style)).toMatchObject({ fontSize: 37.2 });
    expect(StyleSheet.flatten(screen.getByTestId('welcome-notice-text-ar').props.style)).toMatchObject({ fontSize: 23.52, lineHeight: 31.2, writingDirection: 'rtl' });
    expect(screen.getByTestId('welcome-notice-text-ar').props.numberOfLines).toBe(1);
    expect(screen.getByTestId('welcome-notice-card').props.children[0].props.testID).toBe('welcome-language-notice-icon');
    expect(screen.getByTestId('welcome-notice-marquee').props.accessibilityHint).toBe('Scrolls continuously from left to right');
    fireEvent(screen.getByTestId('welcome-notice-viewport'), 'layout', { nativeEvent: { layout: { width: 140 } } });
    fireEvent(screen.getByTestId('welcome-notice-measure'), 'layout', { nativeEvent: { layout: { width: 280 } } });
    expect(StyleSheet.flatten(screen.getByTestId('welcome-notice-marquee').props.style)).toMatchObject({ width: 1248 });
    expect(screen.getByTestId('welcome-notice-marquee').props.children).toHaveLength(4);
    for (const copy of screen.getByTestId('welcome-notice-marquee').props.children) {
      expect(StyleSheet.flatten(copy.props.style)).toMatchObject({ width: 312 });
    }
    expect(screen.getByTestId('welcome-notice-marquee').props.renderToHardwareTextureAndroid).toBe(true);
  });

  it('skips onboarding, persists completion, and opens new-account registration', async () => {
    const screen = render(<OnboardingScreen />);
    fireEvent.press(screen.getByText('تخطي'));
    await waitFor(() =>
      expect(mockReplace).toHaveBeenCalledWith({
        pathname: '/auth',
        params: { mode: 'register' },
      }),
    );
    expect(await AsyncStorage.getItem('luqma.onboarding.completed.v1')).toBe('true');
  });

  it('switches language in place without opening the language page', async () => {
    const screen = render(<OnboardingScreen />);
    fireEvent.press(screen.getByTestId('welcome-language-switch'));
    await waitFor(() => expect(mockSetLocale).toHaveBeenCalledWith('en'));
    expect(screen.getByText('English')).toBeTruthy();
    expect(screen.getByTestId('welcome-notice-card').props.children[0].props.testID).toBe('welcome-language-notice-icon');
    expect(screen.getByTestId('welcome-notice-marquee')).toBeTruthy();
    expect(screen.getByTestId('welcome-notice-text').props.numberOfLines).toBe(1);
    expect(router.push).not.toHaveBeenCalled();
  });

  it('mirrors the carousel direction with the selected language', async () => {
    const screen = render(<OnboardingScreen />);
    fireEvent(screen.getByTestId('onboarding-carousel-canvas'), 'layout', { nativeEvent: { layout: { width: 400, height: 480 } } });
    expect(StyleSheet.flatten(screen.getByTestId('onboarding-carousel-deck').props.style)).toMatchObject({ direction: 'rtl' });
    expect(screen.getByTestId('onboarding-dots').props.children.map((dot: { props: { testID: string } }) => dot.props.testID)).toEqual(['onboarding-dot-2', 'onboarding-dot-1', 'onboarding-dot-0']);
    expect(getPageAfterSwipe(0, 60, true)).toBe(1);
    expect(getPageAfterSwipe(0, -60, true)).toBe(2);

    fireEvent.press(screen.getByTestId('welcome-language-switch'));
    await waitFor(() => expect(StyleSheet.flatten(screen.getByTestId('onboarding-carousel-deck').props.style)).toMatchObject({ direction: 'ltr' }));
    expect(screen.getByTestId('onboarding-dots').props.children.map((dot: { props: { testID: string } }) => dot.props.testID)).toEqual(['onboarding-dot-0', 'onboarding-dot-1', 'onboarding-dot-2']);
    expect(getPageAfterSwipe(0, -60, false)).toBe(1);
    expect(getPageAfterSwipe(0, 60, false)).toBe(2);
  });

  it('shifts the complete Arabic card deck left by one card width', () => {
    for (const cardWidth of [180, 220, 260]) {
      const baseLeft = getDeckBaseLeft(400, cardWidth, true);
      const deckLeft = baseLeft - cardWidth * 0.98;
      const deckRight = baseLeft + cardWidth;
      expect((deckLeft + deckRight) / 2).toBeCloseTo(200 - cardWidth);
    }
  });

  it('always assigns one front, one middle, and one back card', () => {
    const screen = render(<OnboardingScreen />);
    fireEvent(screen.getByTestId('onboarding-carousel-canvas'), 'layout', { nativeEvent: { layout: { width: 400, height: 480 } } });
    expect(StyleSheet.flatten(screen.getByTestId('onboarding-card-0').props.style)).toMatchObject({ zIndex: 3, elevation: 3 });
    expect(StyleSheet.flatten(screen.getByTestId('onboarding-card-1').props.style)).toMatchObject({ zIndex: 2, elevation: 2 });
    expect(StyleSheet.flatten(screen.getByTestId('onboarding-card-2').props.style)).toMatchObject({ zIndex: 1, elevation: 1 });

    act(() => screen.getByTestId('onboarding-carousel-deck').props.onAccessibilityAction({ nativeEvent: { actionName: 'increment' } }));
    expect(StyleSheet.flatten(screen.getByTestId('onboarding-card-1').props.style)).toMatchObject({ zIndex: 3, elevation: 3 });
    expect(StyleSheet.flatten(screen.getByTestId('onboarding-card-2').props.style)).toMatchObject({ zIndex: 2, elevation: 2 });
    expect(StyleSheet.flatten(screen.getByTestId('onboarding-card-0').props.style)).toMatchObject({ zIndex: 1, elevation: 1 });
  });
});
