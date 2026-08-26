import { router } from 'expo-router';
import { useState } from 'react';
import { Pressable, StyleSheet } from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { getLocale } from '@/shared/i18n';
import { ApiError } from '@/shared/api/errors';
import { authApi } from './auth-api';
import {
  AuthField,
  AuthNoticeModal,
  AuthPage,
  AuthPanel,
  Divider,
  GuestButton,
  PrimaryButton,
  SecondaryButton,
  SecurityNotice,
  SocialButtons,
  StatusMessage,
  authColors,
  authShadow,
} from './AuthScaffold';
import { authAssets } from './assets';
import { isEmail, isValidPassword } from './validation';

const copy = {
  ar: {
    login: 'تسجيل الدخول',
    title: 'استعادة كلمة المرور',
    identity: 'أكتب بريدك الإلكتروني',
    password: 'أكتب كلمة المرور الجديدة',
    token: 'رمز الإستعادة المرسل',
    send: 'أرسل الرمز',
    submit: 'حدث كلمة المرور',
    register: 'تريد إنشاء حساب جديد؟',
    createWith: 'أنشئ حساب جديد بإستخدام',
    guest: 'تصفح كضيف',
    security: 'معلوماتك الشخصية محمية بأحدث تقنيات التشفير',
    requested: 'إذا كان البريد مسجلاً، تم إرسال رابط ورمز الاستعادة.',
    codeReady: 'تم إنشاء رمز الاستعادة وإدخاله تلقائياً.',
    success: 'تم تحديث كلمة المرور. يمكنك تسجيل الدخول الآن.',
    invalidEmail: 'أدخل بريداً إلكترونياً صحيحاً.',
    emailNotRegistered: 'البريد الإلكتروني غير مسجل.',
    invalid:
      'استخدم كلمة مرور من 8 إلى 1024 حرفاً غير فارغة، وأدخل رمز الاستعادة.',
    failed: 'تعذر إكمال الطلب. حاول مرة أخرى.',
  },
  en: {
    login: 'Sign in',
    title: 'Reset password',
    identity: 'Enter your email',
    password: 'Enter a new password',
    token: 'Email reset token',
    send: 'Send token',
    submit: 'Update password',
    register: 'Want to create a new account?',
    createWith: 'Or create an account with',
    guest: 'Guest Login',
    security: 'Your personal information is protected with modern encryption',
    requested:
      'If the email is registered, a reset link and token have been sent.',
    codeReady: 'The reset code was generated and entered automatically.',
    success: 'Your password was updated. You can now sign in.',
    invalidEmail: 'Enter a valid email address.',
    emailNotRegistered: 'The email is not registered.',
    invalid:
      'Use a non-blank password between 8 and 1,024 characters and enter the reset token.',
    failed: 'The request could not be completed. Try again.',
  },
} as const;

export function PasswordResetScreen() {
  const locale = getLocale();
  const t = copy[locale];
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [token, setToken] = useState('');
  const [busy, setBusy] = useState(false);
  const [status, setStatus] = useState<{ text: string; error: boolean } | null>(
    null,
  );
  const [unavailableOpen, setUnavailableOpen] = useState(false);
  const message = (error: unknown) => {
    if (!(error instanceof ApiError)) return t.failed;
    if (error.code === 'OFFLINE')
      return 'No network connection / لا يوجد اتصال بالشبكة';
    if (error.code === 'security.customer_login.email_not_registered')
      return t.emailNotRegistered;
    return t.failed;
  };

  const requestReset = async () => {
    const normalized = email.trim().toLowerCase();
    if (!isEmail(normalized)) {
      setStatus({ text: t.invalidEmail, error: true });
      return;
    }
    setBusy(true);
    setStatus(null);
    try {
      const response = await authApi.requestPasswordReset(normalized);
      if (response.developmentToken) setToken(response.developmentToken);
      setStatus({
        text: response.developmentToken ? t.codeReady : t.requested,
        error: false,
      });
    } catch (error) {
      setStatus({ text: message(error), error: true });
    } finally {
      setBusy(false);
    }
  };

  const confirmReset = async () => {
    const normalized = email.trim().toLowerCase();
    if (!isEmail(normalized)) {
      setStatus({ text: t.invalidEmail, error: true });
      return;
    }
    if (!isValidPassword(password) || !token.trim()) {
      setStatus({ text: t.invalid, error: true });
      return;
    }
    setBusy(true);
    setStatus(null);
    try {
      await authApi.confirmPasswordReset(normalized, token.trim(), password);
      setStatus({ text: t.success, error: false });
      router.replace('/auth');
    } catch (error) {
      setStatus({ text: message(error), error: true });
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthPage locale={locale} background={authAssets.reset.background}>
      <AuthPanel>
        <Pressable
          accessibilityRole="button"
          onPress={() => router.replace('/auth')}
          style={styles.titleRow}
        >
          <Text style={styles.login}>{t.login}</Text>
          <Text style={styles.title}>{t.title}</Text>
        </Pressable>
        <AuthField
          testID="reset-email"
          icon={authAssets.reset.identity}
          locale={locale}
          persistentPlaceholder={locale === 'ar'}
          placeholder={t.identity}
          value={email}
          onChangeText={setEmail}
          keyboardType="email-address"
          autoCapitalize="none"
          autoComplete="email"
        />
        <AuthField
          testID="reset-password"
          icon={authAssets.reset.password}
          locale={locale}
          placeholder={t.password}
          value={password}
          onChangeText={setPassword}
          secureTextEntry
          autoCapitalize="none"
          autoComplete="new-password"
        />
        <AuthField
          testID="reset-token"
          icon={authAssets.reset.token}
          locale={locale}
          placeholder={t.token}
          value={token}
          onChangeText={setToken}
          autoCapitalize="none"
          style={locale === 'en' ? styles.resetTokenEnglish : undefined}
          action={
            <Pressable
              accessibilityRole="button"
              disabled={busy}
              onPress={() => void requestReset()}
              testID="reset-send"
              style={styles.send}
            >
              <Text style={styles.sendText}>{t.send}</Text>
            </Pressable>
          }
        />
        <PrimaryButton
          testID="reset-submit"
          label={t.submit}
          busy={busy}
          onPress={() => void confirmReset()}
          labelStyle={locale === 'en' ? styles.primaryTextEnglish : undefined}
        />
        <StatusMessage testID="reset-status" error={status?.error}>
          {status?.text}
        </StatusMessage>
        <SecondaryButton
          label={t.register}
          onPress={() =>
            router.replace({ pathname: '/auth', params: { mode: 'register' } })
          }
          labelStyle={locale === 'en' ? styles.secondaryTextEnglish : undefined}
        />
        <Divider label={t.createWith} />
        <SocialButtons
          google={authAssets.reset.google}
          apple={authAssets.reset.apple}
          locale={locale}
          large={locale === 'ar'}
          onUnavailable={() => setUnavailableOpen(true)}
        />
        <GuestButton
          icon={authAssets.reset.guest}
          label={t.guest}
          locale={locale}
          onPress={() => router.replace('/location')}
        />
        <SecurityNotice
          icon={authAssets.reset.security}
          label={t.security}
          locale={locale}
        />
        <AuthNoticeModal
          visible={unavailableOpen}
          locale={locale}
          title={locale === 'ar' ? 'قريباً' : 'Coming soon'}
          message={
            locale === 'ar'
              ? 'هذه الخاصية غير مطبقة حالياً. ستكون متاحة قريباً.'
              : 'This feature is not available yet. It will be available soon.'
          }
          onClose={() => setUnavailableOpen(false)}
        />
      </AuthPanel>
    </AuthPage>
  );
}

const styles = StyleSheet.create({
  titleRow: {
    minHeight: 53,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  login: {
    flex: 1,
    color: authColors.green,
    fontSize: 23,
    textAlign: 'center',
  },
  title: {
    flex: 1.35,
    minHeight: 53,
    borderRadius: 24,
    backgroundColor: '#FFFCF7',
    color: authColors.green,
    fontSize: 23,
    textAlign: 'center',
    textAlignVertical: 'center',
    paddingHorizontal: 7,
    ...authShadow,
  },
  send: {
    minHeight: 45,
    paddingHorizontal: 10,
    borderRadius: 18,
    backgroundColor: '#E5EFE9',
    alignItems: 'center',
    justifyContent: 'center',
    ...authShadow,
  },
  sendText: { color: authColors.green, fontSize: 16 },
  resetTokenEnglish: { textAlignVertical: 'center' },
  primaryTextEnglish: { fontSize: 20.088 },
  secondaryTextEnglish: { fontSize: 20 },
});
