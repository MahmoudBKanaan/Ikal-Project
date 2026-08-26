import { describe, expect, it } from 'vitest';

import { ApiError } from '@/shared/api/errors';
import {
  ProfileImageError,
  mapProfileImageFailure,
  profileImageErrorMessage,
  toProfileImageError,
} from './profile-image-errors';

describe('profile image errors', () => {
  it('localizes every documented failure mode', () => {
    expect(profileImageErrorMessage('PERMISSION_DENIED', 'en')).toContain(
      'Permission',
    );
    expect(profileImageErrorMessage('PERMISSION_DENIED', 'ar')).toContain(
      'يلزم السماح',
    );
    expect(profileImageErrorMessage('UNSUPPORTED_FORMAT', 'ar')).toContain(
      'JPEG',
    );
    expect(profileImageErrorMessage('IMAGE_INVALID_SIZE', 'en')).toContain(
      '5 MiB',
    );
    expect(profileImageErrorMessage('FILE_UNREADABLE', 'en')).toContain(
      'could not be read',
    );
    expect(profileImageErrorMessage('UPLOAD_URL_EXPIRED', 'en')).toContain(
      'expired',
    );
    expect(profileImageErrorMessage('STORAGE_UPLOAD_FAILED', 'en')).toContain(
      'stored',
    );
    expect(profileImageErrorMessage('COMPLETION_FAILED', 'ar')).toContain(
      'تأكيد',
    );
    expect(profileImageErrorMessage('AUTH_EXPIRED', 'en')).toContain('session');
    expect(profileImageErrorMessage('NETWORK_UNAVAILABLE', 'en')).toContain(
      'network',
    );
  });

  it('preserves the original diagnostic code when mapping API failures', () => {
    const mapped = toProfileImageError(
      new ApiError(
        'VALIDATION',
        'mismatch',
        400,
        'req-1',
        undefined,
        'upload.file.signature_mismatch',
      ),
    );
    expect(mapped).toBeInstanceOf(ProfileImageError);
    expect(mapped.code).toBe('COMPLETION_FAILED');
    expect(mapped.diagnosticCode).toBe('upload.file.signature_mismatch');
    expect(mapProfileImageFailure(mapped, 'en')).toContain('confirmed');

    expect(
      toProfileImageError(new ApiError('UNAUTHORIZED', 'auth', 401)).code,
    ).toBe('AUTH_EXPIRED');
    expect(toProfileImageError(new ApiError('OFFLINE', 'offline')).code).toBe(
      'NETWORK_UNAVAILABLE',
    );
    expect(
      toProfileImageError(
        new ApiError('VALIDATION', 'expired', 400, undefined, undefined, 'upload.file.expired'),
      ).code,
    ).toBe('UPLOAD_URL_EXPIRED');
  });
});
