import { beforeEach, describe, expect, it, vi } from 'vitest';
import { apiRequest } from '@/shared/api/http';
import { createAddress, createComplaint, createOrder, loadLegalDocument, loadLoyalty, loadOrder, loadOrders, loadPublicOffers, loadRatings, requestOrderCancellation } from './commerce-api';

vi.mock('@/shared/api/http', () => ({ apiRequest: vi.fn(), jsonBody: (body: unknown) => ({ body: JSON.stringify(body), headers: { 'Content-Type': 'application/json' } }), idempotencyHeaders: () => ({ 'Idempotency-Key': 'test-key' }) }));
vi.mock('@/shared/auth/session-store', () => ({ clearSession: vi.fn(), loadSession: vi.fn() }));

describe('commerce API', () => {
  beforeEach(() => vi.mocked(apiRequest).mockReset());
  it('reads the canonical public rating feed without fallback data', async () => {
    vi.mocked(apiRequest).mockResolvedValue({ success: true, data: { average: 4, total: 1, ratings: [] } });
    await expect(loadRatings('item/1')).resolves.toMatchObject({ average: 4, total: 1 });
    expect(apiRequest).toHaveBeenCalledWith('/api/v1/public/menu-items/item%2F1/ratings', undefined);
  });
  it('sends cart inputs only and never client-calculated prices or totals', async () => {
    vi.mocked(apiRequest).mockResolvedValue({ success: true, data: { id: 'order', status: 'PLACED', grandTotal: '26.00', currency: 'SAR' } });
    await createOrder({ brandId: 'brand', outletId: 'outlet', salesChannelId: 'channel', orderType: 'PICKUP', lines: [{ key: 'line', menuItemId: 'item', quantity: 2, selections: [{ specificationId: 'spec', optionIds: ['option'] }] }] });
    const init = vi.mocked(apiRequest).mock.calls[0]?.[1]; const payload = JSON.parse(String(init?.body));
    expect(payload.items[0]).toEqual({ menuItemId: 'item', quantity: 2, modifierIds: [], specificationOptionIds: ['option'] });
    expect(payload).not.toHaveProperty('grandTotal'); expect(payload.items[0]).not.toHaveProperty('price');
    expect(new Headers(init?.headers).get('Idempotency-Key')).toBe('test-key');
  });
  it('uses authenticated customer self-service order and address endpoints', async () => {
    vi.mocked(apiRequest).mockResolvedValue({ success: true, data: {} });
    await loadOrders();
    await loadOrder('order/1');
    await requestOrderCancellation('order/1');
    await createAddress({ label: 'Home', city: 'Abha', district: 'Al Nakheel', addressLine: 'Street 1' });
    expect(vi.mocked(apiRequest).mock.calls.map(call => call[0])).toEqual([
      '/api/v1/customer/orders?size=20',
      '/api/v1/customer/orders/order%2F1',
      '/api/v1/customer/orders/order%2F1/cancel-request',
      '/api/v1/customer/addresses',
    ]);
    const addressPayload = JSON.parse(String(vi.mocked(apiRequest).mock.calls[3]?.[1]?.body));
    expect(addressPayload).toEqual({ label: 'Home', city: 'Abha', district: 'Al Nakheel', addressLine: 'Street 1' });
  });
  it('uses complaint, legal, loyalty, and offers contracts without fallback payloads', async () => {
    vi.mocked(apiRequest).mockResolvedValue({ success: true, data: {} });
    await createComplaint({ brandId: 'brand', orderId: 'order', category: 'DELIVERY', subject: 'Late', description: 'Delivery was late' });
    await loadLegalDocument('PRIVACY_POLICY');
    await loadLoyalty();
    await loadPublicOffers();
    expect(vi.mocked(apiRequest).mock.calls.map(call => call[0])).toEqual([
      '/api/v1/customer/complaints',
      '/api/v1/public/legal-documents/PRIVACY_POLICY',
      '/api/v1/customer/loyalty',
      '/api/v1/public/offers?brandCode=LUQMA&size=20',
    ]);
    const complaintPayload = JSON.parse(String(vi.mocked(apiRequest).mock.calls[0]?.[1]?.body));
    expect(complaintPayload).toEqual({ brandId: 'brand', orderId: 'order', category: 'DELIVERY', subject: 'Late', description: 'Delivery was late' });
  });
});
