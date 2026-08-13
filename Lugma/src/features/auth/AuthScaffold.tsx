import type { PropsWithChildren, ReactNode } from 'react';
import type { ImageSourcePropType, TextInputProps } from 'react-native';
import {
  ActivityIndicator,
  Image,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  TextInput,
  View,
} from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import type { AppLocale } from '@/shared/i18n';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { authAssets } from './assets';

export const authColors = {
  green: '#08764F',
  panel: 'rgba(229, 240, 234, 0.94)',
  cream: '#FFFCF7',
  coral: '#FF5E4E',
} as const;

export const authShadow = {
  shadowColor: '#18251E',
  shadowOffset: { width: 0, height: 5 },
  shadowOpacity: 0.3,
  shadowRadius: 7,
  elevation: 7,
} as const;

export function AuthPage({ locale, background, children }: PropsWithChildren<{ locale: AppLocale; background: ImageSourcePropType }>) {
  return <ScreenBackground source={background}>
    <KeyboardAvoidingView style={styles.flex} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
      <ScrollView keyboardShouldPersistTaps="handled" bounces={false} contentContainerStyle={styles.page}>
        <Image
          accessibilityLabel={locale === 'ar' ? 'لقمة' : 'Luqma'}
          source={locale === 'ar' ? authAssets.logoArabic : authAssets.logoEnglish}
          resizeMode="contain"
          style={styles.logo}
        />
        {children}
      </ScrollView>
    </KeyboardAvoidingView>
  </ScreenBackground>;
}

export function AuthPanel({ children }: PropsWithChildren) {
  return <View style={styles.panel}>{children}</View>;
}

interface AuthFieldProps extends TextInputProps {
  icon: ImageSourcePropType;
  iconScale?: number;
  locale: AppLocale;
  error?: boolean;
  action?: ReactNode;
  persistentPlaceholder?: boolean;
}

export function AuthField({ icon, iconScale = 1, locale, error, action, persistentPlaceholder = false, style, ...inputProps }: AuthFieldProps) {
  const fieldTestID = inputProps.testID ? `${inputProps.testID}-field` : undefined;
  const iconTestID = inputProps.testID ? `${inputProps.testID}-icon` : undefined;
  const placeholderTestID = inputProps.testID ? `${inputProps.testID}-placeholder` : undefined;
  const showPersistentPlaceholder = persistentPlaceholder && !String(inputProps.value ?? '');
  const input = <TextInput
    {...inputProps}
    placeholder={persistentPlaceholder ? undefined : inputProps.placeholder}
    placeholderTextColor="#08764F"
    style={[
      styles.input,
      locale === 'ar' ? styles.inputArabic : styles.inputEnglish,
      style,
    ]}
  />;
  return <View testID={fieldTestID} accessibilityLabel={error ? 'invalid' : undefined} style={[styles.field, error && styles.fieldError]}>
    <Image testID={iconTestID} source={icon} resizeMode="contain" style={[styles.fieldIcon, iconScale !== 1 && { transform: [{ scale: iconScale }] }]} />
    {action}
    {persistentPlaceholder ? <View style={styles.inputSlot}>{showPersistentPlaceholder ? <Text testID={placeholderTestID} pointerEvents="none" style={[styles.persistentPlaceholder, locale === 'ar' ? styles.inputArabic : styles.inputEnglish]}>{inputProps.placeholder}</Text> : null}{input}</View> : input}
  </View>;
}

export function PrimaryButton({ label, busy, onPress, testID }: { label: string; busy?: boolean; onPress(): void; testID?: string }) {
  return <Pressable
    accessibilityRole="button"
    accessibilityState={{ disabled: busy }}
    disabled={busy}
    onPress={onPress}
    testID={testID}
    style={({ pressed }) => [styles.primary, pressed && styles.pressed]}
  >
    {busy ? <ActivityIndicator color="white" /> : <Text style={styles.primaryText}>{label}</Text>}
  </Pressable>;
}

export function SecondaryButton({ label, onPress, testID }: { label: string; onPress(): void; testID?: string }) {
  return <Pressable accessibilityRole="button" onPress={onPress} testID={testID} style={({ pressed }) => [styles.secondary, pressed && styles.pressed]}>
    <Text style={styles.secondaryText}>{label}</Text>
  </Pressable>;
}

export function Divider({ label }: { label: string }) {
  return <View style={styles.divider}><View style={styles.line} /><Text style={styles.dividerText}>{label}</Text><View style={styles.line} /></View>;
}

export function SocialButtons({ google, apple, large = false, onUnavailable }: { google: ImageSourcePropType; apple: ImageSourcePropType; large?: boolean; onUnavailable(provider: 'Google' | 'Apple'): void }) {
  return <View testID="social-buttons-row" style={[styles.socialRow, large && styles.socialRowArabic]}>
    <Pressable testID="social-google" accessibilityLabel="Google" accessibilityRole="button" onPress={() => onUnavailable('Google')} style={[styles.socialButton, large && styles.socialButtonLarge]}>
      <Image source={google} resizeMode="contain" style={styles.socialImage} />
    </Pressable>
    <Pressable testID="social-apple" accessibilityLabel="Apple" accessibilityRole="button" onPress={() => onUnavailable('Apple')} style={[styles.socialButton, large && styles.socialButtonLarge]}>
      <Image source={apple} resizeMode="contain" style={styles.socialImage} />
    </Pressable>
  </View>;
}

export function GuestButton({ icon, label, matchSocialWidth = false, onPress }: { icon: ImageSourcePropType; label: string; matchSocialWidth?: boolean; onPress(): void }) {
  return <Pressable accessibilityRole="button" onPress={onPress} testID="guest-button" style={({ pressed }) => [styles.guest, matchSocialWidth && styles.guestSocialWidth, pressed && styles.pressed]}>
    <Image testID="guest-button-icon" source={icon} resizeMode="contain" style={styles.guestIcon} />
    <Text style={styles.guestText}>{label}</Text>
  </Pressable>;
}

export function SecurityNotice({ icon, label }: { icon: ImageSourcePropType; label: string }) {
  return <View style={styles.security}><Image source={icon} resizeMode="contain" style={styles.securityIcon} /><Text style={styles.securityText}>{label}</Text></View>;
}

export function StatusMessage({ children, error = false, testID }: PropsWithChildren<{ error?: boolean; testID?: string }>) {
  if (!children) return null;
  return <Text accessibilityRole={error ? 'alert' : 'text'} testID={testID} style={[styles.status, error && styles.statusError]}>{children}</Text>;
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  page: { flexGrow: 1, alignItems: 'center', paddingTop: 10, paddingBottom: 24 },
  logo: { width: '58%', height: 190, marginBottom: -6 },
  panel: { width: '90%', maxWidth: 520, paddingHorizontal: 22, paddingTop: 17, paddingBottom: 18, borderRadius: 42, backgroundColor: authColors.panel, gap: 12, ...authShadow },
  field: { minHeight: 66, borderRadius: 31, paddingHorizontal: 17, backgroundColor: authColors.cream, direction: 'ltr', flexDirection: 'row', alignItems: 'center', gap: 9, ...authShadow },
  fieldError: { borderWidth: 1.5, borderColor: authColors.coral },
  fieldIcon: { width: 47, height: 47 },
  inputSlot: { flex: 1, minWidth: 0, alignSelf: 'stretch', justifyContent: 'center' },
  input: { flex: 1, minWidth: 0, color: authColors.green, fontSize: 22, paddingVertical: 8 },
  persistentPlaceholder: { position: 'absolute', left: 0, right: 0, zIndex: 1, color: authColors.green, fontSize: 22 },
  inputArabic: { fontFamily: 'SadaRegular', textAlign: 'right', writingDirection: 'rtl' },
  inputEnglish: { fontFamily: 'GirlsMarks', textAlign: 'left', writingDirection: 'ltr', fontSize: 19 },
  primary: { minHeight: 67, borderRadius: 33, backgroundColor: authColors.green, alignItems: 'center', justifyContent: 'center', paddingHorizontal: 18, ...authShadow },
  primaryText: { color: 'white', fontSize: 27, textAlign: 'center' },
  secondary: { minHeight: 62, borderRadius: 31, backgroundColor: '#E8F1EC', alignItems: 'center', justifyContent: 'center', paddingHorizontal: 18, ...authShadow },
  secondaryText: { color: authColors.green, fontSize: 25, textAlign: 'center' },
  divider: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  line: { flex: 1, height: 4, borderRadius: 2, backgroundColor: authColors.green },
  dividerText: { color: authColors.green, fontSize: 19, textAlign: 'center' },
  socialRow: { flexDirection: 'row', justifyContent: 'center', gap: 14 },
  socialRowArabic: { alignSelf: 'center', width: '96.2%', gap: 11.2 },
  socialButton: { width: '39%', aspectRatio: 1.52 },
  socialButtonLarge: { width: 'auto', flex: 1 },
  socialImage: { width: '100%', height: '100%' },
  guest: { minHeight: 82, maxWidth: '74%', alignSelf: 'center', borderRadius: 29, paddingHorizontal: 18, backgroundColor: authColors.cream, direction: 'ltr', flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 13, ...authShadow },
  guestSocialWidth: { width: '76.96%', maxWidth: '76.96%' },
  guestIcon: { width: 62, height: 62 },
  guestText: { color: authColors.green, fontSize: 30 },
  security: { minHeight: 47, alignSelf: 'center', maxWidth: '92%', borderRadius: 20, backgroundColor: authColors.cream, paddingHorizontal: 14, flexDirection: 'row', alignItems: 'center', gap: 8, ...authShadow },
  securityIcon: { width: 37, height: 37 },
  securityText: { flexShrink: 1, color: authColors.green, fontSize: 15, textAlign: 'center' },
  status: { color: authColors.green, fontSize: 16, textAlign: 'center' },
  statusError: { color: '#B32727' },
  pressed: { opacity: 0.82, transform: [{ scale: 0.99 }] },
});
