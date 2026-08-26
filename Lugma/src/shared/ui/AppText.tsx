import { Children, isValidElement, type ReactNode } from 'react';
import { StyleSheet, Text as NativeText, type TextProps } from 'react-native';
import { APP_FONT_FAMILIES, containsArabicText } from './typography';
import { isEnglishLayout } from './layout-direction';

function containsArabic(value: ReactNode): boolean {
  return Children.toArray(value).some((child) => {
    if (containsArabicText(child)) return true;
    if (!isValidElement<{ children?: ReactNode }>(child)) return false;
    return containsArabic(child.props.children);
  });
}

export function AppText({ children, style, ...props }: TextProps) {
  const languageStyle = containsArabic(children)
    ? styles.arabic
    : styles.english;
  const englishDirectionStyle = isEnglishLayout()
    ? StyleSheet.flatten(style)?.textAlign === 'center'
      ? styles.englishCentered
      : styles.englishLeft
    : undefined;
  return (
    <NativeText
      {...props}
      style={[style, languageStyle, englishDirectionStyle]}
    >
      {children}
    </NativeText>
  );
}

const styles = StyleSheet.create({
  english: { fontFamily: APP_FONT_FAMILIES.latin, fontWeight: 'normal' },
  arabic: { fontFamily: APP_FONT_FAMILIES.arabic, fontWeight: 'normal' },
  englishLeft: { textAlign: 'left', writingDirection: 'ltr' },
  englishCentered: { textAlign: 'center', writingDirection: 'ltr' },
});
