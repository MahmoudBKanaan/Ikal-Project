import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render, waitFor } from '@testing-library/react-native';
import { StyleSheet } from 'react-native';
import { router } from 'expo-router';
import { setLocale } from '@/shared/i18n';
import { LanguageScreen } from './LanguageScreen';

jest.mock('expo-router', () => ({ router: { replace: jest.fn() }, useLocalSearchParams: () => ({}) }));
jest.mock('@/shared/i18n', () => ({ setLocale: jest.fn(async () => false) }));
const mockReplace = router.replace as jest.Mock;
const mockSetLocale = setLocale as jest.Mock;

describe('LanguageScreen', () => {
  beforeEach(() => { jest.clearAllMocks(); });
  it('selects English, persists it, and continues to onboarding', async () => {
    const screen = render(<LanguageScreen />);
    expect(screen.getByTestId('saudi-vector-runner')).toBeTruthy();
    expect(screen.getByTestId('burger-vector-runner')).toBeTruthy();
    expect(screen.getByTestId('burger-arm-left-hand')).toBeTruthy();
    expect(screen.getByTestId('burger-arm-right-hand')).toBeTruthy();
    expect(screen.getByTestId('saudi-ghutra-tail')).toBeTruthy();
    fireEvent.press(screen.getByTestId('language-en'));
    expect(screen.getByTestId('language-en').props.accessibilityState).toEqual({ checked: true });
    const englishContent = screen.getByTestId('language-en-content');
    expect(StyleSheet.flatten(englishContent.props.style)).toMatchObject({ direction: 'ltr', alignItems: 'center', justifyContent: 'space-evenly' });
    expect(englishContent.props.children.map((child: { props: { testID?: string } }) => child.props.testID)).toEqual(['language-en-preview', undefined, 'language-en-art']);
    expect(StyleSheet.flatten(screen.getByTestId('language-en-art').props.style)).toMatchObject({ width: 80, height: 80, transform: [{ translateX: -16 }] });
    expect(StyleSheet.flatten(screen.getByText('English').props.style)).toMatchObject({ fontSize: 27, lineHeight: 34 });
    expect(screen.getByText('Continue')).toBeTruthy();
    expect(screen.getByTestId('language-continue-arrow').props.children).toBe('→');
    expect(screen.getByTestId('language-notice-marquee').props.accessibilityHint).toBe('Scrolls from right to left');
    fireEvent.press(screen.getByTestId('language-continue'));
    await waitFor(() => expect(mockSetLocale).toHaveBeenCalledWith('en'));
    expect(mockReplace).toHaveBeenCalledWith('/onboarding');
  });

  it('keeps Arabic content and its forward arrow right-to-left', () => {
    const screen = render(<LanguageScreen />);
    const arabicContent = screen.getByTestId('language-ar-content');
    expect(StyleSheet.flatten(arabicContent.props.style)).toMatchObject({ direction: 'rtl', alignItems: 'center', justifyContent: 'space-evenly' });
    expect(arabicContent.props.children.map((child: { props: { testID?: string } }) => child.props.testID)).toEqual(['language-ar-preview', undefined, 'language-ar-art']);
    expect(StyleSheet.flatten(screen.getByTestId('language-ar-art').props.style)).toMatchObject({ width: 80, height: 80, transform: [{ translateX: 6 }] });
    expect(StyleSheet.flatten(screen.getByText('العربية').props.style)).toMatchObject({ fontSize: 43, lineHeight: 52 });
    expect(screen.getByText('متابعة')).toBeTruthy();
    expect(StyleSheet.flatten(screen.getByTestId('language-continue-text').props.style)).toMatchObject({ fontSize: 32 });
    expect(screen.getByTestId('language-continue-arrow').props.children).toBe('←');
    expect(screen.getByTestId('language-notice-icon').props.source).toBeTruthy();
    expect(screen.getByTestId('language-notice-text').props.numberOfLines).toBe(1);
    expect(StyleSheet.flatten(screen.getByTestId('language-notice-text').props.style)).toMatchObject({ fontSize: 20, lineHeight: 30 });
    expect(screen.getByTestId('language-notice-marquee').props.accessibilityHint).toBe('Scrolls from left to right');
    expect(StyleSheet.flatten(screen.getByTestId('language-notice-viewport').props.style)).toMatchObject({ overflow: 'hidden' });
    expect(StyleSheet.flatten(screen.getByTestId('language-notice-marquee').props.style)).toMatchObject({ position: 'absolute' });
    fireEvent(screen.getByTestId('language-notice-viewport'), 'layout', { nativeEvent: { layout: { width: 140 } } });
    fireEvent(screen.getByTestId('language-notice-measure'), 'textLayout', { nativeEvent: { lines: [{ width: 280 }] } });
    expect(StyleSheet.flatten(screen.getByTestId('language-notice-marquee').props.style)).toMatchObject({ width: 912 });
  });

  it('preserves the recovered single-canvas animation transform order', () => {
    const screen = render(<LanguageScreen />);
    const chaseStyle = StyleSheet.flatten(screen.getByTestId('saudi-burger-chase').props.style);
    const transform = chaseStyle.transform;
    expect(transform.map((entry: object) => Object.keys(entry)[0])).toEqual(['translateX', 'translateY', 'translateY', 'scale', 'scaleX']);
    expect(chaseStyle.direction).toBe('ltr');
    expect(StyleSheet.flatten(screen.getByTestId('saudi-vector-runner').props.style).direction).toBe('ltr');
    expect(StyleSheet.flatten(screen.getByTestId('burger-vector-runner').props.style).direction).toBe('ltr');
    expect(StyleSheet.flatten(screen.getByTestId('burger-arm-left').props.style).transform.map((entry: object) => Object.keys(entry)[0])).toEqual(['translateX', 'rotate']);
    expect(screen.queryByTestId('saudi-burger-chase-scale')).toBeNull();
    expect(screen.queryByTestId('saudi-burger-chase-facing')).toBeNull();
  });

  it.each([[0.9, 1], [0.1, -1]])('faces correctly for either randomized travel direction', (randomValue, expectedFacing) => {
    const random = jest.spyOn(Math, 'random').mockReturnValue(randomValue);
    const screen = render(<LanguageScreen />);
    const transform = StyleSheet.flatten(screen.getByTestId('saudi-burger-chase').props.style).transform;
    const facing = transform[transform.length - 1].scaleX;
    expect(facing).toBe(expectedFacing);
    screen.unmount();
    random.mockRestore();
  });

  it('starts a rightward run with the complete chase group outside the left edge', () => {
    const random = jest.spyOn(Math, 'random').mockReturnValue(0.9);
    const screen = render(<LanguageScreen />);
    const transform = StyleSheet.flatten(screen.getByTestId('saudi-burger-chase').props.style).transform;
    expect(transform[0].translateX).toBeLessThanOrEqual(-206);
    screen.unmount();
    random.mockRestore();
  });
});
