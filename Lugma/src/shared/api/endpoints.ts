import { apiRequest, idempotencyHeaders, jsonBody } from './http';

type Params = Record<string, string | number | boolean | undefined>;
const interpolate = (path: string, params: Params = {}) =>
  Object.entries(params).reduce(
    (value, [key, part]) =>
      value.replace(`{${key}}`, encodeURIComponent(String(part))),
    path,
  );
const query = (params: Params = {}) => {
  const entries = Object.entries(params).filter(
    (entry): entry is [string, string | number | boolean] =>
      entry[1] !== undefined,
  );
  return entries.length
    ? `?${new URLSearchParams(entries.map(([key, value]) => [key, String(value)])).toString()}`
    : '';
};

export const reads = {
  brand: <T>() => apiRequest<T>('/api/v1/public/brands/LUQMA'),
  mobileConfig: <T>() => apiRequest<T>('/api/v1/public/mobile-config/LUQMA'),
  onboarding: <T>() => apiRequest<T>('/api/v1/public/mobile-onboarding/LUQMA'),
  outlets: <T>() => apiRequest<T>('/api/v1/public/brands/LUQMA/outlets'),
  home: <T>() => apiRequest<T>('/api/v1/public/brands/LUQMA/home'),
  menu: <T>(params: Params) =>
    apiRequest<T>(`/api/v1/public/brands/LUQMA/menu${query(params)}`),
  menuItem: <T>(id: string, params: Params) =>
    apiRequest<T>(
      `${interpolate('/api/v1/public/menu-items/{id}', { id })}${query(params)}`,
    ),
  orders: <T>(params: Params = {}) =>
    apiRequest<T>(`/api/v1/customer/orders${query(params)}`),
  order: <T>(id: string) =>
    apiRequest<T>(interpolate('/api/v1/customer/orders/{id}', { id })),
  profile: <T>() => apiRequest<T>('/api/v1/customer/profile'),
  loyalty: <T>() => apiRequest<T>('/api/v1/customer/loyalty'),
  offers: <T>() => apiRequest<T>('/api/v1/public/offers?brandCode=LUQMA'),
  wallet: <T>() => apiRequest<T>('/api/v1/customer/wallet'),
  complaints: <T>() => apiRequest<T>('/api/v1/customer/complaints'),
  legal: <T>() => apiRequest<T>('/api/v1/public/legal-documents'),
  faqs: <T>() => apiRequest<T>('/api/v1/public/faqs'),
};

function write<TResponse, TBody>(path: string, body: TBody, method = 'POST') {
  return apiRequest<TResponse>(path, {
    method,
    ...jsonBody(body),
    headers: { ...jsonBody(body).headers, ...idempotencyHeaders() },
  });
}
export const writes = {
  serviceability: <R, B>(body: B) =>
    write<R, B>('/api/v1/public/serviceability/quote', body),
  guestQuote: <R, B>(body: B) =>
    write<R, B>('/api/v1/public/guest-quotes', body),
  customerQuote: <R, B>(body: B) =>
    write<R, B>('/api/v1/customer/quotes', body),
  placeOrder: <R, B>(body: B) => write<R, B>('/api/v1/customer/orders', body),
  createPayment: <R, B>(orderId: string, body: B) =>
    write<R, B>(
      interpolate('/api/v1/customer/orders/{id}/payments', { id: orderId }),
      body,
    ),
  createComplaint: <R, B>(body: B) =>
    write<R, B>('/api/v1/customer/complaints', body),
  updateProfile: <R, B>(body: B) =>
    write<R, B>('/api/v1/customer/profile', body, 'PATCH'),
};
