import { describe, expect, it } from '@jest/globals';
import { render } from '@testing-library/react-native';
import { StyleSheet } from 'react-native';
import { AppText } from './AppText';

describe('AppText', () => {
  it('always applies Sada-Regular to Arabic text', () => {
    const screen = render(<AppText style={{ fontFamily: 'System', fontWeight: '700' }}>النص العربي</AppText>);
    expect(StyleSheet.flatten(screen.getByText('النص العربي').props.style)).toMatchObject({ fontFamily: 'SadaRegular', fontWeight: 'normal' });
  });

  it('always applies Girls Marks to English text', () => {
    const screen = render(<AppText style={{ fontFamily: 'System', fontWeight: '700' }}>English text</AppText>);
    expect(StyleSheet.flatten(screen.getByText('English text').props.style)).toMatchObject({ fontFamily: 'GirlsMarks', fontWeight: 'normal' });
  });
});
