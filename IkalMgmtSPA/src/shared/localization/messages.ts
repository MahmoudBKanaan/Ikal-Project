import type { ApiLocale } from "@shared/api/contracts/api-response";

export const messages = {
  ar: {
    "app.skipToContent": "تخطَّ إلى المحتوى",
    "app.sidebar": "الشريط الجانبي للتطبيق",
    "app.collapseSidebar": "طي الشريط الجانبي",
    "app.hideSidebar": "إخفاء الشريط الجانبي",
    "app.expandSidebar": "توسيع الشريط الجانبي",
    "app.showSidebar": "إظهار الشريط الجانبي",
    "app.desktopNavigation": "التنقل على سطح المكتب",
    "app.mobileNavigation": "التنقل الأساسي للجوال",
    "app.globalMessages": "رسائل النظام العامة",
    "app.alerts": "التنبيهات",
    "app.sessionMenu": "قائمة الجلسة",
    "navigation.dashboard": "لوحة التحكم",
    "navigation.orders": "الطلبات",
    "navigation.menu": "القائمة",
    "navigation.people": "الأشخاص",
    "navigation.more": "المزيد",
    "validation.invalid": "تحقق من القيمة وأعد المحاولة.",
    "error.unexpected": "تعذر إكمال الطلب. حاول مرة أخرى.",
    "auth.login.breadcrumb": "تسجيل الدخول",
    "auth.login.title": "تسجيل الدخول إلى الإدارة",
    "auth.login.description": "استخدم حساب إيكال الداخلي الخاص بك.",
    "auth.login.email": "البريد الإلكتروني",
    "auth.login.identifier": "البريد الإلكتروني أو رقم الجوال السعودي",
    "auth.login.password": "كلمة المرور",
    "auth.login.submit": "تسجيل الدخول",
    "auth.login.submitting": "جارٍ تسجيل الدخول…",
    "auth.login.success.management-session":
      "تم التحقق. جارٍ تحميل جلسة الإدارة.",
    "auth.login.success.mfa-challenge":
      "تم التحقق. المصادقة متعددة العوامل مطلوبة.",
    "auth.login.success.otp-requested":
      "إذا كان الحساب مؤهلاً، فتابع خطوات التحقق.",
    "auth.login.success.account-disabled": "الحساب معطّل. تواصل مع الدعم.",
    "auth.login.showPassword": "إظهار كلمة المرور",
    "auth.login.hidePassword": "إخفاء كلمة المرور",
    "auth.login.rememberDevice": "تذكر هذا الجهاز",
    "auth.login.rememberDeviceUnavailable":
      "تذكر الجهاز غير متاح حتى اعتماد سياسة الأمان.",
    "auth.login.mfaNotice":
      "قد يُطلب تحقق إضافي للحسابات الإدارية ذات الصلاحيات الحساسة.",
    "auth.login.forgotPassword": "نسيت كلمة المرور؟",
    "auth.login.error.credentials":
      "تعذر تسجيل الدخول. تحقق من البيانات وحاول مجدداً.",
    "auth.login.error.unavailable": "تسجيل الدخول غير متاح لهذا الحساب.",
    "auth.login.error.rateLimited": "محاولات كثيرة. انتظر قبل المحاولة مجدداً.",
    "auth.login.error.offline": "لا يوجد اتصال. تحقق من الشبكة وحاول مجدداً.",
    "auth.login.error.server": "خدمة تسجيل الدخول غير متاحة حالياً.",
    "auth.login.success.password-reset": "تم التحقق. يجب تغيير كلمة المرور.",
  },
  en: {
    "app.skipToContent": "Skip to content",
    "app.sidebar": "Application sidebar",
    "app.collapseSidebar": "Collapse sidebar",
    "app.hideSidebar": "Hide sidebar",
    "app.expandSidebar": "Expand sidebar",
    "app.showSidebar": "Show sidebar",
    "app.desktopNavigation": "Desktop navigation",
    "app.mobileNavigation": "Mobile primary navigation",
    "app.globalMessages": "Global system messages",
    "app.alerts": "Alerts",
    "app.sessionMenu": "Session menu",
    "navigation.dashboard": "Dashboard",
    "navigation.orders": "Orders",
    "navigation.menu": "Menu",
    "navigation.people": "People",
    "navigation.more": "More",
    "validation.invalid": "Check the value and try again.",
    "error.unexpected": "The request could not be completed. Try again.",
    "auth.login.breadcrumb": "Sign in",
    "auth.login.title": "Management sign in",
    "auth.login.description": "Use your Ikal internal account.",
    "auth.login.email": "Email address",
    "auth.login.identifier": "Email or Saudi mobile",
    "auth.login.password": "Password",
    "auth.login.submit": "Sign in",
    "auth.login.submitting": "Signing in…",
    "auth.login.success.management-session":
      "Verified. Loading your management session.",
    "auth.login.success.mfa-challenge":
      "Verified. Multi-factor authentication is required.",
    "auth.login.success.otp-requested":
      "If the account is eligible, continue with verification.",
    "auth.login.success.account-disabled":
      "This account is disabled. Contact support.",
    "auth.login.showPassword": "Show password",
    "auth.login.hidePassword": "Hide password",
    "auth.login.rememberDevice": "Remember this device",
    "auth.login.rememberDeviceUnavailable":
      "Remember device is unavailable until the security policy is approved.",
    "auth.login.mfaNotice":
      "Additional verification may be required for privileged management accounts.",
    "auth.login.forgotPassword": "Forgot password?",
    "auth.login.error.credentials":
      "Sign in could not be completed. Check your details and try again.",
    "auth.login.error.unavailable": "Sign in is unavailable for this account.",
    "auth.login.error.rateLimited":
      "Too many attempts. Wait before trying again.",
    "auth.login.error.offline":
      "No connection. Check your network and try again.",
    "auth.login.error.server": "The sign-in service is currently unavailable.",
    "auth.login.success.password-reset":
      "Verified. You must change your password.",
  },
} as const;

export type MessageKey = keyof (typeof messages)["en"];

export function translate(locale: ApiLocale, key: MessageKey): string {
  return messages[locale][key];
}
