import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { render } from '@testing-library/react-native';
import { StyleSheet } from 'react-native';

import { AppTextInput } from './AppTextInput';

let mockLocale: 'ar' | 'en' = 'en';
jest.mock('@/shared/i18n', () => ({ getLocale: () => mockLocale }));

describe('AppTextInput', () => {
  beforeEach(() => {
    mockLocale = 'en';
  });
  it('uses Sada-Regular when the input contains Arabic content', () => {
    const screen = render(
      <AppTextInput
        testID="arabic-input"
        value="نص عربي"
        style={{ fontFamily: 'System' }}
      />,
    );
    expect(
      StyleSheet.flatten(screen.getByTestId('arabic-input').props.style),
    ).toMatchObject({
      fontFamily: 'SadaRegular',
      fontWeight: 'normal',
    });
  });

  it('uses Sada-Regular for an Arabic placeholder before typing begins', () => {
    const screen = render(
      <AppTextInput testID="arabic-placeholder" placeholder="اكتب هنا" />,
    );
    expect(
      StyleSheet.flatten(screen.getByTestId('arabic-placeholder').props.style),
    ).toMatchObject({
      fontFamily: 'SadaRegular',
    });
  });

  it('normalizes English-version inputs to LTR left alignment while preserving centers', () => {
    const screen = render(
      <>
        <AppTextInput testID="right-input" style={{ textAlign: 'right' }} />
        <AppTextInput testID="center-input" style={{ textAlign: 'center' }} />
      </>,
    );
    expect(
      StyleSheet.flatten(screen.getByTestId('right-input').props.style),
    ).toMatchObject({
      textAlign: 'left',
      writingDirection: 'ltr',
    });
    expect(
      StyleSheet.flatten(screen.getByTestId('center-input').props.style),
    ).toMatchObject({
      textAlign: 'center',
      writingDirection: 'ltr',
    });
  });

  it('does not alter Arabic-version input alignment', () => {
    mockLocale = 'ar';
    const screen = render(
      <AppTextInput
        testID="arabic-direction-input"
        style={{ textAlign: 'right', writingDirection: 'rtl' }}
      />,
    );
    expect(
      StyleSheet.flatten(
        screen.getByTestId('arabic-direction-input').props.style,
      ),
    ).toMatchObject({ textAlign: 'right', writingDirection: 'rtl' });
  });
});
