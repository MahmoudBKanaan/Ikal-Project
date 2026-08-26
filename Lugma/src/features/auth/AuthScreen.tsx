import { router, useLocalSearchParams } from 'expo-router';
import { useEffect, useRef, useState } from 'react';
import { Platform, Pressable, StyleSheet, View } from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { getLocale } from '@/shared/i18n';
import { ApiError } from '@/shared/api/errors';
import {
  authenticateBiometric,
  clearBiometricEnrollment,
  loadBiometricEnrollment,
} from '@/shared/auth/biometric-login';
import { passwordManager } from '@/shared/auth/password-manager';
import { resolveAuthenticatedDestination } from '@/features/catalog/authenticated-destination';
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
import {
  normalizeSaudiMobile,
  validateRegistration,
  type RegistrationValues,
} from './validation';

type AuthMode = 'register' | 'login';

function AgreementText({
  label,
  locale,
}: {
  label: string;
  locale: 'ar' | 'en';
}) {
  const terms = locale === 'ar' ? 'الشروط والأحكام' : 'Terms';
  const privacy = locale === 'ar' ? 'سياسة الخصوصية' : 'Privacy Policy';
  const [beforeTerms = '', afterTerms = ''] = label.split(terms);
  const [betweenLinks = '', afterPrivacy = ''] = afterTerms.split(privacy);
  const openLegal = (type: 'TERMS_AND_CONDITIONS' | 'PRIVACY_POLICY') =>
    router.push({ pathname: '/legal', params: { type } } as never);
  return (
    <Text
      testID="service-agreement-text"
      style={[
        styles.consentText,
        locale === 'ar' ? styles.consentTextArabic : styles.consentTextEnglish,
      ]}
    >
      {beforeTerms}
      <Text
        testID="service-agreement-terms-0"
        accessibilityRole="link"
        onPress={(event) => {
          event?.stopPropagation?.();
          openLegal('TERMS_AND_CONDITIONS');
        }}
        style={styles.consentLink}
      >
        {terms}
      </Text>
      {betweenLinks}
      <Text
        testID="service-agreement-privacy-0"
        accessibilityRole="link"
        onPress={(event) => {
          event?.stopPropagation?.();
          openLegal('PRIVACY_POLICY');
        }}
        style={styles.consentLink}
      >
        {privacy}
      </Text>
      {afterPrivacy}
    </Text>
  );
}

const copy = {
  ar: {
    registerTab: 'حساب جديد',
    loginTab: 'تسجيل الدخول',
    name: 'أكتب إسمك الكريم',
    phone: 'أكتب رقم جوالك',
    email: 'أكتب بريدك الإلكتروني',
    password: 'أكتب كلمة المرور الجديدة',
    create: 'إنشئ حسابك الجديد',
    registerWith: 'أنشئ حساب جديد بإستخدام',
    loginIdentity: 'إسمك أو رقم جوالك أو بريدك',
    loginPassword: 'أكتب كلمة المرور',
    otp: 'الرمز المرسل للواتساب',
    send: 'أرسل الرمز',
    login: 'سجل دخولك',
    forgot: 'نسيت كلمة المرور؟',
    loginWith: 'أو سجل دخول بإستخدام',
    guest: 'تصفح كضيف',
    security: 'معلوماتك الشخصية محمية بأحدث تقنيات التشفير',
    consent: 'بالمتابعة، أوافق على الشروط والأحكام و سياسة الخصوصية.',
    required: 'يرجى إكمال الحقول المطلوبة بشكل صحيح.',
    consentRequired: 'يجب الموافقة على الشروط وسياسة الخصوصية.',
    registered: 'تم إنشاء الحساب. تحقق من بريدك الإلكتروني قبل تسجيل الدخول.',
    registeredSignIn: 'تم إنشاء الحساب. سجل الدخول للمتابعة.',
    unavailableTitle: 'قريباً',
    unavailableMessage: 'هذه الخاصية غير مطبقة حالياً. ستكون متاحة قريباً.',
    invalidLogin: 'أدخل اسمك أو بريدك الإلكتروني أو رقم جوالك وكلمة المرور.',
    fingerprint: 'تسجيل الدخول بالبصمة',
    fingerprintPrompt: 'أكد هويتك لتسجيل الدخول',
    fingerprintUnavailable: 'لا يوجد جهاز مسجّل لتسجيل الدخول بالبصمة.',
    fingerprintFailed: 'تعذر التحقق من البصمة.',
    savedAccounts: 'استخدم حساباً محفوظاً',
    credentialLoaded: 'تم تحميل بيانات الحساب المحفوظ.',
    emailNotRegistered: 'لا يوجد حساب مسجل بهذا البريد الإلكتروني.',
    usernameNotRegistered: 'لا يوجد حساب مسجل باسم المستخدم هذا.',
    mobileNotRegistered: 'لا يوجد حساب مسجل برقم الجوال هذا.',
    wrongPassword: 'كلمة المرور غير صحيحة.',
    backendUnavailable:
      'تعذر الاتصال بالخادم. تحقق من تشغيل الخادم واتصالك ثم حاول مرة أخرى.',
    failed: 'تعذر إكمال الطلب. تحقق من البيانات والاتصال ثم حاول مرة أخرى.',
  },
  en: {
    registerTab: 'New account',
    loginTab: 'Sign in',
    name: 'Enter your name',
    phone: 'Mobile number',
    email: 'Enter your email',
    password: 'Create a password',
    create: 'Create your account',
    registerWith: 'Or create an account with',
    loginIdentity: 'Name, email, or mobile?',
    loginPassword: 'Enter your password',
    otp: 'WhatsApp verification code',
    send: 'Send code',
    login: 'Sign in',
    forgot: 'Forgot your password?',
    loginWith: 'Or sign in with',
    guest: 'Guest Login',
    security: 'Your personal information is protected with modern encryption',
    consent: 'By continuing, I agree to the Terms and Privacy Policy.',
    required: 'Please complete all required fields correctly.',
    consentRequired: 'You must accept the Terms and Privacy Policy.',
    registered: 'Account created. Verify your email before signing in.',
    registeredSignIn: 'Account created. Sign in to continue.',
    unavailableTitle: 'Coming soon',
    unavailableMessage:
      'This functionality is not currently implemented. It will be available soon.',
    invalidLogin:
      'Enter your name, email, or Saudi mobile number and password.',
    fingerprint: 'Sign in with fingerprint',
    fingerprintPrompt: 'Confirm your identity to sign in',
    fingerprintUnavailable: 'No fingerprint device is enrolled on this phone.',
    fingerprintFailed: 'Fingerprint verification failed.',
    savedAccounts: 'Use a saved account',
    credentialLoaded: 'Saved account loaded.',
    emailNotRegistered: 'No account is registered with this email address.',
    usernameNotRegistered: 'No account is registered with this username.',
    mobileNotRegistered: 'No account is registered with this mobile number.',
    wrongPassword: 'The password is incorrect.',
    backendUnavailable:
      'Could not connect to the backend. Check that it is running and try again.',
    failed:
      'The request could not be completed. Check your details and connection, then try again.',
  },
} as const;

function errorMessage(
  error: unknown,
  fallback: string,
  messages: typeof copy.ar | typeof copy.en,
): string {
  if (error instanceof ApiError) {
    if (error.code === 'OFFLINE')
      return 'No network connection / لا يوجد اتصال بالشبكة';
    if (error.code === 'RATE_LIMITED')
      return 'Please wait before trying again / يرجى الانتظار قبل المحاولة';
    if (error.code === 'BACKEND_UNAVAILABLE' || error.code === 'TIMEOUT')
      return messages.backendUnavailable;
    if (error.code === 'security.customer_login.email_not_registered')
      return messages.emailNotRegistered;
    if (error.code === 'security.customer_login.username_not_registered')
      return messages.usernameNotRegistered;
    if (error.code === 'security.customer_login.mobile_not_registered')
      return messages.mobileNotRegistered;
    if (error.code === 'security.customer_login.wrong_password')
      return messages.wrongPassword;
    if (error.serverCode && error.message && error.message !== 'Request failed')
      return error.message;
  }
  return fallback;
}

export function AuthScreen() {
  const locale = getLocale();
  const t = copy[locale];
  const { mode: requestedMode } = useLocalSearchParams<{ mode?: string }>();
  const [mode, setMode] = useState<AuthMode>(
    requestedMode === 'register' ? 'register' : 'login',
  );
  const [registration, setRegistration] = useState<RegistrationValues>({
    displayName: '',
    phone: '',
    email: '',
    password: '',
    consentAccepted: false,
  });
  const [identifier, setIdentifier] = useState('');
  const [loginPassword, setLoginPassword] = useState('');
  const [otp, setOtp] = useState('');
  const [busy, setBusy] = useState(false);
  const [unavailableOpen, setUnavailableOpen] = useState(false);
  const [status, setStatus] = useState<{ text: string; error: boolean } | null>(
    null,
  );
  const [registrationErrors, setRegistrationErrors] = useState<
    ReturnType<typeof validateRegistration>
  >({});
  const [fingerprintReady, setFingerprintReady] = useState(false);
  const loginFieldsEdited = useRef(false);

  useEffect(() => {
    let active = true;
    void passwordManager.load().then((credential) => {
      if (!active || loginFieldsEdited.current || !credential) return;
      setIdentifier(credential.identifier);
      setLoginPassword(credential.password);
    });
    void loadBiometricEnrollment().then((enrollment) => {
      if (active && enrollment) setFingerprintReady(true);
    });
    return () => {
      active = false;
    };
  }, []);

  const setRegistrationValue = <K extends keyof RegistrationValues>(
    key: K,
    value: RegistrationValues[K],
  ) => {
    setRegistration((current) => ({ ...current, [key]: value }));
    setRegistrationErrors((current) => ({ ...current, [key]: undefined }));
  };

  const showUnavailable = () => setUnavailableOpen(true);

  const register = async () => {
    const errors = validateRegistration(registration);
    setRegistrationErrors(errors);
    if (Object.keys(errors).length) {
      setStatus({
        text: errors.consentAccepted ? t.consentRequired : t.required,
        error: true,
      });
      return;
    }
    const phone = normalizeSaudiMobile(registration.phone);
    if (!phone) return;
    setBusy(true);
    setStatus(null);
    try {
      const email = registration.email.trim().toLowerCase();
      const password = registration.password;
      const response = await authApi.register({
        displayName: registration.displayName.trim(),
        phone,
        email,
        password,
        consentAccepted: registration.consentAccepted,
      });
      loginFieldsEdited.current = true;
      setIdentifier(email);
      setLoginPassword('');
      setMode('login');
      setStatus({
        text: response.emailVerificationRequired
          ? t.registered
          : t.registeredSignIn,
        error: false,
      });
      router.replace('/auth');
    } catch (error) {
      if (error instanceof ApiError && error.fieldErrors.length) {
        setRegistrationErrors((current) => ({
          ...current,
          ...Object.fromEntries(
            error.fieldErrors
              .filter((item) =>
                ['displayName', 'email', 'phone'].includes(item.field),
              )
              .map((item) => [item.field, item.message]),
          ),
        }));
      }
      setStatus({ text: errorMessage(error, t.failed, t), error: true });
    } finally {
      setBusy(false);
    }
  };

  const requestOtp = async () => {
    showUnavailable();
  };

  const loginWithFingerprint = async () => {
    setBusy(true);
    setStatus(null);
    try {
      const enrollment = await loadBiometricEnrollment();
      if (!enrollment) {
        setStatus({ text: t.fingerprintUnavailable, error: true });
        return;
      }
      const unlocked = await authenticateBiometric(t.fingerprintPrompt);
      if (!unlocked) {
        setStatus({ text: t.fingerprintFailed, error: true });
        return;
      }
      const challenge = await authApi.requestBiometricChallenge(
        enrollment.deviceId,
      );
      await authApi.biometricLogin(
        enrollment.deviceId,
        challenge.challengeId,
        enrollment.secret,
      );
      router.replace(await resolveAuthenticatedDestination());
    } catch (error) {
      if (error instanceof ApiError && error.code === 'UNAUTHORIZED') {
        await clearBiometricEnrollment();
        setFingerprintReady(false);
      }
      setStatus({ text: errorMessage(error, t.failed, t), error: true });
    } finally {
      setBusy(false);
    }
  };

  const login = async () => {
    const loginIdentifier =
      normalizeSaudiMobile(identifier) ?? identifier.trim();
    if (!loginIdentifier || !loginPassword) {
      setStatus({ text: t.invalidLogin, error: true });
      return;
    }
    setBusy(true);
    setStatus(null);
    try {
      const response = await authApi.login(loginIdentifier, loginPassword);
      if (response.passwordResetRequired) {
        router.replace('/auth/reset');
        return;
      }
      await passwordManager.save(loginIdentifier, loginPassword);
      router.replace(await resolveAuthenticatedDestination());
    } catch (error) {
      setStatus({ text: errorMessage(error, t.failed, t), error: true });
    } finally {
      setBusy(false);
    }
  };

  const assets = mode === 'register' ? authAssets.register : authAssets.login;
  return (
    <AuthPage locale={locale} background={assets.background}>
      <AuthPanel>
        <View accessibilityRole="tablist" style={styles.tabs}>
          <Pressable
            accessibilityRole="tab"
            accessibilityState={{ selected: mode === 'login' }}
            onPress={() => {
              setMode('login');
              setStatus(null);
            }}
            testID="auth-tab-login"
            style={[styles.tab, mode === 'login' && styles.tabSelected]}
          >
            <Text
              style={[styles.tabText, locale === 'en' && styles.tabTextEnglish]}
            >
              {t.loginTab}
            </Text>
          </Pressable>
          <Pressable
            accessibilityRole="tab"
            accessibilityState={{ selected: mode === 'register' }}
            onPress={() => {
              setMode('register');
              setStatus(null);
            }}
            testID="auth-tab-register"
            style={[styles.tab, mode === 'register' && styles.tabSelected]}
          >
            <Text
              style={[styles.tabText, locale === 'en' && styles.tabTextEnglish]}
            >
              {t.registerTab}
            </Text>
          </Pressable>
        </View>

        {mode === 'register' ? (
          <>
            <AuthField
              testID="register-name"
              icon={authAssets.register.name}
              locale={locale}
              persistentPlaceholder={locale === 'ar'}
              placeholder={t.name}
              value={registration.displayName}
              error={Boolean(registrationErrors.displayName)}
              onChangeText={(value) =>
                setRegistrationValue('displayName', value)
              }
              autoCapitalize="words"
              autoComplete="name"
              textContentType="name"
              importantForAutofill="yes"
            />
            <AuthField
              testID="register-phone"
              icon={authAssets.register.phone}
              iconScale={locale === 'en' ? 0.8 : 0.9}
              locale={locale}
              placeholder={t.phone}
              value={registration.phone}
              error={Boolean(registrationErrors.phone)}
              onChangeText={(value) => setRegistrationValue('phone', value)}
              keyboardType="phone-pad"
              autoComplete="tel"
              textContentType="telephoneNumber"
              importantForAutofill="yes"
            />
            <AuthField
              testID="register-email"
              icon={authAssets.register.email}
              iconScale={locale === 'en' ? 0.8 : 0.9}
              locale={locale}
              placeholder={t.email}
              value={registration.email}
              error={Boolean(registrationErrors.email)}
              onChangeText={(value) => setRegistrationValue('email', value)}
              keyboardType="email-address"
              autoCapitalize="none"
              autoComplete={
                Platform.OS === 'android' ? 'username-new' : 'username'
              }
              textContentType="username"
              importantForAutofill="yes"
              autoCorrect={false}
              spellCheck={false}
            />
            <AuthField
              testID="register-password"
              icon={authAssets.register.password}
              locale={locale}
              placeholder={t.password}
              value={registration.password}
              error={Boolean(registrationErrors.password)}
              onChangeText={(value) => setRegistrationValue('password', value)}
              secureTextEntry
              autoCapitalize="none"
              autoComplete="new-password"
              textContentType="newPassword"
              importantForAutofill="yes"
              autoCorrect={false}
              spellCheck={false}
            />
            <PrimaryButton
              testID="register-submit"
              label={t.create}
              busy={busy}
              onPress={() => void register()}
            />
            <StatusMessage testID="register-status" error={status?.error}>
              {status?.text}
            </StatusMessage>
            <Divider label={t.registerWith} />
            <SocialButtons
              google={authAssets.register.google}
              apple={authAssets.register.apple}
              locale={locale}
              large={locale === 'ar'}
              onUnavailable={showUnavailable}
            />
            <GuestButton
              icon={authAssets.register.guest}
              label={t.guest}
              locale={locale}
              matchSocialWidth={locale === 'ar'}
              onPress={() => router.replace('/location')}
            />
            <Pressable
              accessibilityRole="checkbox"
              accessibilityState={{ checked: registration.consentAccepted }}
              onPress={() =>
                setRegistrationValue(
                  'consentAccepted',
                  !registration.consentAccepted,
                )
              }
              testID="register-consent"
              style={[
                styles.consentRow,
                locale === 'ar'
                  ? styles.consentRowArabic
                  : styles.consentRowEnglish,
              ]}
            >
              <View
                testID="register-consent-control"
                style={[
                  styles.checkbox,
                  locale === 'en' && styles.checkboxEnglish,
                  registration.consentAccepted && styles.checkboxChecked,
                ]}
              >
                <Text
                  testID="register-consent-checkmark"
                  style={[
                    styles.checkmark,
                    locale === 'en' && styles.checkmarkEnglish,
                  ]}
                >
                  {registration.consentAccepted ? '✓' : ''}
                </Text>
              </View>
              <AgreementText label={t.consent} locale={locale} />
            </Pressable>
            <SecurityNotice
              icon={authAssets.register.security}
              label={t.security}
              locale={locale}
            />
          </>
        ) : (
          <>
            <AuthField
              testID="login-identifier"
              icon={authAssets.login.identity}
              locale={locale}
              placeholder={t.loginIdentity}
              value={identifier}
              onChangeText={(value) => {
                loginFieldsEdited.current = true;
                setIdentifier(value);
              }}
              keyboardType="default"
              autoCapitalize="none"
              autoComplete="username"
              textContentType="username"
              importantForAutofill="yes"
              autoCorrect={false}
              spellCheck={false}
            />
            <AuthField
              testID="login-password"
              icon={authAssets.login.password}
              locale={locale}
              placeholder={t.loginPassword}
              value={loginPassword}
              onChangeText={(value) => {
                loginFieldsEdited.current = true;
                setLoginPassword(value);
              }}
              secureTextEntry
              autoCapitalize="none"
              autoComplete="current-password"
              textContentType="password"
              importantForAutofill="yes"
              autoCorrect={false}
              spellCheck={false}
            />
            <AuthField
              testID="login-otp"
              icon={authAssets.login.otp}
              locale={locale}
              placeholder={t.otp}
              value={otp}
              onChangeText={setOtp}
              keyboardType="number-pad"
              maxLength={6}
              autoComplete="off"
              textContentType="none"
              importantForAutofill="no"
              action={
                <Pressable
                  accessibilityRole="button"
                  disabled={busy}
                  onPress={() => void requestOtp()}
                  testID="login-send-otp"
                  style={styles.sendButton}
                >
                  <Text style={styles.sendText}>{t.send}</Text>
                </Pressable>
              }
            />
            <PrimaryButton
              testID="login-submit"
              label={t.login}
              busy={busy}
              onPress={() => void login()}
            />
            {fingerprintReady ? (
              <SecondaryButton
                testID="login-fingerprint"
                label={t.fingerprint}
                onPress={() => void loginWithFingerprint()}
              />
            ) : null}
            <StatusMessage testID="login-status" error={status?.error}>
              {status?.text}
            </StatusMessage>
            <SecondaryButton
              testID="forgot-password"
              label={t.forgot}
              onPress={() => router.push('/auth/reset')}
            />
            <Divider label={t.loginWith} />
            <SocialButtons
              google={authAssets.login.google}
              apple={authAssets.login.apple}
              locale={locale}
              large={locale === 'ar'}
              onUnavailable={showUnavailable}
            />
            <GuestButton
              icon={authAssets.login.guest}
              label={t.guest}
              locale={locale}
              matchSocialWidth={locale === 'ar'}
              onPress={() => router.replace('/location')}
            />
            <SecurityNotice
              icon={authAssets.login.security}
              label={t.security}
              locale={locale}
            />
          </>
        )}
        <AuthNoticeModal
          visible={unavailableOpen}
          locale={locale}
          title={t.unavailableTitle}
          message={t.unavailableMessage}
          onClose={() => setUnavailableOpen(false)}
        />
      </AuthPanel>
    </AuthPage>
  );
}

const styles = StyleSheet.create({
  tabs: { flexDirection: 'row', gap: 12 },
  tab: {
    flex: 1,
    minHeight: 52,
    borderRadius: 24,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 8,
  },
  tabSelected: { backgroundColor: '#FFFCF7', ...authShadow },
  tabText: { color: authColors.green, fontSize: 25, textAlign: 'center' },
  tabTextEnglish: { fontSize: 20 },
  sendButton: {
    minHeight: 45,
    paddingHorizontal: 10,
    borderRadius: 18,
    backgroundColor: '#E5EFE9',
    alignItems: 'center',
    justifyContent: 'center',
    ...authShadow,
  },
  sendText: { color: authColors.green, fontSize: 17 },
  consentRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 9,
    paddingHorizontal: 5,
  },
  consentRowArabic: { flexDirection: 'row-reverse', gap: 6 },
  consentRowEnglish: { gap: 5, justifyContent: 'flex-start' },
  checkbox: {
    width: 30,
    height: 30,
    borderRadius: 8,
    backgroundColor: '#FFFCF7',
    alignItems: 'center',
    justifyContent: 'center',
    ...authShadow,
  },
  checkboxChecked: { backgroundColor: authColors.green },
  checkboxEnglish: { width: 24, height: 24, borderRadius: 6.4 },
  checkmark: { color: 'white', fontSize: 19 },
  checkmarkEnglish: { fontSize: 15.2 },
  consentText: {
    color: authColors.green,
    fontSize: 15,
    textAlign: 'center',
  },
  consentTextArabic: {
    flex: 1,
    fontSize: 16.038,
    lineHeight: 21.87,
    writingDirection: 'rtl',
  },
  consentTextEnglish: {
    flexShrink: 1,
    fontSize: 9.72,
    lineHeight: 14.4,
    textAlign: 'left',
    writingDirection: 'ltr',
  },
  consentLink: { color: '#F28C28', textDecorationLine: 'underline' },
});
