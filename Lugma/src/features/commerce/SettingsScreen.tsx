import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { router, useLocalSearchParams } from 'expo-router';
import { useEffect, useState } from 'react';
import { Image, Pressable, ScrollView, StyleSheet, View } from 'react-native';
import { catalogAssets } from '@/features/catalog/assets';
import { CommerceBottomNav } from '@/features/catalog/CommerceChrome';
import { ScreenBackground } from '@/features/entry/ScreenBackground';
import { getLocale, setLocale, type AppLocale } from '@/shared/i18n';
import {
  authenticateBiometric,
  biometricAvailability,
  biometricPlatform,
  clearBiometricEnrollment,
  createBiometricEnrollment,
  loadBiometricEnrollment,
  saveBiometricEnrollment,
} from '@/shared/auth/biometric-login';
import { loadSession } from '@/shared/auth/session-store';
import { AppText as Text } from '@/shared/ui/AppText';
import { authApi } from '@/features/auth/auth-api';
import { authAssets } from '@/features/auth/assets';
import {
  deleteSavedPaymentMethod,
  loadSavedPaymentMethods,
  logoutCustomer,
  makeDefaultPaymentMethod,
} from './commerce-api';
import { SupportModal } from './SupportModal';
import {
  loadNotificationPreference,
  saveNotificationPreference,
} from './notification-preferences';
import { updatePushNotificationLocale } from '@/shared/notifications/push-notifications';
import { useConnectivity } from '@/shared/connectivity/ConnectivityProvider';

export function SettingsScreen({
  supportInitiallyOpen = false,
}: {
  supportInitiallyOpen?: boolean;
}) {
  const { isOnline } = useConnectivity();
  const params = useLocalSearchParams<{ orderId?: string }>();
  const initialLocale = getLocale();
  const [locale, setUiLocale] = useState<AppLocale>(initialLocale);
  const rtl = locale === 'ar';
  const [supportOpen, setSupportOpen] = useState(supportInitiallyOpen);
  const [notice, setNotice] = useState<string>();
  const [biometricSupported, setBiometricSupported] = useState(false);
  const [biometricEnabled, setBiometricEnabled] = useState(false);
  const [biometricBusy, setBiometricBusy] = useState(false);
  const [notificationsEnabled, setNotificationsEnabled] = useState(true);
  const [notificationBusy, setNotificationBusy] = useState(false);
  const queryClient = useQueryClient();
  const logout = useMutation({
    mutationFn: logoutCustomer,
    onSuccess: () => router.replace('/auth'),
  });
  const paymentMethods = useQuery({
    queryKey: ['customer', 'payment-methods'],
    queryFn: loadSavedPaymentMethods,
  });
  const setDefaultPaymentMethod = useMutation({
    mutationFn: makeDefaultPaymentMethod,
    onSuccess: async () => {
      setNotice(
        rtl
          ? 'تم تحديث طريقة الدفع الافتراضية.'
          : 'Default payment method updated.',
      );
      await queryClient.invalidateQueries({
        queryKey: ['customer', 'payment-methods'],
      });
    },
    onError: () =>
      setNotice(
        rtl
          ? 'تعذر تحديث طريقة الدفع.'
          : 'Payment method could not be updated.',
      ),
  });
  const removePaymentMethod = useMutation({
    mutationFn: deleteSavedPaymentMethod,
    onSuccess: async () => {
      setNotice(
        rtl ? 'تم حذف طريقة الدفع بأمان.' : 'Payment method removed securely.',
      );
      await queryClient.invalidateQueries({
        queryKey: ['customer', 'payment-methods'],
      });
    },
    onError: () =>
      setNotice(
        rtl ? 'تعذر حذف طريقة الدفع.' : 'Payment method could not be removed.',
      ),
  });

  useEffect(() => {
    let active = true;
    void (async () => {
      const availability = await biometricAvailability();
      const enrollment = await loadBiometricEnrollment();
      if (!active) return;
      setBiometricSupported(availability.supported);
      setBiometricEnabled(Boolean(enrollment));
    })();
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    let active = true;
    void loadNotificationPreference().then((enabled) => {
      if (active) setNotificationsEnabled(enabled);
    });
    return () => {
      active = false;
    };
  }, []);

  const toggleNotifications = async () => {
    if (notificationBusy) return;
    const next = !notificationsEnabled;
    setNotificationBusy(true);
    setNotice(undefined);
    try {
      await saveNotificationPreference(next);
      setNotificationsEnabled(next);
    } catch {
      setNotice(
        rtl
          ? 'تعذر حفظ تفضيل الإشعارات.'
          : 'The notification preference could not be saved.',
      );
    } finally {
      setNotificationBusy(false);
    }
  };

  const toggleBiometric = async () => {
    if (biometricBusy) return;
    setBiometricBusy(true);
    setNotice(undefined);
    try {
      if (biometricEnabled) {
        const enrollment = await loadBiometricEnrollment();
        if (enrollment) {
          try {
            await authApi.disableBiometric(enrollment.deviceId);
          } catch {
            /* local disable still clears the device secret */
          }
        }
        await clearBiometricEnrollment();
        setBiometricEnabled(false);
        return;
      }
      const availability = await biometricAvailability();
      if (!availability.supported) {
        setNotice(
          rtl
            ? 'هذا الجهاز لا يدعم البصمة أو لا توجد بصمة مسجلة.'
            : 'This device does not support fingerprint unlock or has no enrolled fingerprint.',
        );
        return;
      }
      if (!(await loadSession())) {
        setNotice(
          rtl
            ? 'سجل الدخول أولاً لتفعيل الدخول بالبصمة.'
            : 'Sign in first to enable fingerprint login.',
        );
        return;
      }
      const unlocked = await authenticateBiometric(
        rtl
          ? 'أكد بصمتك لتفعيل تسجيل الدخول'
          : 'Confirm your fingerprint to enable sign-in',
      );
      if (!unlocked) {
        setNotice(
          rtl ? 'تعذر التحقق من البصمة.' : 'Fingerprint verification failed.',
        );
        return;
      }
      const enrollment = await createBiometricEnrollment();
      await authApi.enrollBiometric({
        deviceId: enrollment.deviceId,
        secret: enrollment.secret,
        platform: biometricPlatform(),
        deviceLabel: 'Luqma',
      });
      await saveBiometricEnrollment(enrollment);
      setBiometricEnabled(true);
    } catch {
      setNotice(
        rtl
          ? 'تعذر حفظ تسجيل الدخول بالبصمة على الخادم.'
          : 'Fingerprint login could not be saved on the backend.',
      );
    } finally {
      setBiometricBusy(false);
    }
  };

  const changeLanguage = async (next: AppLocale) => {
    setUiLocale(next);
    const restart = await setLocale(next);
    try {
      await updatePushNotificationLocale(next);
    } catch {
      setNotice(
        next === 'ar'
          ? 'تغيرت اللغة، وسيتم تحديث لغة الإشعارات عند الاتصال.'
          : 'Language changed; notification language will sync when connected.',
      );
      return;
    }
    setNotice(
      restart
        ? next === 'ar'
          ? 'سيطبق اتجاه اللغة بالكامل عند إعادة فتح التطبيق.'
          : 'The layout direction will fully apply after reopening the app.'
        : undefined,
    );
  };

  return (
    <ScreenBackground source={catalogAssets.settingsBackground}>
      <View testID="settings-root" style={[styles.root, rtl && styles.rtlPage]}>
        <ScrollView
          bounces={false}
          contentContainerStyle={[styles.page, rtl && styles.rtlPage]}
        >
          <View
            testID="settings-header"
            style={[styles.header, !rtl && styles.headerEnglish]}
          >
            <Pressable
              testID="settings-cart-button"
              accessibilityRole="button"
              accessibilityLabel={rtl ? 'فتح السلة' : 'Open cart'}
              onPress={() => router.push('/cart')}
            >
              <Image source={catalogAssets.cart} style={styles.cart} />
            </Pressable>
            <Pressable
              testID="open-support"
              accessibilityRole="button"
              accessibilityLabel={rtl ? 'فتح الشكاوى' : 'Open complaints'}
              onPress={() => setSupportOpen(true)}
              style={styles.help}
            >
              <Image
                testID="complaint-icon"
                source={catalogAssets.complaint}
                style={styles.helpIcon}
              />
            </Pressable>
            <Text
              testID="settings-header-title"
              style={[styles.title, rtl && styles.rtlText]}
            >
              {rtl ? 'الإعدادات' : 'Settings'}
            </Text>
            <Pressable
              testID="settings-return-button"
              accessibilityRole="button"
              accessibilityLabel={rtl ? 'رجوع' : 'Go back'}
              onPress={() => router.back()}
            >
              <Image
                testID="settings-return-icon"
                source={catalogAssets.back}
                style={[styles.back, !rtl && styles.backEnglish]}
              />
            </Pressable>
          </View>
          <View style={styles.brandArt}>
            <Image source={catalogAssets.settings.salad} style={styles.salad} />
            <Image source={catalogAssets.settings.mark} style={styles.mark} />
          </View>

          <SettingCard
            icon={catalogAssets.settings.language}
            title={rtl ? 'اللغة' : 'Language'}
            rtl={rtl}
          >
            <Pressable
              testID="language-en"
              onPress={() => void changeLanguage('en')}
              style={[styles.choice, locale === 'en' && styles.selected]}
            >
              <Image
                source={catalogAssets.settings.english}
                style={styles.choiceIcon}
              />
              <Text style={styles.choiceText}>English</Text>
            </Pressable>
            <Pressable
              testID="language-ar"
              onPress={() => void changeLanguage('ar')}
              style={[styles.choice, locale === 'ar' && styles.selected]}
            >
              <Image
                source={catalogAssets.settings.arabic}
                style={styles.choiceIcon}
              />
              <Text style={styles.choiceText}>العربية</Text>
            </Pressable>
          </SettingCard>

          <SettingCard
            icon={catalogAssets.settings.notification}
            title={rtl ? 'الإشعارات' : 'Notifications'}
            rtl={rtl}
          >
            <Pressable
              accessibilityLabel={
                notificationsEnabled
                  ? rtl
                    ? 'إيقاف الإشعارات'
                    : 'Disable notifications'
                  : rtl
                    ? 'تفعيل الإشعارات'
                    : 'Enable notifications'
              }
              accessibilityRole="switch"
              accessibilityState={{
                checked: notificationsEnabled,
                disabled: notificationBusy,
              }}
              disabled={!isOnline || notificationBusy}
              onPress={() => void toggleNotifications()}
              style={[styles.notificationChoice, rtl && styles.rowRtl]}
              testID="notification-toggle"
            >
              <Image
                source={
                  notificationsEnabled
                    ? catalogAssets.settings.notifyOn
                    : catalogAssets.settings.notifyOff
                }
                style={styles.largeChoiceIcon}
              />
              <View style={styles.notificationCopy}>
                <Text style={[styles.notificationState, rtl && styles.rtlText]}>
                  {notificationsEnabled
                    ? rtl
                      ? 'الإشعارات مفعّلة'
                      : 'Notifications enabled'
                    : rtl
                      ? 'الإشعارات متوقفة'
                      : 'Notifications disabled'}
                </Text>
                <Text style={[styles.notificationHint, rtl && styles.rtlText]}>
                  {rtl ? 'اضغط للتبديل' : 'Tap to change'}
                </Text>
              </View>
              <View
                testID="notification-toggle-visual"
                style={styles.toggleElevation}
              >
                <Image
                  source={
                    notificationsEnabled
                      ? catalogAssets.settings.toggleOn
                      : catalogAssets.settings.toggleOff
                  }
                  style={[styles.toggle, !rtl && styles.englishToggle]}
                  testID="notification-toggle-icon"
                />
              </View>
            </Pressable>
          </SettingCard>

          <SettingCard
            icon={authAssets.login.fingerprint}
            iconTestID="biometric-card-icon"
            title={rtl ? 'تسجيل الدخول بالبصمة' : 'Biometric unlock'}
            rtl={rtl}
          >
            {biometricSupported || biometricEnabled ? (
              <Pressable
                accessibilityRole="switch"
                accessibilityState={{
                  checked: biometricEnabled,
                  disabled: biometricBusy,
                }}
                disabled={!isOnline || biometricBusy}
                onPress={() => void toggleBiometric()}
                style={[styles.inlineUnavailable, rtl && styles.rowRtl]}
                testID="biometric-toggle"
              >
                <Text
                  style={[styles.disabledText, rtl && styles.biometricTextRtl]}
                >
                  {biometricEnabled
                    ? rtl
                      ? 'مفعّل على هذا الجهاز'
                      : 'Enabled on this device'
                    : rtl
                      ? 'استخدم بصمتك لتسجيل الدخول'
                      : 'Use your fingerprint to sign in'}
                </Text>
                <View
                  testID="biometric-toggle-visual"
                  style={styles.toggleElevation}
                >
                  <Image
                    source={
                      biometricEnabled
                        ? catalogAssets.settings.toggleOn
                        : catalogAssets.settings.toggleOff
                    }
                    style={[styles.toggle, !rtl && styles.englishToggle]}
                    testID="biometric-toggle-icon"
                  />
                </View>
              </Pressable>
            ) : (
              <View
                testID="biometric-toggle"
                accessibilityState={{ disabled: true }}
                style={[styles.inlineUnavailable, rtl && styles.rowRtl]}
              >
                <Text
                  style={[styles.disabledText, rtl && styles.biometricTextRtl]}
                >
                  {rtl
                    ? 'يتطلب جهازًا ببصمة مسجّلة'
                    : 'Requires a device with an enrolled fingerprint'}
                </Text>
                <View
                  testID="biometric-toggle-visual"
                  style={styles.toggleElevation}
                >
                  <Image
                    source={catalogAssets.settings.toggleOff}
                    style={[styles.toggle, !rtl && styles.englishToggle]}
                    testID="biometric-toggle-icon"
                  />
                </View>
              </View>
            )}
          </SettingCard>

          <View style={styles.paymentPanel}>
            <View
              style={[
                styles.sectionHeading,
                rtl ? styles.sectionHeadingRtl : styles.sectionHeadingLtr,
              ]}
            >
              <Image
                source={catalogAssets.settings.payment}
                style={styles.sectionIcon}
              />
              <Text
                style={[
                  styles.sectionTitle,
                  !rtl && styles.sectionTitleEnglish,
                  rtl && styles.rtlText,
                ]}
              >
                {rtl ? 'طرق الدفع المحفوظة:' : 'Saved payment methods'}
              </Text>
            </View>
            {paymentMethods.isPending ? (
              <Text
                accessibilityRole="alert"
                style={[
                  styles.paymentState,
                  rtl && styles.paymentPanelTextRtl,
                  rtl && styles.paymentPanelStateTextRtl,
                ]}
              >
                {rtl ? 'جارٍ تحميل طرق الدفع…' : 'Loading payment methods…'}
              </Text>
            ) : paymentMethods.isError ? (
              <View style={styles.paymentStateBox}>
                <Text
                  accessibilityRole="alert"
                  style={[
                    styles.paymentError,
                    rtl && styles.paymentPanelTextRtl,
                    rtl && styles.paymentPanelErrorTextRtl,
                  ]}
                >
                  {rtl
                    ? 'تعذر تحميل طرق الدفع المحفوظة.'
                    : 'Saved payment methods could not be loaded.'}
                </Text>
                <Pressable
                  testID="retry-payment-methods"
                  accessibilityRole="button"
                  onPress={() => void paymentMethods.refetch()}
                  style={styles.retryButton}
                >
                  <Text style={styles.retryText}>
                    {rtl ? 'إعادة المحاولة' : 'Try again'}
                  </Text>
                </Pressable>
              </View>
            ) : paymentMethods.data.length === 0 ? (
              <Text
                testID="payment-methods-empty"
                style={[
                  styles.paymentState,
                  rtl && styles.paymentPanelTextRtl,
                  rtl && styles.paymentPanelStateTextRtl,
                ]}
              >
                {rtl
                  ? 'لا توجد طرق دفع محفوظة بعد.'
                  : 'No saved payment methods yet.'}
              </Text>
            ) : (
              paymentMethods.data.map((method) => {
                const busy =
                  (setDefaultPaymentMethod.isPending &&
                    setDefaultPaymentMethod.variables === method.id) ||
                  (removePaymentMethod.isPending &&
                    removePaymentMethod.variables === method.id);
                return (
                  <View
                    key={method.id}
                    testID={`payment-method-${method.id}`}
                    style={[styles.paymentMethod, rtl && styles.rowRtl]}
                  >
                    <Image
                      source={
                        method.cardBrand === 'MADA'
                          ? catalogAssets.mada
                          : catalogAssets.settings.savedCard
                      }
                      style={styles.paymentBrand}
                      resizeMode="contain"
                    />
                    <View
                      style={[
                        styles.paymentDetails,
                        rtl && styles.paymentDetailsRtl,
                      ]}
                      testID={`payment-method-details-${method.id}`}
                    >
                      <Text
                        style={[
                          styles.paymentBrandText,
                          rtl && styles.paymentMethodTextRtl,
                        ]}
                        testID={`payment-method-brand-${method.id}`}
                      >
                        {method.cardBrand === 'MASTERCARD'
                          ? 'Mastercard'
                          : method.cardBrand === 'VISA'
                            ? 'Visa'
                            : method.cardBrand === 'AMEX'
                              ? 'American Express'
                              : method.cardBrand === 'MADA'
                                ? rtl
                                  ? 'مدى'
                                  : 'mada'
                                : rtl
                                  ? 'بطاقة'
                                  : 'Card'}
                      </Text>
                      <Text
                        style={[
                          styles.paymentNumber,
                          rtl && styles.paymentMethodTextRtl,
                        ]}
                        testID={`payment-method-number-${method.id}`}
                      >
                        {method.maskedNumber}
                      </Text>
                      {method.expiryMonth && method.expiryYear ? (
                        <Text
                          style={[
                            styles.paymentExpiry,
                            rtl && styles.paymentMethodTextRtl,
                          ]}
                          testID={`payment-method-expiry-${method.id}`}
                        >
                          {rtl ? 'تنتهي' : 'Expires'}{' '}
                          {String(method.expiryMonth).padStart(2, '0')}/
                          {String(method.expiryYear).slice(-2)}
                        </Text>
                      ) : null}
                    </View>
                    <View style={styles.paymentActions}>
                      <Pressable
                        testID={`default-payment-method-${method.id}`}
                        accessibilityRole="radio"
                        accessibilityState={{
                          checked: method.defaultMethod,
                          disabled: busy,
                        }}
                        disabled={!isOnline || busy || method.defaultMethod}
                        onPress={() =>
                          setDefaultPaymentMethod.mutate(method.id)
                        }
                        style={[
                          styles.defaultPayment,
                          method.defaultMethod && styles.defaultPaymentSelected,
                        ]}
                      >
                        <Text
                          style={[
                            styles.defaultPaymentText,
                            method.defaultMethod &&
                              styles.defaultPaymentTextSelected,
                          ]}
                        >
                          {method.defaultMethod
                            ? rtl
                              ? 'الافتراضية'
                              : 'Default'
                            : rtl
                              ? 'اجعلها افتراضية'
                              : 'Set default'}
                        </Text>
                      </Pressable>
                      <Pressable
                        testID={`delete-payment-method-${method.id}`}
                        accessibilityRole="button"
                        accessibilityLabel={
                          rtl
                            ? `حذف البطاقة ${method.maskedNumber}`
                            : `Remove card ${method.maskedNumber}`
                        }
                        disabled={!isOnline || busy}
                        onPress={() => removePaymentMethod.mutate(method.id)}
                        style={[styles.removePayment, busy && styles.disabled]}
                      >
                        <Image
                          source={catalogAssets.settings.removeCard}
                          style={styles.removePaymentIcon}
                        />
                      </Pressable>
                    </View>
                  </View>
                );
              })
            )}
            <Text
              testID="payment-methods-safety"
              style={[
                styles.paymentSafety,
                rtl && styles.paymentPanelTextRtl,
                rtl && styles.paymentPanelSafetyTextRtl,
              ]}
            >
              {rtl
                ? 'نعرض العلامة وآخر أربعة أرقام فقط. لا يخزن لقمة رقم البطاقة أو رمز الأمان.'
                : 'Only the card brand and last four digits are shown. Luqma never stores the card number or security code.'}
            </Text>
          </View>

          <View
            testID="settings-utility-panel"
            style={[styles.utilityPanel, rtl && styles.utilityPanelRtl]}
          >
            <Pressable
              testID="legal-terms"
              onPress={() =>
                router.push({
                  pathname: '/legal',
                  params: { type: 'TERMS_AND_CONDITIONS' },
                } as never)
              }
              style={styles.utility}
            >
              <Image
                source={catalogAssets.settings.terms}
                style={styles.utilityIcon}
              />
              <Text style={styles.utilityText}>{rtl ? 'الشروط' : 'Terms'}</Text>
            </Pressable>
            <Pressable
              testID="legal-privacy"
              onPress={() =>
                router.push({
                  pathname: '/legal',
                  params: { type: 'PRIVACY_POLICY' },
                } as never)
              }
              style={styles.utility}
            >
              <Image
                source={catalogAssets.settings.privacy}
                style={styles.utilityIcon}
              />
              <Text style={styles.utilityText}>
                {rtl ? 'الخصوصية' : 'Privacy'}
              </Text>
            </Pressable>
            <View
              accessibilityState={{ disabled: true }}
              style={[styles.utility, styles.disabled]}
            >
              <Image
                source={catalogAssets.settings.deleteAccount}
                style={styles.utilityIcon}
              />
              <Text style={styles.utilityText}>
                {rtl
                  ? 'طلب حذف الحساب غير منشور'
                  : 'Account deletion unavailable'}
              </Text>
            </View>
            <Pressable
              testID="logout"
              disabled={logout.isPending}
              onPress={() => logout.mutate()}
              style={styles.utility}
            >
              <Image
                source={catalogAssets.settings.logout}
                style={styles.utilityIcon}
              />
              <Text style={styles.utilityText}>
                {rtl ? 'تسجيل الخروج' : 'Log out'}
              </Text>
            </Pressable>
          </View>
          {notice ? (
            <Text accessibilityRole="alert" style={styles.notice}>
              {notice}
            </Text>
          ) : null}
        </ScrollView>
        <CommerceBottomNav active="profile" />
        <SupportModal
          visible={supportOpen}
          orderId={params.orderId}
          rtl={rtl}
          onClose={() => setSupportOpen(false)}
        />
      </View>
    </ScreenBackground>
  );
}

function SettingCard({
  icon,
  iconTestID,
  title,
  children,
  rtl,
}: {
  icon: number;
  iconTestID?: string;
  title: string;
  children: React.ReactNode;
  rtl: boolean;
}) {
  return (
    <View style={styles.settingCard}>
      <View
        testID="setting-section-heading"
        style={[
          styles.sectionHeading,
          rtl ? styles.sectionHeadingRtl : styles.sectionHeadingLtr,
        ]}
      >
        <Image testID={iconTestID} source={icon} style={styles.sectionIcon} />
        <Text
          style={[
            styles.sectionTitle,
            !rtl && styles.sectionTitleEnglish,
            rtl && styles.rtlText,
          ]}
        >
          {title}
        </Text>
      </View>
      <View style={styles.settingChildren}>{children}</View>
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
  root: { flex: 1 },
  rtlPage: { direction: 'rtl' },
  rtlText: { textAlign: 'right', writingDirection: 'rtl' },
  rowRtl: { flexDirection: 'row-reverse', direction: 'ltr' },
  page: { padding: 16, paddingBottom: 35 },
  header: {
    height: 105,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    gap: 12,
  },
  headerEnglish: { flexDirection: 'row-reverse' },
  cart: { width: 58, height: 58 },
  help: {
    width: 58,
    height: 58,
    borderRadius: 20,
    backgroundColor: '#E4EEE8',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  helpIcon: { width: 48, height: 48, resizeMode: 'contain' },
  title: { flex: 1, color: '#08764F', fontSize: 30, textAlign: 'right' },
  back: { width: 53, height: 53 },
  backEnglish: { transform: [{ scaleX: -1 }] },
  brandArt: {
    height: 120,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'space-around',
  },
  salad: { width: 125, height: 105, resizeMode: 'contain' },
  mark: { width: 105, height: 90, resizeMode: 'contain' },
  settingCard: {
    marginBottom: 14,
    padding: 14,
    borderRadius: 30,
    backgroundColor: '#E4EEE8',
    ...shadow,
  },
  sectionHeading: { alignItems: 'center', gap: 10, direction: 'ltr' },
  sectionHeadingLtr: { flexDirection: 'row' },
  sectionHeadingRtl: { flexDirection: 'row-reverse' },
  sectionIcon: { width: 48, height: 48, resizeMode: 'contain' },
  sectionTitle: { flex: 1, color: '#08764F', fontSize: 25 },
  sectionTitleEnglish: { fontSize: 22.5 },
  settingChildren: {
    marginTop: 10,
    flexDirection: 'row',
    direction: 'ltr',
    gap: 12,
  },
  choice: {
    flex: 1,
    minHeight: 58,
    paddingHorizontal: 12,
    borderRadius: 25,
    backgroundColor: '#EAF2ED',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    ...shadow,
  },
  selected: { backgroundColor: '#FFD45B' },
  choiceIcon: { width: 43, height: 43, resizeMode: 'contain' },
  largeChoiceIcon: { width: 54, height: 54, resizeMode: 'contain' },
  choiceText: { color: '#08764F', fontSize: 21 },
  notificationChoice: {
    flex: 1,
    minHeight: 72,
    paddingHorizontal: 12,
    borderRadius: 25,
    backgroundColor: '#EAF2ED',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    ...shadow,
  },
  notificationCopy: { flex: 1 },
  notificationState: { color: '#08764F', fontSize: 18 },
  notificationHint: { color: '#6A8175', fontSize: 13, marginTop: 2 },
  disabledText: {
    flex: 1,
    color: '#6A8175',
    fontSize: 14,
    textAlign: 'left',
  },
  biometricTextRtl: {
    fontSize: 18.2,
    textAlign: 'right',
    writingDirection: 'rtl',
  },
  inlineUnavailable: {
    flex: 1,
    minHeight: 72,
    paddingHorizontal: 12,
    borderRadius: 25,
    backgroundColor: '#EAF2ED',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    ...shadow,
  },
  toggle: {
    position: 'absolute',
    top: -17,
    left: 0,
    width: 63,
    height: 63,
    resizeMode: 'contain',
  },
  englishToggle: { transform: [{ scaleX: -1 }] },
  toggleElevation: {
    width: 63,
    height: 28,
    borderRadius: 14,
    backgroundColor: '#EAF2ED',
    shadowColor: '#18251E',
    shadowOffset: { width: 0, height: 3 },
    shadowOpacity: 0.3,
    shadowRadius: 4,
    elevation: 5,
  },
  paymentPanel: {
    marginBottom: 14,
    padding: 18,
    borderRadius: 30,
    backgroundColor: '#E4EEE8',
    ...shadow,
  },
  paymentStateBox: { alignItems: 'center', gap: 10, padding: 18 },
  paymentState: {
    color: '#6A8175',
    fontSize: 16,
    lineHeight: 23,
    textAlign: 'center',
    padding: 18,
  },
  paymentError: { color: '#B32727', fontSize: 15, textAlign: 'center' },
  paymentPanelTextRtl: {
    maxWidth: '100%',
    alignSelf: 'flex-start',
    textAlign: 'right',
    writingDirection: 'rtl',
  },
  paymentPanelStateTextRtl: { fontSize: 20.8, lineHeight: 29.9 },
  paymentPanelErrorTextRtl: { fontSize: 19.5 },
  paymentPanelSafetyTextRtl: { fontSize: 15.6, lineHeight: 23.4 },
  retryButton: {
    paddingHorizontal: 18,
    paddingVertical: 10,
    borderRadius: 20,
    backgroundColor: '#08764F',
  },
  retryText: { color: 'white', fontSize: 15 },
  paymentMethod: {
    minHeight: 108,
    marginTop: 14,
    padding: 12,
    borderRadius: 26,
    backgroundColor: '#EAF2ED',
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    gap: 10,
    ...shadow,
  },
  paymentBrand: { width: 74, height: 52 },
  paymentDetails: { flex: 1 },
  paymentDetailsRtl: { alignItems: 'flex-end', direction: 'rtl' },
  paymentMethodTextRtl: {
    width: '100%',
    alignSelf: 'stretch',
    textAlign: 'right',
    writingDirection: 'rtl',
  },
  paymentBrandText: { color: '#08764F', fontSize: 18 },
  paymentNumber: { color: '#FF6554', fontSize: 19, marginTop: 2 },
  paymentExpiry: { color: '#6A8175', fontSize: 12, marginTop: 2 },
  paymentActions: { alignItems: 'center', gap: 7 },
  defaultPayment: {
    minWidth: 76,
    paddingHorizontal: 9,
    paddingVertical: 7,
    borderRadius: 16,
    borderWidth: 1,
    borderColor: '#08764F',
  },
  defaultPaymentSelected: { backgroundColor: '#08764F' },
  defaultPaymentText: { color: '#08764F', fontSize: 11, textAlign: 'center' },
  defaultPaymentTextSelected: { color: 'white' },
  removePayment: {
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: '#F3F7F4',
    alignItems: 'center',
    justifyContent: 'center',
  },
  removePaymentIcon: { width: 34, height: 34, resizeMode: 'contain' },
  paymentSafety: {
    color: '#6A8175',
    fontSize: 12,
    lineHeight: 18,
    textAlign: 'center',
    marginTop: 15,
  },
  unavailable: {
    color: '#8E453D',
    fontSize: 16,
    lineHeight: 23,
    textAlign: 'center',
    padding: 18,
  },
  utilityPanel: {
    padding: 14,
    borderRadius: 30,
    backgroundColor: '#E4EEE8',
    flexDirection: 'row',
    direction: 'ltr',
    flexWrap: 'wrap',
    gap: 12,
    ...shadow,
  },
  utilityPanelRtl: { flexDirection: 'row-reverse' },
  utility: {
    width: '48%',
    minHeight: 105,
    padding: 8,
    borderRadius: 24,
    backgroundColor: '#EAF2ED',
    alignItems: 'center',
    justifyContent: 'center',
    ...shadow,
  },
  utilityIcon: { width: 64, height: 64, resizeMode: 'contain' },
  utilityText: { color: '#08764F', fontSize: 14, textAlign: 'center' },
  disabled: { opacity: 0.5 },
  notice: { color: '#8E453D', fontSize: 15, textAlign: 'center', padding: 10 },
  modalShade: {
    flex: 1,
    backgroundColor: 'rgba(10,35,25,.38)',
    alignItems: 'center',
    justifyContent: 'center',
    padding: 24,
  },
  modalScroller: { width: '100%', maxWidth: 440, maxHeight: '92%' },
  modalCard: {
    width: '100%',
    padding: 18,
    borderRadius: 32,
    backgroundColor: '#E4EEE8',
    position: 'relative',
    ...shadow,
  },
  closeButton: { alignSelf: 'flex-start' },
  closeButtonRtl: { alignSelf: 'flex-end' },
  close: { color: '#08764F', fontSize: 32 },
  modalTitle: {
    color: '#FF6554',
    fontSize: 31,
    textAlign: 'center',
    marginBottom: 15,
  },
  field: {
    minHeight: 60,
    marginBottom: 11,
    paddingHorizontal: 18,
    borderRadius: 25,
    backgroundColor: '#EAF2ED',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    ...shadow,
  },
  fieldText: { flex: 1, color: '#08764F', fontSize: 18 },
  chevronBox: {
    width: 34,
    height: 34,
    borderRadius: 17,
    backgroundColor: '#DCE9E2',
    alignItems: 'center',
    justifyContent: 'center',
    position: 'relative',
  },
  chevronBoxOpen: { transform: [{ rotate: '180deg' }] },
  chevronStroke: {
    position: 'absolute',
    top: 16,
    width: 12,
    height: 3,
    borderRadius: 2,
    backgroundColor: '#08764F',
  },
  chevronLeft: { left: 7, transform: [{ rotate: '45deg' }] },
  chevronRight: { right: 7, transform: [{ rotate: '-45deg' }] },
  categoryMenu: {
    position: 'absolute',
    top: 153,
    left: 18,
    right: 18,
    zIndex: 50,
    padding: 7,
    borderRadius: 24,
    backgroundColor: '#F3F7F4',
    ...shadow,
    elevation: 30,
  },
  categoryOption: {
    minHeight: 43,
    paddingHorizontal: 14,
    borderRadius: 18,
    flexDirection: 'row',
    direction: 'ltr',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  categoryOptionSelected: { backgroundColor: '#DCE9E2' },
  categoryOptionText: { flex: 1, color: '#08764F', fontSize: 17 },
  categoryCheck: { color: '#08764F', fontSize: 20 },
  input: { color: '#08764F', fontSize: 18 },
  description: {
    minHeight: 150,
    marginBottom: 12,
    padding: 18,
    borderRadius: 27,
    backgroundColor: '#EAF2ED',
    color: '#08764F',
    fontSize: 18,
    textAlignVertical: 'top',
    ...shadow,
  },
  attachment: {
    minHeight: 58,
    padding: 10,
    borderRadius: 25,
    backgroundColor: '#EAF2ED',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    ...shadow,
  },
  upload: { width: 38, height: 38 },
  attachmentText: {
    flex: 1,
    color: '#08764F',
    fontSize: 14,
    textAlign: 'center',
  },
  attachmentRow: {
    minHeight: 48,
    marginTop: 8,
    paddingHorizontal: 12,
    borderRadius: 20,
    backgroundColor: '#F3F7F4',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  attachmentMeta: { flex: 1 },
  attachmentName: { color: '#08764F', fontSize: 14 },
  attachmentSize: { color: '#6A8175', fontSize: 12 },
  removeAttachment: {
    width: 34,
    height: 34,
    borderRadius: 17,
    backgroundColor: '#FFD9D3',
    alignItems: 'center',
    justifyContent: 'center',
  },
  removeAttachmentText: { color: '#B32727', fontSize: 25, lineHeight: 28 },
  send: {
    minHeight: 66,
    marginTop: 13,
    borderRadius: 30,
    backgroundColor: '#08764F',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 14,
    ...shadow,
  },
  sendIcon: { width: 47, height: 47 },
  sendText: { color: 'white', fontSize: 25 },
  error: { color: '#B32727', fontSize: 14, textAlign: 'center', marginTop: 8 },
  success: {
    color: '#08764F',
    fontSize: 15,
    textAlign: 'center',
    marginTop: 8,
  },
});
