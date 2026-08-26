import {
  useEffect,
  useState,
  type PropsWithChildren,
  type ReactNode,
} from 'react';
import type {
  ImageSourcePropType,
  StyleProp,
  TextInputProps,
  TextStyle,
} from 'react-native';
import {
  ActivityIndicator,
  Animated,
  Easing,
  Image,
  KeyboardAvoidingView,
  Modal,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  View,
} from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { AppTextInput as TextInput } from '@/shared/ui/AppTextInput';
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

export function AuthPage({
  locale,
  background,
  children,
}: PropsWithChildren<{ locale: AppLocale; background: ImageSourcePropType }>) {
  return (
    <ScreenBackground source={background}>
      <KeyboardAvoidingView
        style={styles.flex}
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      >
        <ScrollView
          keyboardShouldPersistTaps="handled"
          bounces={false}
          contentContainerStyle={styles.page}
        >
          <Image
            accessibilityLabel={locale === 'ar' ? 'لقمة' : 'Luqma'}
            source={
              locale === 'ar' ? authAssets.logoArabic : authAssets.logoEnglish
            }
            resizeMode="contain"
            style={styles.logo}
          />
          {children}
        </ScrollView>
      </KeyboardAvoidingView>
    </ScreenBackground>
  );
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

export function AuthField({
  icon,
  iconScale = 1,
  locale,
  error,
  action,
  persistentPlaceholder = false,
  style,
  ...inputProps
}: AuthFieldProps) {
  const fieldTestID = inputProps.testID
    ? `${inputProps.testID}-field`
    : undefined;
  const iconTestID = inputProps.testID
    ? `${inputProps.testID}-icon`
    : undefined;
  const placeholderTestID = inputProps.testID
    ? `${inputProps.testID}-placeholder`
    : undefined;
  const showPersistentPlaceholder =
    persistentPlaceholder && !String(inputProps.value ?? '');
  const showEnglishPlaceholder =
    locale === 'en' &&
    !String(inputProps.value ?? inputProps.defaultValue ?? '');
  const input = (
    <TextInput
      {...inputProps}
      placeholder={persistentPlaceholder ? undefined : inputProps.placeholder}
      placeholderTextColor="#08764F"
      style={[
        styles.input,
        locale === 'ar' ? styles.inputArabic : styles.inputEnglish,
        style,
        showEnglishPlaceholder && styles.inputEnglishPlaceholder,
      ]}
    />
  );
  const iconElement = (
    <Image
      testID={iconTestID}
      source={icon}
      resizeMode="contain"
      style={[
        styles.fieldIcon,
        iconScale !== 1 && { transform: [{ scale: iconScale }] },
      ]}
    />
  );
  const inputContent = persistentPlaceholder ? (
    <View style={styles.inputSlot}>
      {showPersistentPlaceholder ? (
        <Text
          testID={placeholderTestID}
          pointerEvents="none"
          style={[
            styles.persistentPlaceholder,
            locale === 'ar' ? styles.inputArabic : styles.inputEnglish,
          ]}
        >
          {inputProps.placeholder}
        </Text>
      ) : null}
      {input}
    </View>
  ) : (
    input
  );
  return (
    <View
      testID={fieldTestID}
      accessibilityLabel={error ? 'invalid' : undefined}
      style={[styles.field, error && styles.fieldError]}
    >
      {locale === 'en' ? inputContent : iconElement}
      {action}
      {locale === 'en' ? iconElement : inputContent}
    </View>
  );
}

export function PrimaryButton({
  label,
  busy,
  onPress,
  testID,
  labelStyle,
}: {
  label: string;
  busy?: boolean;
  onPress(): void;
  testID?: string;
  labelStyle?: StyleProp<TextStyle>;
}) {
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityState={{ disabled: busy }}
      disabled={busy}
      onPress={onPress}
      testID={testID}
      style={({ pressed }) => [styles.primary, pressed && styles.pressed]}
    >
      {busy ? (
        <ActivityIndicator color="white" />
      ) : (
        <Text style={[styles.primaryText, labelStyle]}>{label}</Text>
      )}
    </Pressable>
  );
}

export function SecondaryButton({
  label,
  onPress,
  testID,
  labelStyle,
}: {
  label: string;
  onPress(): void;
  testID?: string;
  labelStyle?: StyleProp<TextStyle>;
}) {
  return (
    <Pressable
      accessibilityRole="button"
      onPress={onPress}
      testID={testID}
      style={({ pressed }) => [styles.secondary, pressed && styles.pressed]}
    >
      <Text style={[styles.secondaryText, labelStyle]}>{label}</Text>
    </Pressable>
  );
}

export function Divider({ label }: { label: string }) {
  return (
    <View style={styles.divider}>
      <View style={styles.line} />
      <Text style={styles.dividerText}>{label}</Text>
      <View style={styles.line} />
    </View>
  );
}

export function SocialButtons({
  google,
  apple,
  locale,
  large = false,
  onUnavailable,
}: {
  google: ImageSourcePropType;
  apple: ImageSourcePropType;
  locale: AppLocale;
  large?: boolean;
  onUnavailable(provider: 'Google' | 'Apple'): void;
}) {
  return (
    <View
      testID="social-buttons-row"
      style={[styles.socialRow, large && styles.socialRowArabic]}
    >
      <Pressable
        testID="social-google"
        accessibilityLabel="Google"
        accessibilityRole="button"
        onPress={() => onUnavailable('Google')}
        style={[
          styles.socialButton,
          locale === 'en' && styles.socialButtonEnglishLarge,
          large && styles.socialButtonLarge,
        ]}
      >
        <Image
          source={google}
          resizeMode="contain"
          style={styles.socialImage}
        />
      </Pressable>
      <Pressable
        testID="social-apple"
        accessibilityLabel="Apple"
        accessibilityRole="button"
        onPress={() => onUnavailable('Apple')}
        style={[
          styles.socialButton,
          locale === 'en' && styles.socialButtonEnglishLarge,
          large && styles.socialButtonLarge,
        ]}
      >
        <Image source={apple} resizeMode="contain" style={styles.socialImage} />
      </Pressable>
    </View>
  );
}

export function AuthNoticeModal({
  visible,
  locale,
  title,
  message,
  onClose,
}: {
  visible: boolean;
  locale: AppLocale;
  title: string;
  message: string;
  onClose(): void;
}) {
  const rtl = locale === 'ar';
  return (
    <Modal
      animationType="fade"
      transparent
      visible={visible}
      onRequestClose={onClose}
    >
      <Pressable
        testID="auth-notice-backdrop"
        accessibilityRole="button"
        accessibilityLabel={rtl ? 'إغلاق' : 'Close'}
        onPress={onClose}
        style={styles.noticeBackdrop}
      >
        <Pressable
          testID="auth-notice-card"
          accessibilityRole="alert"
          onPress={(event) => event.stopPropagation()}
          style={styles.noticeCard}
        >
          <View style={styles.noticeMark} />
          <Text style={[styles.noticeTitle, rtl && styles.noticeTextRtl]}>
            {title}
          </Text>
          <Text style={[styles.noticeMessage, rtl && styles.noticeTextRtl]}>
            {message}
          </Text>
          <Pressable
            testID="auth-notice-close"
            accessibilityRole="button"
            onPress={onClose}
            style={styles.noticeClose}
          >
            <Text style={styles.noticeCloseText}>{rtl ? 'حسناً' : 'OK'}</Text>
          </Pressable>
        </Pressable>
      </Pressable>
    </Modal>
  );
}

export function GuestButton({
  icon,
  label,
  locale,
  matchSocialWidth = false,
  onPress,
}: {
  icon: ImageSourcePropType;
  label: string;
  locale: AppLocale;
  matchSocialWidth?: boolean;
  onPress(): void;
}) {
  const iconElement = (
    <Image
      testID="guest-button-icon"
      source={icon}
      resizeMode="contain"
      style={styles.guestIcon}
    />
  );
  const labelElement = (
    <Text
      testID="guest-button-text"
      style={[styles.guestText, locale === 'en' && styles.guestTextEnglish]}
    >
      {label}
    </Text>
  );
  return (
    <Pressable
      accessibilityRole="button"
      onPress={onPress}
      testID="guest-button"
      style={({ pressed }) => [
        styles.guest,
        matchSocialWidth && styles.guestSocialWidth,
        pressed && styles.pressed,
      ]}
    >
      {locale === 'en' ? labelElement : iconElement}
      {locale === 'en' ? iconElement : labelElement}
    </Pressable>
  );
}

const SECURITY_MARQUEE_GAP = 28;
const SECURITY_MARQUEE_SPEED = 32;

function SecurityNoticeMarquee({ label }: { label: string }) {
  const [offset] = useState(() => new Animated.Value(0));
  const [viewportWidth, setViewportWidth] = useState(0);
  const [textWidth, setTextWidth] = useState(0);
  const cycleWidth = textWidth + SECURITY_MARQUEE_GAP;
  const copyCount =
    textWidth > 0 ? Math.max(4, Math.ceil(viewportWidth / cycleWidth) + 3) : 4;

  useEffect(() => {
    offset.stopAnimation();
    if (viewportWidth <= 0 || textWidth <= 0) {
      offset.setValue(0);
      return;
    }
    offset.setValue(0);
    const animation = Animated.loop(
      Animated.timing(offset, {
        toValue: -cycleWidth,
        duration: Math.max(
          4_000,
          Math.round((cycleWidth / SECURITY_MARQUEE_SPEED) * 1_000),
        ),
        easing: Easing.linear,
        useNativeDriver: true,
      }),
    );
    animation.start();
    return () => animation.stop();
  }, [cycleWidth, offset, textWidth, viewportWidth]);

  return (
    <View
      accessible
      accessibilityLabel={label}
      accessibilityHint="Scrolls continuously from right to left"
      onLayout={(event) =>
        setViewportWidth(Math.ceil(event.nativeEvent.layout.width))
      }
      style={styles.securityViewport}
      testID="security-notice-viewport"
    >
      <Text
        accessible={false}
        numberOfLines={1}
        onTextLayout={(event) =>
          setTextWidth(Math.ceil(event.nativeEvent.lines[0]?.width ?? 0))
        }
        style={[styles.securityText, styles.securityTextMeasure]}
        testID="security-notice-measure"
      >
        {label}
      </Text>
      <Animated.View
        renderToHardwareTextureAndroid
        shouldRasterizeIOS
        style={[
          styles.securityMarquee,
          {
            width: cycleWidth * copyCount,
            transform: [{ translateX: offset }],
          },
        ]}
        testID="security-notice-marquee"
      >
        {Array.from({ length: copyCount }, (_, index) => (
          <View key={index} style={{ width: cycleWidth }}>
            <Text
              accessible={false}
              numberOfLines={1}
              style={[styles.securityText, { width: textWidth }]}
              testID={index === 0 ? 'security-notice-text' : undefined}
            >
              {label}
            </Text>
          </View>
        ))}
      </Animated.View>
    </View>
  );
}

export function SecurityNotice({
  icon,
  label,
  locale,
}: {
  icon: ImageSourcePropType;
  label: string;
  locale: AppLocale;
}) {
  return (
    <View style={[styles.security, locale === 'en' && styles.securityEnglish]}>
      <Image source={icon} resizeMode="contain" style={styles.securityIcon} />
      {locale === 'en' ? (
        <SecurityNoticeMarquee label={label} />
      ) : (
        <Text testID="security-notice-static-text" style={styles.securityText}>
          {label}
        </Text>
      )}
    </View>
  );
}

export function StatusMessage({
  children,
  error = false,
  testID,
}: PropsWithChildren<{ error?: boolean; testID?: string }>) {
  if (!children) return null;
  return (
    <Text
      accessibilityRole={error ? 'alert' : 'text'}
      testID={testID}
      style={[styles.status, error && styles.statusError]}
    >
      {children}
    </Text>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  page: {
    flexGrow: 1,
    alignItems: 'center',
    paddingTop: 10,
    paddingBottom: 24,
  },
  logo: { width: '58%', height: 190, marginBottom: -6 },
  panel: {
    width: '90%',
    maxWidth: 520,
    paddingHorizontal: 22,
    paddingTop: 17,
    paddingBottom: 18,
    borderRadius: 42,
    backgroundColor: authColors.panel,
    gap: 12,
    ...authShadow,
  },
  field: {
    minHeight: 66,
    borderRadius: 31,
    paddingHorizontal: 17,
    backgroundColor: authColors.cream,
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 9,
    ...authShadow,
  },
  fieldError: { borderWidth: 1.5, borderColor: authColors.coral },
  fieldIcon: { width: 47, height: 47 },
  inputSlot: {
    flex: 1,
    minWidth: 0,
    alignSelf: 'stretch',
    justifyContent: 'center',
  },
  input: {
    flex: 1,
    minWidth: 0,
    color: authColors.green,
    fontSize: 22,
    paddingVertical: 8,
  },
  persistentPlaceholder: {
    position: 'absolute',
    left: 0,
    right: 0,
    zIndex: 1,
    color: authColors.green,
    fontSize: 22,
  },
  inputArabic: {
    fontFamily: 'SadaRegular',
    textAlign: 'right',
    writingDirection: 'rtl',
  },
  inputEnglish: {
    fontFamily: 'GirlsMarks',
    textAlign: 'left',
    writingDirection: 'ltr',
    fontSize: 19,
  },
  inputEnglishPlaceholder: {
    fontSize: 12.35,
  },
  primary: {
    minHeight: 67,
    borderRadius: 33,
    backgroundColor: authColors.green,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 18,
    ...authShadow,
  },
  primaryText: { color: 'white', fontSize: 27, textAlign: 'center' },
  secondary: {
    minHeight: 62,
    borderRadius: 31,
    backgroundColor: '#E8F1EC',
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 18,
    ...authShadow,
  },
  secondaryText: { color: authColors.green, fontSize: 25, textAlign: 'center' },
  divider: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  line: {
    flex: 1,
    height: 4,
    borderRadius: 2,
    backgroundColor: authColors.green,
  },
  dividerText: { color: authColors.green, fontSize: 19, textAlign: 'center' },
  socialRow: { flexDirection: 'row', justifyContent: 'center', gap: 14 },
  socialRowArabic: { alignSelf: 'center', width: '96.2%', gap: 11.2 },
  socialButton: { width: '39%', aspectRatio: 1.52 },
  socialButtonEnglishLarge: { width: '46.8%' },
  socialButtonLarge: { width: 'auto', flex: 1 },
  socialImage: { width: '100%', height: '100%' },
  guest: {
    minHeight: 82,
    maxWidth: '74%',
    alignSelf: 'center',
    borderRadius: 29,
    paddingHorizontal: 18,
    backgroundColor: authColors.cream,
    direction: 'ltr',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 13,
    ...authShadow,
  },
  guestSocialWidth: { width: '76.96%', maxWidth: '76.96%' },
  guestIcon: { width: 62, height: 62 },
  guestText: { color: authColors.green, fontSize: 30 },
  guestTextEnglish: { fontSize: 24, textAlign: 'left' },
  security: {
    minHeight: 47,
    alignSelf: 'center',
    maxWidth: '92%',
    borderRadius: 20,
    backgroundColor: authColors.cream,
    paddingHorizontal: 14,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    ...authShadow,
  },
  securityEnglish: { width: '92%', overflow: 'hidden' },
  securityIcon: { width: 37, height: 37 },
  securityText: {
    flexShrink: 1,
    color: authColors.green,
    fontSize: 15,
    textAlign: 'center',
  },
  securityViewport: {
    flex: 1,
    minWidth: 0,
    height: 30,
    overflow: 'hidden',
    justifyContent: 'center',
  },
  securityMarquee: {
    position: 'absolute',
    left: 0,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
  },
  securityTextMeasure: {
    position: 'absolute',
    width: 1_000,
    opacity: 0,
  },
  status: { color: authColors.green, fontSize: 16, textAlign: 'center' },
  statusError: { color: '#B32727' },
  noticeBackdrop: {
    flex: 1,
    padding: 24,
    backgroundColor: 'rgba(8, 50, 35, 0.42)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  noticeCard: {
    width: '100%',
    maxWidth: 410,
    paddingHorizontal: 24,
    paddingTop: 26,
    paddingBottom: 22,
    borderRadius: 34,
    backgroundColor: '#E5F0EA',
    alignItems: 'center',
    ...authShadow,
    elevation: 14,
  },
  noticeMark: {
    width: 58,
    height: 8,
    marginBottom: 18,
    borderRadius: 4,
    backgroundColor: authColors.coral,
  },
  noticeTitle: { color: authColors.coral, fontSize: 30, textAlign: 'center' },
  noticeMessage: {
    marginTop: 10,
    color: authColors.green,
    fontSize: 19,
    lineHeight: 28,
    textAlign: 'center',
  },
  noticeTextRtl: { writingDirection: 'rtl' },
  noticeClose: {
    minWidth: 150,
    minHeight: 54,
    marginTop: 22,
    paddingHorizontal: 24,
    borderRadius: 27,
    backgroundColor: authColors.green,
    alignItems: 'center',
    justifyContent: 'center',
    ...authShadow,
  },
  noticeCloseText: { color: 'white', fontSize: 22, textAlign: 'center' },
  pressed: { opacity: 0.82, transform: [{ scale: 0.99 }] },
});
