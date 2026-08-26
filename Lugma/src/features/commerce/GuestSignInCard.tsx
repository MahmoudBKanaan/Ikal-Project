import { router } from 'expo-router';
import { Pressable, StyleSheet, View } from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';

interface GuestSignInCardProps {
  readonly rtl: boolean;
}

export function GuestSignInCard({ rtl }: GuestSignInCardProps) {
  return (
    <View
      accessibilityLabel={rtl ? 'يلزم تسجيل الدخول' : 'Sign in required'}
      style={[styles.card, rtl && styles.rtlContainer]}
      testID="guest-sign-in-card"
    >
      <Text
        style={[
          styles.message,
          rtl ? styles.rtlText : styles.ltrText,
          rtl && styles.rtlCardText,
        ]}
      >
        {rtl
          ? 'سجل الدخول إلى حسابك للوصول إلى بياناتك.'
          : 'Sign in to your account to access your data.'}
      </Text>
      <Pressable
        accessibilityRole="button"
        onPress={() => router.push('/auth')}
        style={styles.button}
        testID="guest-sign-in-button"
      >
        <Text
          style={[styles.buttonText, rtl ? styles.rtlText : styles.ltrText]}
        >
          {rtl ? 'تسجيل الدخول' : 'Sign in'}
        </Text>
      </Pressable>
    </View>
  );
}

const shadow = {
  shadowColor: '#18251E',
  shadowOffset: { width: 0, height: 5 },
  shadowOpacity: 0.27,
  shadowRadius: 7,
  elevation: 7,
} as const;

const styles = StyleSheet.create({
  rtlContainer: { direction: 'rtl' },
  rtlText: { textAlign: 'right', writingDirection: 'rtl' },
  ltrText: { textAlign: 'left', writingDirection: 'ltr' },
  rtlCardText: { maxWidth: '100%', alignSelf: 'flex-start' },
  card: {
    minHeight: 190,
    padding: 24,
    borderRadius: 31,
    backgroundColor: '#E4EEE8',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 20,
    ...shadow,
  },
  message: {
    color: '#08764F',
    fontSize: 20,
    lineHeight: 29,
    textAlign: 'center',
  },
  button: {
    minHeight: 58,
    minWidth: 180,
    paddingHorizontal: 28,
    borderRadius: 29,
    backgroundColor: '#08764F',
    alignItems: 'center',
    justifyContent: 'center',
  },
  buttonText: { color: 'white', fontSize: 20 },
});
