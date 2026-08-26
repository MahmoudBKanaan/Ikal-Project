import { HttpTransportError } from "@shared/api/client/transport-state";
import { validateFileUsability } from "@shared/files/file-validation";
import {
  PrivateUploadError,
  UploadRejectedError,
  UploadScanTimeoutError,
  UploadTicketExpiredError,
} from "@shared/files/upload-flow";

const constraints = Object.freeze({
  allowedExtensions: Object.freeze([".webp"]),
  allowedMimeTypes: Object.freeze(["image/webp"]),
  maximumSizeBytes: 1024 * 1024,
});

export class CategoryIconValidationError extends Error {
  override readonly name = "CategoryIconValidationError";
  constructor(readonly reasons: readonly string[]) {
    super(reasons.join(" "));
  }
}

export function validateCategoryIcon(file: File): void {
  const reasons = [...validateFileUsability(file, constraints)];
  if (file.size === 0) reasons.push("File is empty.");
  if (reasons.length > 0) {
    throw new CategoryIconValidationError(Object.freeze(reasons));
  }
}

export function describeCategoryIconUploadFailure(
  error: unknown,
  locale: "ar" | "en",
): string {
  const ar = locale === "ar";
  if (error instanceof CategoryIconValidationError) {
    const messages = error.reasons.map((reason) => {
      if (reason === "File exceeds the allowed size.")
        return ar ? "حجم الملف يتجاوز 1 ميجابايت" : "the file exceeds 1 MB";
      if (reason === "File is empty.")
        return ar ? "الملف فارغ" : "the file is empty";
      if (reason === "Filename contains unsupported characters.")
        return ar
          ? "اسم الملف يحتوي على أحرف غير مدعومة"
          : "the filename contains unsupported characters";
      return ar ? "يجب أن يكون الملف بصيغة WebP" : "the file must be WebP";
    });
    return ar
      ? `تعذر رفع الأيقونة: ${messages.join("؛ ")}.`
      : `Icon upload failed: ${messages.join("; ")}.`;
  }
  if (error instanceof UploadRejectedError) {
    return ar
      ? "رفض الفحص الأمني الأيقونة المرفوعة. اختر ملف WebP آمناً وحاول مرة أخرى."
      : "The security scan rejected the uploaded icon. Choose a safe WebP file and try again.";
  }
  if (error instanceof UploadTicketExpiredError)
    return ar
      ? "انتهت صلاحية تصريح الرفع. حاول مرة أخرى."
      : "The upload authorization expired. Try again.";
  if (error instanceof PrivateUploadError)
    return ar
      ? "رفض مخزن الملفات عملية الرفع. حاول مرة أخرى."
      : "File storage rejected the upload. Try again.";
  if (error instanceof UploadScanTimeoutError)
    return ar
      ? "لم يكتمل الفحص الأمني ضمن المهلة المحددة."
      : "The security scan did not complete in time.";
  if (error instanceof HttpTransportError && error.state.apiError !== null) {
    return locale === "ar" && error.state.apiError.messageAr !== null
      ? error.state.apiError.messageAr
      : error.state.apiError.message;
  }
  return ar
    ? "تعذر رفع أيقونة الفئة. تحقق من الاتصال وحاول مرة أخرى."
    : "The category icon could not be uploaded. Check the connection and try again.";
}
