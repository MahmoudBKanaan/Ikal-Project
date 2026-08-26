import {
  TextInput as NativeTextInput,
  StyleSheet,
  type TextInputProps,
} from 'react-native';
import { APP_FONT_FAMILIES, containsArabicText } from './typography';
import { isEnglishLayout } from './layout-direction';

export function AppTextInput({
  style,
  value,
  defaultValue,
  placeholder,
  ...props
}: TextInputProps) {
  const declaredFont = StyleSheet.flatten(style)?.fontFamily;
  const usesArabic =
    declaredFont === APP_FONT_FAMILIES.arabic ||
    containsArabicText([value, defaultValue, placeholder]);
  const englishDirectionStyle = isEnglishLayout()
    ? StyleSheet.flatten(style)?.textAlign === 'center'
      ? styles.englishCentered
      : styles.englishLeft
    : undefined;
  return (
    <NativeTextInput
      {...props}
      value={value}
      defaultValue={defaultValue}
      placeholder={placeholder}
      style={[
        style,
        usesArabic ? styles.arabic : styles.latin,
        englishDirectionStyle,
      ]}
    />
  );
}

const styles = StyleSheet.create({
  arabic: { fontFamily: APP_FONT_FAMILIES.arabic, fontWeight: 'normal' },
  latin: { fontFamily: APP_FONT_FAMILIES.latin, fontWeight: 'normal' },
  englishLeft: { textAlign: 'left', writingDirection: 'ltr' },
  englishCentered: { textAlign: 'center', writingDirection: 'ltr' },
});
