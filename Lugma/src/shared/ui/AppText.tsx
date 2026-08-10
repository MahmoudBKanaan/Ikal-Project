import { Children, type ReactNode } from 'react';
import { StyleSheet, Text as NativeText, type TextProps } from 'react-native';

function containsArabic(value: ReactNode): boolean {
  return Children.toArray(value).some(child =>
    typeof child === 'string' || typeof child === 'number'
      ? /[\u0600-\u06ff\u0750-\u077f\u08a0-\u08ff]/.test(String(child))
      : false,
  );
}

export function AppText({ children, style, ...props }: TextProps) {
  const languageStyle = containsArabic(children) ? styles.arabic : styles.english;
  return <NativeText {...props} style={[style, languageStyle]}>{children}</NativeText>;
}

const styles = StyleSheet.create({
  english: { fontFamily: 'GirlsMarks', fontWeight: 'normal' },
  arabic: { fontFamily: 'SadaRegular', fontWeight: 'normal' },
});
