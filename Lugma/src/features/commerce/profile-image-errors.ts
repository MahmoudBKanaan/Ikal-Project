import { ApiError } from '@/shared/api/errors';

export type ProfileImageErrorCode =
  | 'PERMISSION_DENIED'
  | 'UNSUPPORTED_FORMAT'
  | 'IMAGE_INVALID_SIZE'
  | 'FILE_UNREADABLE'
  | 'UPLOAD_URL_EXPIRED'
  | 'STORAGE_UPLOAD_FAILED'
  | 'COMPLETION_FAILED'
  | 'AUTH_EXPIRED'
  | 'NETWORK_UNAVAILABLE';

export class ProfileImageError extends Error {
  constructor(
    public readonly code: ProfileImageErrorCode,
    message: string,
    public readonly diagnosticCode?: string,
  ) {
    super(message);
    this.name = 'ProfileImageError';
  }
}

const MESSAGES: Record<ProfileImageErrorCode, { en: string; ar: string }> = {
  PERMISSION_DENIED: {
    en: 'Permission is required to choose a profile photo.',
    ar: 'يلزم السماح بالوصول لاختيار صورة الحساب.',
  },
  UNSUPPORTED_FORMAT: {
    en: 'This file type is not accepted. Choose a JPEG, PNG, or WebP image.',
    ar: 'نوع الملف غير مقبول. اختر صورة JPEG أو PNG أو WebP.',
  },
  IMAGE_INVALID_SIZE: {
    en: 'This image size is not accepted. The image must be greater than zero and no larger than 5 MiB.',
    ar: 'حجم الصورة غير مقبول. يجب أن تكون أكبر من صفر وألا تتجاوز 5 ميجابايت.',
  },
  FILE_UNREADABLE: {
    en: 'The selected image could not be read from this device.',
    ar: 'تعذر قراءة الصورة المحددة من هذا الجهاز.',
  },
  UPLOAD_URL_EXPIRED: {
    en: 'The upload link expired. Choose the photo again.',
    ar: 'انتهت صلاحية رابط الرفع. اختر الصورة مرة أخرى.',
  },
  STORAGE_UPLOAD_FAILED: {
    en: 'The photo could not be stored. Check your connection and try again.',
    ar: 'تعذر حفظ الصورة. تحقق من الاتصال وحاول مرة أخرى.',
  },
  COMPLETION_FAILED: {
    en: 'The profile photo could not be confirmed. Try again.',
    ar: 'تعذر تأكيد صورة الحساب. حاول مرة أخرى.',
  },
  AUTH_EXPIRED: {
    en: 'Your session expired. Sign in again to update the profile photo.',
    ar: 'انتهت صلاحية الجلسة. سجّل الدخول مرة أخرى لتحديث صورة الحساب.',
  },
  NETWORK_UNAVAILABLE: {
    en: 'No network connection. Connect and try again.',
    ar: 'لا يوجد اتصال بالشبكة. اتصل ثم حاول مرة أخرى.',
  },
};

export function profileImageErrorMessage(
  code: ProfileImageErrorCode,
  locale: string,
): string {
  const copy = MESSAGES[code];
  return locale === 'ar' ? copy.ar : copy.en;
}

export function toProfileImageError(error: unknown): ProfileImageError {
  if (error instanceof ProfileImageError) return error;
  if (error instanceof ApiError) {
    if (
      error.code === 'OFFLINE' ||
      error.code === 'TIMEOUT' ||
      error.code === 'BACKEND_UNAVAILABLE'
    ) {
      return new ProfileImageError(
        'NETWORK_UNAVAILABLE',
        profileImageErrorMessage('NETWORK_UNAVAILABLE', 'en'),
        error.code,
      );
    }
    if (error.code === 'UNAUTHORIZED') {
      return new ProfileImageError(
        'AUTH_EXPIRED',
        profileImageErrorMessage('AUTH_EXPIRED', 'en'),
        error.serverCode ?? error.code,
      );
    }
    const diagnostic = `${error.serverCode ?? ''} ${error.message}`.toLowerCase();
    if (diagnostic.includes('expired')) {
      return new ProfileImageError(
        'UPLOAD_URL_EXPIRED',
        profileImageErrorMessage('UPLOAD_URL_EXPIRED', 'en'),
        error.serverCode ?? error.code,
      );
    }
    if (diagnostic.includes('too_large') || diagnostic.includes('size')) {
      return new ProfileImageError(
        'IMAGE_INVALID_SIZE',
        profileImageErrorMessage('IMAGE_INVALID_SIZE', 'en'),
        error.serverCode ?? error.code,
      );
    }
    if (
      diagnostic.includes('type_not_allowed') ||
      diagnostic.includes('extension')
    ) {
      return new ProfileImageError(
        'UNSUPPORTED_FORMAT',
        profileImageErrorMessage('UNSUPPORTED_FORMAT', 'en'),
        error.serverCode ?? error.code,
      );
    }
    return new ProfileImageError(
      'COMPLETION_FAILED',
      profileImageErrorMessage('COMPLETION_FAILED', 'en'),
      error.serverCode ?? error.code,
    );
  }
  if (error instanceof Error) {
    if (/could not be read/i.test(error.message)) {
      return new ProfileImageError(
        'FILE_UNREADABLE',
        profileImageErrorMessage('FILE_UNREADABLE', 'en'),
        'FILE_UNREADABLE',
      );
    }
    if (/object-storage upload failed/i.test(error.message)) {
      return new ProfileImageError(
        'STORAGE_UPLOAD_FAILED',
        profileImageErrorMessage('STORAGE_UPLOAD_FAILED', 'en'),
        'STORAGE_UPLOAD_FAILED',
      );
    }
    if (/not accepted|invalid/i.test(error.message)) {
      if (/type|heic|webp|png|jpeg/i.test(error.message)) {
        return new ProfileImageError(
          'UNSUPPORTED_FORMAT',
          profileImageErrorMessage('UNSUPPORTED_FORMAT', 'en'),
          'UNSUPPORTED_FORMAT',
        );
      }
      return new ProfileImageError(
        'IMAGE_INVALID_SIZE',
        profileImageErrorMessage('IMAGE_INVALID_SIZE', 'en'),
        'IMAGE_INVALID_SIZE',
      );
    }
  }
  return new ProfileImageError(
    'COMPLETION_FAILED',
    profileImageErrorMessage('COMPLETION_FAILED', 'en'),
    'UNKNOWN',
  );
}

export function mapProfileImageFailure(error: unknown, locale: string): string {
  return profileImageErrorMessage(toProfileImageError(error).code, locale);
}
