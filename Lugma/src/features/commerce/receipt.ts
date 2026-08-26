import {
  apiRequest,
  downloadBinary,
  idempotencyHeaders,
} from '@/shared/api/http';
import { getLocale, type AppLocale } from '@/shared/i18n';

export interface CustomerReceipt {
  id: string;
  orderId: string;
  invoiceNumber: string;
  invoiceUuid: string;
  invoiceType: string;
  status: string;
  issuedAt: string;
  currency: string;
  taxInclusiveTotal: string;
  payableAmount: string;
  simulation: boolean;
  documentTitleAr: string;
  documentTitleEn: string;
}

export function receiptIsEligible(status?: string | null): boolean {
  if (!status) return false;
  return status.toUpperCase() === 'COMPLETED';
}

interface Envelope<T> {
  success?: boolean;
  data?: T;
}

async function unwrap<T>(path: string, init?: RequestInit): Promise<T> {
  const payload = await apiRequest<Envelope<T> | T>(path, init);
  if (payload && typeof payload === 'object' && 'data' in payload) {
    return (payload as Envelope<T>).data as T;
  }
  return payload as T;
}

export function ensureOrderReceipt(orderId: string) {
  return unwrap<CustomerReceipt>(
    `/api/v1/customer/orders/${encodeURIComponent(orderId)}/receipt`,
    { method: 'POST', headers: idempotencyHeaders() },
  );
}

export function loadOrderReceipt(orderId: string) {
  return unwrap<CustomerReceipt>(
    `/api/v1/customer/orders/${encodeURIComponent(orderId)}/receipt`,
  );
}

export function downloadOrderReceiptPdf(
  orderId: string,
  locale: AppLocale = getLocale(),
) {
  return downloadBinary(
    `/api/v1/customer/orders/${encodeURIComponent(orderId)}/receipt/pdf`,
    { headers: { 'Accept-Language': locale } },
  );
}

export function bytesToBase64(bytes: Uint8Array): string {
  let binary = '';
  const chunk = 0x8000;
  for (let index = 0; index < bytes.length; index += chunk) {
    binary += String.fromCharCode(...bytes.subarray(index, index + chunk));
  }
  return globalThis.btoa(binary);
}
