import { router } from 'expo-router';
import { useState } from 'react';
import { Pressable, StyleSheet, View } from 'react-native';
import { AppText as Text } from '@/shared/ui/AppText';
import { getLocale } from '@/shared/i18n';
import { ApiError } from '@/shared/api/errors';
import { authApi } from './auth-api';
import {
  AuthField,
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
import { isEmail, normalizeSaudiMobile, validateRegistration, type RegistrationValues } from './validation';

type AuthMode = 'register' | 'login';

function AgreementText({ label }: { label: string }) {
  const terms = 'الشروط والأحكام';
  const privacy = 'سياسة الخصوصية';
  const [beforeTerms = '', afterTerms = ''] = label.split(terms);
  const [betweenLinks = '', afterPrivacy = ''] = afterTerms.split(privacy);
  const openLegal = (type: 'TERMS_AND_CONDITIONS' | 'PRIVACY_POLICY') => router.push({ pathname: '/legal', params: { type } } as never);
  return <Text
    testID="service-agreement-text"
    style={[styles.consentText, styles.consentTextArabic]}
  >{beforeTerms}<Text testID="service-agreement-terms-0" accessibilityRole="link" onPress={(event) => { event?.stopPropagation?.(); openLegal('TERMS_AND_CONDITIONS'); }} style={styles.consentLink}>{terms}</Text>{betweenLinks}<Text testID="service-agreement-privacy-0" accessibilityRole="link" onPress={(event) => { event?.stopPropagation?.(); openLegal('PRIVACY_POLICY'); }} style={styles.consentLink}>{privacy}</Text>{afterPrivacy}</Text>;
}

const copy = {
  ar: {
    registerTab: 'حساب جديد', loginTab: 'تسجيل الدخول', name: 'أكتب إسمك الكريم', phone: 'أكتب رقم جوالك',
    email: 'أكتب بريدك الإلكتروني', password: 'أكتب كلمة المرور الجديدة', create: 'إنشئ حسابك الجديد',
    registerWith: 'أنشئ حساب جديد بإستخدام', loginIdentity: 'إسمك أو رقم جوالك أو بريدك', loginPassword: 'أكتب كلمة المرور',
    otp: 'الرمز المرسل للواتساب', send: 'أرسل الرمز', login: 'سجل دخولك', forgot: 'نسيت كلمة المرور؟',
    loginWith: 'أو سجل دخول بإستخدام', guest: 'تصفح كضيف', security: 'معلوماتك الشخصية محمية بأحدث تقنيات التشفير',
    consent: 'بالمتابعة، أوافق على الشروط والأحكام و سياسة الخصوصية.', required: 'يرجى إكمال الحقول المطلوبة بشكل صحيح.',
    consentRequired: 'يجب الموافقة على الشروط وسياسة الخصوصية.', registered: 'تم إنشاء الحساب. تحقق من بريدك الإلكتروني قبل تسجيل الدخول.',
    otpSent: 'تم إرسال رمز واتساب.', invalidLogin: 'استخدم بريداً إلكترونياً مع كلمة المرور أو رقم جوال سعودي مع رمز واتساب.',
    invalidOtp: 'أدخل رمز التحقق المكون من 6 أرقام.', provider: 'تسجيل الدخول عبر مزود الخدمة يحتاج إعداد هوية التطبيق.',
    failed: 'تعذر إكمال الطلب. تحقق من البيانات والاتصال ثم حاول مرة أخرى.',
  },
  en: {
    registerTab: 'New account', loginTab: 'Sign in', name: 'Enter your name', phone: 'Enter your mobile number',
    email: 'Enter your email', password: 'Create a password', create: 'Create your account',
    registerWith: 'Or create an account with', loginIdentity: 'Email or Saudi mobile number', loginPassword: 'Enter your password',
    otp: 'WhatsApp verification code', send: 'Send code', login: 'Sign in', forgot: 'Forgot your password?',
    loginWith: 'Or sign in with', guest: 'Browse as a guest', security: 'Your personal information is protected with modern encryption',
    consent: 'By continuing, I agree to the Terms and Privacy Policy.', required: 'Please complete all required fields correctly.',
    consentRequired: 'You must accept the Terms and Privacy Policy.', registered: 'Account created. Verify your email before signing in.',
    otpSent: 'The WhatsApp code has been sent.', invalidLogin: 'Use an email and password, or a Saudi mobile number and WhatsApp code.',
    invalidOtp: 'Enter the 6-digit verification code.', provider: 'Provider sign-in requires app identity configuration.',
    failed: 'The request could not be completed. Check your details and connection, then try again.',
  },
} as const;

function errorMessage(error: unknown, fallback: string): string {
  if (error instanceof ApiError) {
    if (error.code === 'OFFLINE') return 'No network connection / لا يوجد اتصال بالشبكة';
    if (error.code === 'RATE_LIMITED') return 'Please wait before trying again / يرجى الانتظار قبل المحاولة';
  }
  return fallback;
}

export function AuthScreen() {
  const locale = getLocale();
  const t = copy[locale];
  const [mode, setMode] = useState<AuthMode>('register');
  const [registration, setRegistration] = useState<RegistrationValues>({ displayName: '', phone: '', email: '', password: '', consentAccepted: false });
  const [identifier, setIdentifier] = useState('');
  const [loginPassword, setLoginPassword] = useState('');
  const [otp, setOtp] = useState('');
  const [verificationId, setVerificationId] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [status, setStatus] = useState<{ text: string; error: boolean } | null>(null);
  const [registrationErrors, setRegistrationErrors] = useState<ReturnType<typeof validateRegistration>>({});

  const setRegistrationValue = <K extends keyof RegistrationValues>(key: K, value: RegistrationValues[K]) => {
    setRegistration(current => ({ ...current, [key]: value }));
    setRegistrationErrors(current => ({ ...current, [key]: undefined }));
  };

  const showProviderUnavailable = () => setStatus({ text: t.provider, error: true });

  const register = async () => {
    const errors = validateRegistration(registration);
    setRegistrationErrors(errors);
    if (Object.keys(errors).length) {
      setStatus({ text: errors.consentAccepted ? t.consentRequired : t.required, error: true });
      return;
    }
    const phone = normalizeSaudiMobile(registration.phone);
    if (!phone) return;
    setBusy(true); setStatus(null);
    try {
      const response = await authApi.register({
        displayName: registration.displayName.trim(), phone, email: registration.email.trim().toLowerCase(), password: registration.password,
      });
      setMode('login');
      setIdentifier(registration.email.trim().toLowerCase());
      setStatus({ text: response.emailVerificationRequired ? t.registered : t.login, error: false });
    } catch (error) {
      setStatus({ text: errorMessage(error, t.failed), error: true });
    } finally { setBusy(false); }
  };

  const requestOtp = async () => {
    const phone = normalizeSaudiMobile(identifier);
    if (!phone) { setStatus({ text: t.invalidLogin, error: true }); return; }
    setBusy(true); setStatus(null);
    try {
      const challenge = await authApi.requestWhatsAppOtp(phone);
      setVerificationId(challenge.verificationId);
      setStatus({ text: t.otpSent, error: false });
    } catch (error) { setStatus({ text: errorMessage(error, t.failed), error: true }); }
    finally { setBusy(false); }
  };

  const login = async () => {
    const email = identifier.trim().toLowerCase();
    const phone = normalizeSaudiMobile(identifier);
    setBusy(true); setStatus(null);
    try {
      if (isEmail(email) && loginPassword) {
        const response = await authApi.login(email, loginPassword);
        if (response.passwordResetRequired) { router.replace('/auth/reset'); return; }
      } else if (phone && verificationId) {
        if (!/^\d{6}$/.test(otp)) { setStatus({ text: t.invalidOtp, error: true }); return; }
        await authApi.verifyWhatsAppOtp(verificationId, otp);
      } else {
        setStatus({ text: t.invalidLogin, error: true }); return;
      }
      router.replace('/location');
    } catch (error) { setStatus({ text: errorMessage(error, t.failed), error: true }); }
    finally { setBusy(false); }
  };

  const assets = mode === 'register' ? authAssets.register : authAssets.login;
  return <AuthPage locale={locale} background={assets.background}>
    <AuthPanel>
      <View accessibilityRole="tablist" style={styles.tabs}>
        <Pressable accessibilityRole="tab" accessibilityState={{ selected: mode === 'login' }} onPress={() => { setMode('login'); setStatus(null); }} testID="auth-tab-login" style={[styles.tab, mode === 'login' && styles.tabSelected]}><Text style={styles.tabText}>{t.loginTab}</Text></Pressable>
        <Pressable accessibilityRole="tab" accessibilityState={{ selected: mode === 'register' }} onPress={() => { setMode('register'); setStatus(null); }} testID="auth-tab-register" style={[styles.tab, mode === 'register' && styles.tabSelected]}><Text style={styles.tabText}>{t.registerTab}</Text></Pressable>
      </View>

      {mode === 'register' ? <>
        <AuthField testID="register-name" icon={authAssets.register.name} locale={locale} persistentPlaceholder={locale === 'ar'} placeholder={t.name} value={registration.displayName} error={Boolean(registrationErrors.displayName)} onChangeText={value => setRegistrationValue('displayName', value)} autoCapitalize="words" />
        <AuthField testID="register-phone" icon={authAssets.register.phone} iconScale={locale === 'ar' ? 0.9 : 1} locale={locale} placeholder={t.phone} value={registration.phone} error={Boolean(registrationErrors.phone)} onChangeText={value => setRegistrationValue('phone', value)} keyboardType="phone-pad" autoComplete="tel" />
        <AuthField testID="register-email" icon={authAssets.register.email} iconScale={locale === 'ar' ? 0.9 : 1} locale={locale} placeholder={t.email} value={registration.email} error={Boolean(registrationErrors.email)} onChangeText={value => setRegistrationValue('email', value)} keyboardType="email-address" autoCapitalize="none" autoComplete="email" />
        <AuthField testID="register-password" icon={authAssets.register.password} locale={locale} placeholder={t.password} value={registration.password} error={Boolean(registrationErrors.password)} onChangeText={value => setRegistrationValue('password', value)} secureTextEntry autoCapitalize="none" autoComplete="new-password" />
        <PrimaryButton testID="register-submit" label={t.create} busy={busy} onPress={() => void register()} />
        <Divider label={t.registerWith} />
        <SocialButtons google={authAssets.register.google} apple={authAssets.register.apple} large={locale === 'ar'} onUnavailable={showProviderUnavailable} />
        <GuestButton icon={authAssets.register.guest} label={t.guest} matchSocialWidth={locale === 'ar'} onPress={() => router.replace('/location')} />
        <Pressable accessibilityRole="checkbox" accessibilityState={{ checked: registration.consentAccepted }} onPress={() => setRegistrationValue('consentAccepted', !registration.consentAccepted)} testID="register-consent" style={styles.consentRow}>
          <View style={[styles.checkbox, registration.consentAccepted && styles.checkboxChecked]}><Text style={styles.checkmark}>{registration.consentAccepted ? '✓' : ''}</Text></View>{locale === 'ar' ? <AgreementText label={t.consent} /> : <Text testID="service-agreement-text" style={styles.consentText}>{t.consent}</Text>}
        </Pressable>
        <StatusMessage error={status?.error}>{status?.text}</StatusMessage>
        <SecurityNotice icon={authAssets.register.security} label={t.security} />
      </> : <>
        <AuthField testID="login-identifier" icon={authAssets.login.identity} locale={locale} placeholder={t.loginIdentity} value={identifier} onChangeText={setIdentifier} keyboardType="email-address" autoCapitalize="none" />
        <AuthField testID="login-password" icon={authAssets.login.password} locale={locale} placeholder={t.loginPassword} value={loginPassword} onChangeText={setLoginPassword} secureTextEntry autoCapitalize="none" autoComplete="current-password" />
        <AuthField testID="login-otp" icon={authAssets.login.otp} locale={locale} placeholder={t.otp} value={otp} onChangeText={setOtp} keyboardType="number-pad" maxLength={6} action={<Pressable accessibilityRole="button" disabled={busy} onPress={() => void requestOtp()} testID="login-send-otp" style={styles.sendButton}><Text style={styles.sendText}>{t.send}</Text></Pressable>} />
        <PrimaryButton testID="login-submit" label={t.login} busy={busy} onPress={() => void login()} />
        <SecondaryButton testID="forgot-password" label={t.forgot} onPress={() => router.push('/auth/reset')} />
        <Divider label={t.loginWith} />
        <SocialButtons google={authAssets.login.google} apple={authAssets.login.apple} large={locale === 'ar'} onUnavailable={showProviderUnavailable} />
        <GuestButton icon={authAssets.login.guest} label={t.guest} matchSocialWidth={locale === 'ar'} onPress={() => router.replace('/location')} />
        <StatusMessage error={status?.error}>{status?.text}</StatusMessage>
        <SecurityNotice icon={authAssets.login.security} label={t.security} />
      </>}
    </AuthPanel>
  </AuthPage>;
}

const styles = StyleSheet.create({
  tabs: { flexDirection: 'row', gap: 12 },
  tab: { flex: 1, minHeight: 52, borderRadius: 24, alignItems: 'center', justifyContent: 'center', paddingHorizontal: 8 },
  tabSelected: { backgroundColor: '#FFFCF7', ...authShadow },
  tabText: { color: authColors.green, fontSize: 25, textAlign: 'center' },
  sendButton: { minHeight: 45, paddingHorizontal: 10, borderRadius: 18, backgroundColor: '#E5EFE9', alignItems: 'center', justifyContent: 'center', ...authShadow },
  sendText: { color: authColors.green, fontSize: 17 },
  consentRow: { flexDirection: 'row', alignItems: 'center', gap: 9, paddingHorizontal: 5 },
  checkbox: { width: 30, height: 30, borderRadius: 8, backgroundColor: '#FFFCF7', alignItems: 'center', justifyContent: 'center', ...authShadow },
  checkboxChecked: { backgroundColor: authColors.green },
  checkmark: { color: 'white', fontSize: 19 },
  consentText: { flex: 1, color: authColors.green, fontSize: 15, textAlign: 'center' },
  consentTextArabic: { fontSize: 16.038, lineHeight: 21.87, writingDirection: 'rtl' },
  consentLink: { color: '#F28C28', textDecorationLine: 'underline' },
});
