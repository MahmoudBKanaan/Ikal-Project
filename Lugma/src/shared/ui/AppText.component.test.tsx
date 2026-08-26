import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { render } from '@testing-library/react-native';
import { StyleSheet } from 'react-native';
import { AppText } from './AppText';

let mockLocale: 'ar' | 'en' = 'en';
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));

describe('AppText', () => {
  beforeEach(() => {
    mockLocale = 'en';
  });
  it('always applies Sada-Regular to Arabic text', () => {
    const screen = render(
      <AppText style={{ fontFamily: 'System', fontWeight: '700' }}>
        النص العربي
      </AppText>,
    );
    expect(
      StyleSheet.flatten(screen.getByText('النص العربي').props.style),
    ).toMatchObject({ fontFamily: 'SadaRegular', fontWeight: 'normal' });
  });

  it('always applies Girls Marks to English text', () => {
    const screen = render(
      <AppText style={{ fontFamily: 'System', fontWeight: '700' }}>
        English text
      </AppText>,
    );
    expect(
      StyleSheet.flatten(screen.getByText('English text').props.style),
    ).toMatchObject({ fontFamily: 'GirlsMarks', fontWeight: 'normal' });
  });

  it('detects Arabic inside nested text content', () => {
    const screen = render(
      <AppText testID="nested-arabic">
        <AppText>النص العربي</AppText>
      </AppText>,
    );
    expect(
      StyleSheet.flatten(screen.getByTestId('nested-arabic').props.style),
    ).toMatchObject({ fontFamily: 'SadaRegular' });
  });

  it('normalizes English-version text to LTR left alignment while preserving centers', () => {
    const screen = render(
      <>
        <AppText testID="right" style={{ textAlign: 'right' }}>
          Right
        </AppText>
        <AppText testID="center" style={{ textAlign: 'center' }}>
          Center
        </AppText>
      </>,
    );
    expect(
      StyleSheet.flatten(screen.getByTestId('right').props.style),
    ).toMatchObject({
      textAlign: 'left',
      writingDirection: 'ltr',
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('center').props.style),
    ).toMatchObject({
      textAlign: 'center',
      writingDirection: 'ltr',
    });
  });

  it('does not alter Arabic-version alignment', () => {
    mockLocale = 'ar';
    const screen = render(
      <AppText
        testID="arabic-direction"
        style={{ textAlign: 'right', writingDirection: 'rtl' }}
      >
        نص عربي
      </AppText>,
    );
    expect(
      StyleSheet.flatten(screen.getByTestId('arabic-direction').props.style),
    ).toMatchObject({
      textAlign: 'right',
      writingDirection: 'rtl',
    });
  });
});
