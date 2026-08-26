import { beforeEach, describe, expect, it, vi } from 'vitest';
import {
  apiRequest,
  downloadBinary,
  idempotencyHeaders,
} from '@/shared/api/http';
import { getLocale } from '@/shared/i18n';
import {
  bytesToBase64,
  downloadOrderReceiptPdf,
  ensureOrderReceipt,
  receiptIsEligible,
} from './receipt';

vi.mock('@/shared/api/http', () => ({
  apiRequest: vi.fn(),
  downloadBinary: vi.fn(),
  idempotencyHeaders: vi.fn(() => ({ 'Idempotency-Key': 'idem-1' })),
}));
vi.mock('@/shared/i18n', () => ({ getLocale: vi.fn(() => 'en') }));

describe('receipt helpers', () => {
  beforeEach(() => {
    vi.mocked(apiRequest).mockReset();
    vi.mocked(downloadBinary).mockReset();
    vi.mocked(getLocale).mockReturnValue('en');
  });

  it('allows receipt downloads only for completed orders', () => {
    expect(receiptIsEligible('PLACED')).toBe(false);
    expect(receiptIsEligible('ACCEPTED')).toBe(false);
    expect(receiptIsEligible('PREPARING')).toBe(false);
    expect(receiptIsEligible('OUT_FOR_DELIVERY')).toBe(false);
    expect(receiptIsEligible('COMPLETED')).toBe(true);
    expect(receiptIsEligible('CANCELLED')).toBe(false);
    expect(receiptIsEligible('REFUNDED')).toBe(false);
    expect(receiptIsEligible('DRAFT')).toBe(false);
  });

  it('ensures a receipt with an idempotency key and downloads the PDF', async () => {
    vi.mocked(apiRequest).mockResolvedValue({
      success: true,
      data: { invoiceNumber: 'SIM-SINV-2026-000001', simulation: true },
    });
    vi.mocked(downloadBinary).mockResolvedValue(new Uint8Array([1, 2, 3]));
    const receipt = await ensureOrderReceipt('order-1');
    expect(receipt.invoiceNumber).toBe('SIM-SINV-2026-000001');
    expect(apiRequest).toHaveBeenCalledWith(
      '/api/v1/customer/orders/order-1/receipt',
      expect.objectContaining({
        method: 'POST',
        headers: { 'Idempotency-Key': 'idem-1' },
      }),
    );
    const pdf = await downloadOrderReceiptPdf('order-1', 'en');
    expect(pdf).toEqual(new Uint8Array([1, 2, 3]));
    expect(downloadBinary).toHaveBeenCalledWith(
      '/api/v1/customer/orders/order-1/receipt/pdf',
      { headers: { 'Accept-Language': 'en' } },
    );
    expect(idempotencyHeaders).toHaveBeenCalled();
    expect(bytesToBase64(new Uint8Array([77, 90]))).toBe('TVo=');
  });

  it('requests the PDF in the current Arabic app language', async () => {
    vi.mocked(getLocale).mockReturnValue('ar');
    vi.mocked(downloadBinary).mockResolvedValue(
      new Uint8Array([37, 80, 68, 70]),
    );

    await downloadOrderReceiptPdf('order-ar');

    expect(downloadBinary).toHaveBeenCalledWith(
      '/api/v1/customer/orders/order-ar/receipt/pdf',
      { headers: { 'Accept-Language': 'ar' } },
    );
  });
});
