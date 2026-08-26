import { apiRequest, jsonBody } from '@/shared/api/http';
import { ApiError } from '@/shared/api/errors';
import { clearSession, createCookieSession, loadSession, saveSession } from '@/shared/auth/session-store';

interface ApiEnvelope<T> {
  success: boolean;
  data: T;
  error?: { code?: string; message?: string } | null;
}

export interface RegistrationRequest {
  displayName: string;
  phone: string;
  email: string;
  password: string;
  consentAccepted: boolean;
}

export interface RegistrationResponse {
  userId: string;
  customerId: string;
  userType: 'CUSTOMER';
  customerStatus: string;
  emailVerificationRequired: boolean;
}

export interface CustomerLoginResponse {
  userId: string;
  customerId: string;
  ikalCompanyId: string;
  passwordResetRequired: boolean;
  accessToken?: string;
  refreshToken?: string;
  tokenType?: 'Local' | 'Bearer';
  accessTokenExpiresAt?: string;
  refreshTokenExpiresAt?: string;
}

export interface OtpChallenge {
  verificationId: string;
  expiresAt: string;
  developmentOtp?: string;
}

interface CurrentCustomerSession {
  userId: string;
  userType: string;
  status: string;
}

async function post<T>(path: string, body: unknown): Promise<T> {
  const envelope = await apiRequest<ApiEnvelope<T>>(path, { method: 'POST', ...jsonBody(body) });
  return envelope.data;
}

export const authApi = {
  register: (request: RegistrationRequest) => post<RegistrationResponse>('/api/v1/auth/register', request),
  login: async (identifier: string, password: string) => {
    const login = await post<CustomerLoginResponse>('/api/v1/auth/customer/login', { identifier, password });
    if (!login.passwordResetRequired) {
      if (login.accessToken && login.refreshToken && login.accessTokenExpiresAt) {
        await saveSession({
          userId: login.userId,
          accessToken: login.accessToken,
          refreshToken: login.refreshToken,
          tokenType: login.tokenType ?? 'Bearer',
          expiresAt: Date.parse(login.refreshTokenExpiresAt ?? login.accessTokenExpiresAt),
        });
      } else {
        await saveSession(createCookieSession(login.userId));
      }
    }
    return login;
  },
  requestWhatsAppOtp: (phone: string) =>
    post<OtpChallenge>('/api/v1/auth/otp/whatsapp/request', { phone }),
  verifyWhatsAppOtp: async (verificationId: string, otp: string) => {
    const login = await post<CustomerLoginResponse>('/api/v1/auth/otp/whatsapp/verify', { verificationId, otp });
    if (login.accessToken && login.refreshToken && login.accessTokenExpiresAt) {
      await saveSession({
        userId: login.userId,
        accessToken: login.accessToken,
        refreshToken: login.refreshToken,
        tokenType: login.tokenType ?? 'Bearer',
        expiresAt: Date.parse(login.refreshTokenExpiresAt ?? login.accessTokenExpiresAt),
      });
    }
    return login;
  },
  requestPasswordReset: (email: string) =>
    post<{ accepted: boolean; developmentToken?: string }>('/api/v1/auth/password-reset/request', { email }),
  confirmPasswordReset: (email: string, token: string, newPassword: string) =>
    post<{ confirmed: boolean }>('/api/v1/auth/password-reset/confirm', { email, token, newPassword }),
  enrollBiometric: (request: {
    deviceId: string;
    secret: string;
    platform: string;
    deviceLabel?: string;
  }) =>
    post<{ enrolled: boolean; deviceId: string; enrolledAt?: string; platform?: string }>(
      '/api/v1/auth/biometric/enroll',
      request,
    ),
  biometricStatus: (deviceId: string) =>
    apiRequest<ApiEnvelope<{ enrolled: boolean; deviceId: string }>>(
      `/api/v1/auth/biometric?deviceId=${encodeURIComponent(deviceId)}`,
    ).then((envelope) => envelope.data),
  disableBiometric: (deviceId: string) =>
    apiRequest<ApiEnvelope<{ enrolled: boolean; deviceId: string }>>(
      `/api/v1/auth/biometric?deviceId=${encodeURIComponent(deviceId)}`,
      { method: 'DELETE' },
    ).then((envelope) => envelope.data),
  requestBiometricChallenge: (deviceId: string) =>
    post<{ challengeId: string; expiresAt: string }>('/api/v1/auth/biometric/challenge', { deviceId }),
  biometricLogin: async (deviceId: string, challengeId: string, secret: string) => {
    const login = await post<CustomerLoginResponse>('/api/v1/auth/biometric/login', {
      deviceId,
      challengeId,
      secret,
    });
    if (login.accessToken && login.refreshToken && login.accessTokenExpiresAt) {
      await saveSession({
        userId: login.userId,
        accessToken: login.accessToken,
        refreshToken: login.refreshToken,
        tokenType: login.tokenType ?? 'Bearer',
        expiresAt: Date.parse(login.refreshTokenExpiresAt ?? login.accessTokenExpiresAt),
      });
    } else {
      await saveSession(createCookieSession(login.userId));
    }
    return login;
  },
  restoreSession: async (): Promise<boolean> => {
    const stored = await loadSession();
    if (!stored) return false;
    try {
      const envelope = await apiRequest<ApiEnvelope<CurrentCustomerSession>>('/api/v1/auth/session');
      const current = envelope.data;
      const valid = envelope.success
        && current?.userId === stored.userId
        && current.userType === 'CUSTOMER'
        && current.status === 'ACTIVE';
      if (!valid) await clearSession();
      return valid;
    } catch (error) {
      if (error instanceof ApiError && error.code === 'UNAUTHORIZED') {
        await clearSession();
        return false;
      }
      throw error;
    }
  },
};
