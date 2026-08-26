import type { ApiLocale } from "@shared/api/contracts/api-response";

const englishMessages = {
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
  "app.backendStatus.label": "Backend",
  "app.backendStatus.not-checked": "Check backend",
  "app.backendStatus.checking": "Checking backend…",
  "app.backendStatus.connected": "Backend connected",
  "app.backendStatus.unavailable": "Backend unavailable",
  "navigation.dashboard": "Dashboard",
  "navigation.orders": "Orders",
  "navigation.menu": "Menu",
  "navigation.people": "People",
  "navigation.more": "More",
  "validation.invalid": "Check the value and try again.",
  "validation.required": "This value is required.",
  "validation.format": "The value has an invalid format.",
  "validation.range": "The value is outside the allowed range.",
  "validation.duplicate": "This value is already in use.",
  "validation.conflict": "This value changed on the server.",
  "error.unexpected": "The request could not be completed. Try again.",
  "error.validation": "Check the submitted values.",
  "error.conflict": "The data changed. Review your draft before reapplying it.",
  "error.permission": "You do not have permission to perform this action.",
  "error.notFound": "The resource was not found or is not accessible.",
  "error.session": "Your session ended. Sign in again.",
  "error.rateLimit": "Too many requests. Try again later.",
  "error.provider": "The service provider is currently unavailable.",
  "error.businessRule":
    "The resource's current state does not allow this action.",
  "auth.login.breadcrumb": "Sign in",
  "auth.login.title": "Management sign in",
} as const;

export type MessageKey = keyof typeof englishMessages;

const arabicMessages = {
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
  "app.backendStatus.label": "الخادم",
  "app.backendStatus.not-checked": "تحقق من الخادم",
  "app.backendStatus.checking": "جارٍ التحقق من الخادم…",
  "app.backendStatus.connected": "الخادم متصل",
  "app.backendStatus.unavailable": "الخادم غير متاح",
  "navigation.dashboard": "لوحة التحكم",
  "navigation.orders": "الطلبات",
  "navigation.menu": "القائمة",
  "navigation.people": "الأشخاص",
  "navigation.more": "المزيد",
  "validation.invalid": "تحقق من القيمة وأعد المحاولة.",
  "validation.required": "هذه القيمة مطلوبة.",
  "validation.format": "تنسيق القيمة غير صحيح.",
  "validation.range": "القيمة خارج النطاق المسموح.",
  "validation.duplicate": "هذه القيمة مستخدمة بالفعل.",
  "validation.conflict": "تغيرت هذه القيمة على الخادم.",
  "error.unexpected": "تعذر إكمال الطلب. حاول مرة أخرى.",
  "error.validation": "تحقق من القيم المدخلة.",
  "error.conflict": "تغيرت البيانات. راجع نسختك قبل إعادة تطبيقها.",
  "error.permission": "ليست لديك صلاحية لتنفيذ هذا الإجراء.",
  "error.notFound": "تعذر العثور على المورد أو الوصول إليه.",
  "error.session": "انتهت الجلسة. سجل الدخول مرة أخرى.",
  "error.rateLimit": "طلبات كثيرة. حاول لاحقاً.",
  "error.provider": "مزود الخدمة غير متاح حالياً.",
  "error.businessRule": "لا تسمح حالة المورد الحالية بهذا الإجراء.",
  "auth.login.breadcrumb": "تسجيل الدخول",
  "auth.login.title": "تسجيل الدخول إلى الإدارة",
} as const satisfies Record<MessageKey, string>;

export const messages = Object.freeze({
  ar: arabicMessages,
  en: englishMessages,
}) satisfies Record<ApiLocale, Record<MessageKey, string>>;

export function translate(locale: ApiLocale, key: MessageKey): string {
  return messages[locale][key];
}

/** Stable identifiers are suitable for branching, telemetry and tests. */
export function messageKey(key: MessageKey): MessageKey {
  return key;
}

export function assertCompleteMessageCatalogues(): void {
  for (const locale of ["ar", "en"] as const) {
    for (const key of Object.keys(englishMessages) as MessageKey[]) {
      if (messages[locale][key].trim() === "")
        throw new Error(`Empty ${locale} message: ${key}`);
    }
  }
}
