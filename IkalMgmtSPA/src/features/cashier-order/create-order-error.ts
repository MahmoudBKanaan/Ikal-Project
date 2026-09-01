import { HttpTransportError } from "@shared/api/client/transport-state";

export function cashierOrderErrorMessage(
  error: unknown,
  locale: "ar" | "en",
): string {
  const ar = locale === "ar";
  if (error instanceof HttpTransportError) {
    const apiError = error.state.apiError;
    if (apiError !== null) {
      return ar && apiError.messageAr !== null
        ? apiError.messageAr
        : apiError.message;
    }
    if (error.state.kind === "offline" || error.state.kind === "timeout") {
      return ar
        ? "تعذر الوصول إلى خدمة الطلبات ولم يتم تأكيد النتيجة. أعد محاولة الطلب نفسه؛ الحماية من التكرار مفعّلة."
        : "The order service could not be reached and no result was confirmed. Retry the unchanged order; duplicate protection is active.";
    }
    if (error.state.kind === "validation" || error.state.kind === "conflict") {
      return ar
        ? "تعذر إنشاء الطلب. راجع توافر الأصناف والاختيارات ثم حاول مجددًا."
        : "The order could not be created. Check item availability and selections, then try again.";
    }
  }
  return ar
    ? "لم تؤكد خدمة الطلبات نتيجة العملية. أعد محاولة الطلب نفسه؛ الحماية من التكرار مفعّلة."
    : "The order service did not confirm the result. Retry the unchanged order; duplicate protection is active.";
}
