import { HttpTransportError } from "@shared/api/client/transport-state";
import { validateFileUsability } from "@shared/files/file-validation";
import type { FileDisplayState } from "@shared/files/file-state";
import {
  PrivateUploadError,
  UploadRejectedError,
  UploadScanTimeoutError,
  UploadTicketExpiredError,
} from "@shared/files/upload-flow";

const maximumMenuImageSize = 1024 * 1024;
const menuImageConstraints = Object.freeze({
  allowedExtensions: Object.freeze([".png", ".jpg", ".jpeg", ".webp"]),
  allowedMimeTypes: Object.freeze(["image/png", "image/jpeg", "image/webp"]),
  maximumSizeBytes: maximumMenuImageSize,
});

export class MenuImageValidationError extends Error {
  override readonly name = "MenuImageValidationError";

  constructor(readonly reasons: readonly string[]) {
    super(reasons.join(" "));
  }
}

export function validateMenuImage(file: File): void {
  const reasons = [...validateFileUsability(file, menuImageConstraints)];
  if (file.size === 0) reasons.push("File is empty.");
  if (reasons.length > 0) {
    throw new MenuImageValidationError(Object.freeze(reasons));
  }
}

export interface ImageUploadFailurePresentation {
  readonly state: Extract<FileDisplayState, "failed" | "rejected">;
  readonly message: string;
}

const validationMessages = Object.freeze({
  "Filename contains unsupported characters.": {
    en: "the filename contains unsupported characters",
    ar: "اسم الملف يحتوي على أحرف غير مدعومة",
  },
  "File extension is not allowed.": {
    en: "only PNG, JPEG, and WebP filename extensions are allowed",
    ar: "يُسمح فقط بامتدادات PNG وJPEG وWebP",
  },
  "Declared file type is not allowed.": {
    en: "the declared file type must be PNG, JPEG, or WebP",
    ar: "يجب أن يكون نوع الملف PNG أو JPEG أو WebP",
  },
  "File exceeds the allowed size.": {
    en: "the file exceeds the 1 MB size limit",
    ar: "حجم الملف يتجاوز الحد الأقصى البالغ 1 ميجابايت",
  },
  "File is empty.": {
    en: "the file is empty",
    ar: "الملف فارغ",
  },
} as const);

function validationReason(reason: string, locale: "ar" | "en"): string {
  if (Object.hasOwn(validationMessages, reason)) {
    return validationMessages[reason as keyof typeof validationMessages][
      locale
    ];
  }
  return locale === "ar" ? "الملف غير صالح" : "the file is invalid";
}

function apiReason(error: HttpTransportError, locale: "ar" | "en"): string {
  const apiError = error.state.apiError;
  if (apiError !== null) {
    const message =
      locale === "ar" && apiError.messageAr !== null
        ? apiError.messageAr
        : apiError.message;
    const details = [
      ...apiError.details,
      ...apiError.fieldErrors.map((field) => field.message),
    ];
    return details.length === 0 ? message : `${message}: ${details.join("; ")}`;
  }
  const fallback = {
    unauthenticated: {
      en: "your sign-in session expired",
      ar: "انتهت صلاحية جلسة تسجيل الدخول",
    },
    "permission-denied": {
      en: "your account is not permitted to upload images",
      ar: "حسابك غير مصرح له برفع الصور",
    },
    validation: {
      en: "the server rejected the image metadata as invalid",
      ar: "رفض الخادم بيانات الصورة لأنها غير صالحة",
    },
    "rate-limited": {
      en: "too many upload requests were made; try again later",
      ar: "تم إرسال طلبات رفع كثيرة؛ حاول مرة أخرى لاحقًا",
    },
    timeout: {
      en: "the upload request timed out",
      ar: "انتهت مهلة طلب رفع الصورة",
    },
    offline: {
      en: "the backend or network could not be reached",
      ar: "تعذر الوصول إلى الخادم أو الشبكة",
    },
    cancelled: {
      en: "the upload was cancelled",
      ar: "تم إلغاء رفع الصورة",
    },
  } as const;
  if (Object.hasOwn(fallback, error.state.kind)) {
    return fallback[error.state.kind as keyof typeof fallback][locale];
  }
  return locale === "ar"
    ? `رفض الخادم الطلب (HTTP ${String(error.state.status ?? "غير معروف")})`
    : `the server rejected the request (HTTP ${String(error.state.status ?? "unknown")})`;
}

export function describeImageUploadFailure(
  error: unknown,
  locale: "ar" | "en",
): ImageUploadFailurePresentation {
  let state: ImageUploadFailurePresentation["state"] = "failed";
  let reason: string;
  if (error instanceof MenuImageValidationError) {
    state = "rejected";
    reason = error.reasons
      .map((entry) => validationReason(entry, locale))
      .join(locale === "ar" ? "؛ " : "; ");
  } else if (error instanceof UploadRejectedError) {
    state = error.reason === "malware-detected" ? "rejected" : "failed";
    const reasons = {
      "malware-detected": {
        en: "the security scan detected malware",
        ar: "اكتشف الفحص الأمني برمجيات ضارة",
      },
      "scan-failed": {
        en: "the security scan could not complete and the file was quarantined",
        ar: "تعذر إكمال الفحص الأمني وتم عزل الملف",
      },
      quarantined: {
        en: "the security service quarantined the file",
        ar: "عزلت خدمة الأمان الملف",
      },
      deleted: {
        en: "the uploaded file was deactivated before completion",
        ar: "تم إلغاء تفعيل الملف المرفوع قبل اكتماله",
      },
      "server-rejected": {
        en: "the server rejected the file during security processing",
        ar: "رفض الخادم الملف أثناء المعالجة الأمنية",
      },
    } as const;
    reason = reasons[error.reason][locale];
  } else if (error instanceof UploadTicketExpiredError) {
    reason =
      locale === "ar"
        ? "انتهت صلاحية تصريح الرفع قبل استخدامه"
        : "the upload authorization expired before it could be used";
  } else if (error instanceof PrivateUploadError) {
    reason =
      locale === "ar"
        ? `رفض مخزن الملفات عملية الرفع (HTTP ${String(error.status)})`
        : `file storage rejected the upload (HTTP ${String(error.status)})`;
  } else if (error instanceof UploadScanTimeoutError) {
    reason =
      locale === "ar"
        ? "لم يكتمل الفحص الأمني ضمن المهلة المحددة"
        : "the security scan did not complete within the allowed time";
  } else if (error instanceof HttpTransportError) {
    reason = apiReason(error, locale);
  } else if (error instanceof TypeError) {
    reason =
      locale === "ar"
        ? "تعذر الوصول إلى خدمة رفع الملفات عبر الشبكة"
        : "the file upload service could not be reached over the network";
  } else {
    reason =
      locale === "ar"
        ? "حدث خطأ غير متوقع أثناء معالجة الصورة"
        : "an unexpected error occurred while processing the image";
  }

  return Object.freeze({
    state,
    message:
      locale === "ar"
        ? `تعذر رفع الصورة: ${reason}.`
        : `Image upload failed: ${reason}.`,
  });
}
