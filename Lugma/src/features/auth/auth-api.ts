import { apiRequest, jsonBody } from '@/shared/api/http';
import { createCookieSession, saveSession } from '@/shared/auth/session-store';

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
}

export interface OtpChallenge {
  verificationId: string;
  expiresAt: string;
}

async function post<T>(path: string, body: unknown): Promise<T> {
  const envelope = await apiRequest<ApiEnvelope<T>>(path, { method: 'POST', ...jsonBody(body) });
  return envelope.data;
}

export const authApi = {
  register: (request: RegistrationRequest) => post<RegistrationResponse>('/api/v1/auth/register', request),
  login: async (email: string, password: string) => {
    const login = await post<CustomerLoginResponse>('/api/v1/auth/customer/login', { email, password });
    if (!login.passwordResetRequired) await saveSession(createCookieSession(login.userId));
    return login;
  },
  requestWhatsAppOtp: (phone: string) =>
    post<OtpChallenge>('/api/v1/auth/otp/whatsapp/request', { phone }),
  verifyWhatsAppOtp: (verificationId: string, otp: string) =>
    post<CustomerLoginResponse>('/api/v1/auth/otp/whatsapp/verify', { verificationId, otp }),
  requestPasswordReset: (email: string) =>
    post<{ accepted: boolean }>('/api/v1/auth/password-reset/request', { email }),
  confirmPasswordReset: (token: string, newPassword: string) =>
    post<{ confirmed: boolean }>('/api/v1/auth/password-reset/confirm', { token, newPassword }),
};
