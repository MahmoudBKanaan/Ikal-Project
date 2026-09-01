import { beforeEach, describe, expect, it, vi } from 'vitest';
import { apiRequest } from '@/shared/api/http';
import {
  prepareLocalUploadFile,
  uploadLocalFile,
} from '@/shared/files/native-file-upload';
import { ProfileImageError } from './profile-image-errors';
import {
  createAddress,
  deleteAddress,
  createComplaint,
  createOrder,
  loadCheckoutQuote,
  loadBrandContact,
  loadLegalDocument,
  loadLegalDocuments,
  loadSavedPaymentMethods,
  makeDefaultAddress,
  makeDefaultPaymentMethod,
  deleteSavedPaymentMethod,
  loadLoyalty,
  loadOrder,
  loadOrders,
  loadReorderQuote,
  loadPublicOffers,
  loadRatings,
  loadRatingEligibility,
  requestOrderCancellation,
  sendComplaint,
  uploadComplaintAttachment,
  resolveProfileImageContentType,
  uploadProfileImage,
  updateAddress,
  searchCities,
  loadCity,
  searchNeighborhoods,
  submitRating,
} from './commerce-api';

vi.mock('@/shared/api/http', () => ({
  apiRequest: vi.fn(),
  jsonBody: (body: unknown) => ({
    body: JSON.stringify(body),
    headers: { 'Content-Type': 'application/json' },
  }),
  idempotencyHeaders: (key: string) => ({ 'Idempotency-Key': key }),
}));
vi.mock('@/shared/auth/session-store', () => ({
  clearSession: vi.fn(),
  loadSession: vi.fn(),
}));
vi.mock('@/shared/notifications/push-notifications', () => ({
  unregisterCurrentDevice: vi.fn(),
}));
vi.mock('@/shared/config/runtime', () => ({
  runtime: { apiUrl: 'http://localhost:8080', brandCode: 'LUQMA' },
}));
vi.mock('@/shared/files/native-file-upload', () => ({
  prepareLocalUploadFile: vi.fn(),
  getLocalFileSize: vi.fn(),
  uploadLocalFile: vi.fn(),
}));

describe('commerce API', () => {
  beforeEach(() => {
    vi.mocked(apiRequest).mockReset();
    vi.mocked(uploadLocalFile).mockReset();
    vi.mocked(prepareLocalUploadFile).mockReset();
    vi.unstubAllGlobals();
  });
  it('reads the canonical public rating feed without fallback data', async () => {
    vi.mocked(apiRequest).mockResolvedValue({
      success: true,
      data: {
        average: 4,
        total: 1,
        distribution: { 5: 0, 4: 1, 3: 0, 2: 0, 1: 0 },
        ratings: [],
      },
    });
    await expect(loadRatings('item/1')).resolves.toMatchObject({
      average: 4,
      total: 1,
      distribution: { 4: 1 },
    });
    expect(apiRequest).toHaveBeenCalledWith(
      '/api/v1/public/menu-items/item%2F1/ratings',
      undefined,
    );
  });
  it('loads completed-order rating eligibility for the signed-in customer', async () => {
    vi.mocked(apiRequest).mockResolvedValue({
      success: true,
      data: {
        eligible: true,
        orderId: 'order-1',
        menuItemId: 'item/1',
        alreadyRated: false,
      },
    });

    await expect(loadRatingEligibility('item/1')).resolves.toMatchObject({
      eligible: true,
      orderId: 'order-1',
    });
    expect(apiRequest).toHaveBeenCalledWith(
      '/api/v1/customer/rating-eligibility?menuItemId=item%2F1',
      undefined,
    );
  });
  it('submits the selected score and comment against the completed order', async () => {
    vi.mocked(apiRequest).mockResolvedValue({
      success: true,
      data: { id: 'rating-1', rating: 5, status: 'PENDING_MODERATION' },
    });

    await submitRating('order/1', 'item/1', 5, 'Excellent');

    expect(apiRequest).toHaveBeenCalledWith(
      '/api/v1/customer/orders/order%2F1/rating',
      expect.objectContaining({ method: 'POST' }),
    );
    expect(
      JSON.parse(String(vi.mocked(apiRequest).mock.calls[0]?.[1]?.body)),
    ).toEqual({
      menuItemId: 'item/1',
      rating: 5,
      comment: 'Excellent',
    });
  });
  it('omits a blank comment so the backend can auto-accept the star rating', async () => {
    vi.mocked(apiRequest).mockResolvedValue({
      success: true,
      data: { id: 'rating-2', rating: 4, status: 'APPROVED' },
    });

    await expect(
      submitRating('order/1', 'item/1', 4, '   '),
    ).resolves.toMatchObject({
      status: 'APPROVED',
    });
    expect(
      JSON.parse(String(vi.mocked(apiRequest).mock.calls[0]?.[1]?.body)),
    ).toEqual({
      menuItemId: 'item/1',
      rating: 4,
    });
  });
  it('lists, defaults, and removes customer saved payment methods', async () => {
    vi.mocked(apiRequest).mockResolvedValueOnce({
      success: true,
      data: [{ id: 'card-1', cardBrand: 'MADA', maskedNumber: '•••• 4242' }],
    });
    await expect(loadSavedPaymentMethods()).resolves.toHaveLength(1);
    expect(apiRequest).toHaveBeenLastCalledWith(
      '/api/v1/customer/payment-methods',
      undefined,
    );

    vi.mocked(apiRequest).mockResolvedValueOnce({
      success: true,
      data: { id: 'card-1', defaultMethod: true },
    });
    await makeDefaultPaymentMethod('card/1');
    expect(apiRequest).toHaveBeenLastCalledWith(
      '/api/v1/customer/payment-methods/card%2F1/default',
      expect.objectContaining({ method: 'PUT' }),
    );

    vi.mocked(apiRequest).mockResolvedValueOnce(undefined);
    await deleteSavedPaymentMethod('card/1');
    expect(apiRequest).toHaveBeenLastCalledWith(
      '/api/v1/customer/payment-methods/card%2F1',
      expect.objectContaining({ method: 'DELETE' }),
    );
  });
  it('sends cart inputs only and never client-calculated prices or totals', async () => {
    vi.mocked(apiRequest).mockResolvedValue({
      success: true,
      data: {
        id: 'order',
        status: 'PLACED',
        grandTotal: '26.00',
        currency: 'SAR',
      },
    });
    await createOrder({
      brandId: 'brand',
      outletId: 'outlet',
      salesChannelId: 'channel',
      orderType: 'PICKUP',
      paymentMethod: 'CASH',
      externalOrderId: 'MOBILE-checkout-attempt',
      offerCode: 'LUQMA_MEAL_28',
      lines: [
        {
          key: 'line',
          menuItemId: 'item',
          quantity: 2,
          selections: [{ specificationId: 'spec', optionIds: ['option'] }],
        },
      ],
    });
    const init = vi.mocked(apiRequest).mock.calls[0]?.[1];
    const payload = JSON.parse(String(init?.body));
    expect(payload.items[0]).toEqual({
      menuItemId: 'item',
      quantity: 2,
      modifierIds: [],
      specificationOptionIds: ['option'],
    });
    expect(payload).not.toHaveProperty('grandTotal');
    expect(payload.items[0]).not.toHaveProperty('price');
    expect(payload.externalOrderId).toBe('MOBILE-checkout-attempt');
    expect(payload.paymentMethod).toBe('CASH');
    expect(payload.offerCode).toBe('LUQMA_MEAL_28');
    expect(new Headers(init?.headers).get('Idempotency-Key')).toBe(
      'MOBILE-checkout-attempt',
    );
  });
  it('requests authoritative checkout totals with the owned delivery address', async () => {
    vi.mocked(apiRequest).mockResolvedValue({
      success: true,
      data: {
        subtotal: '26.0000',
        discountTotal: '0.0000',
        deliveryFee: '10.0000',
        taxTotal: '5.4000',
        grandTotal: '41.4000',
        currency: 'SAR',
        estimatedFulfillmentMinutes: 15,
        paymentMethods: ['CASH'],
        lines: [],
      },
    });
    await loadCheckoutQuote({
      brandId: 'brand',
      outletId: 'outlet',
      salesChannelId: 'channel',
      orderType: 'DELIVERY',
      deliveryAddressId: 'address',
      paymentMethod: 'CASH',
      externalOrderId: 'MOBILE-quote-attempt',
      offerCode: 'FAMILY_SHARING',
      lines: [{ key: 'line', menuItemId: 'item', quantity: 1, selections: [] }],
    });
    expect(apiRequest).toHaveBeenCalledWith(
      '/api/v1/customer/quotes',
      expect.objectContaining({ method: 'POST' }),
    );
    const payload = JSON.parse(
      String(vi.mocked(apiRequest).mock.calls[0]?.[1]?.body),
    );
    expect(payload.deliveryAddressId).toBe('address');
    expect(payload.offerCode).toBe('FAMILY_SHARING');
    expect(payload).not.toHaveProperty('subtotal');
    expect(payload).not.toHaveProperty('grandTotal');
  });
  it('uses authenticated customer self-service order and address endpoints', async () => {
    vi.mocked(apiRequest).mockResolvedValue({ success: true, data: {} });
    await loadOrders();
    await loadOrder('order/1');
    await loadReorderQuote('order/1');
    await requestOrderCancellation('order/1');
    await createAddress({
      label: 'Home',
      cityId: 'abha-city',
      neighborhoodId: 'abha-center',
      addressLine: 'Street 1',
      latitude: 18.2164,
      longitude: 42.5053,
    });
    await updateAddress('address/1', {
      label: 'Home',
      cityId: 'abha-city',
      neighborhoodId: 'abha-mahalah',
      addressLine: '12 King Fahd Road',
      latitude: 18.223457,
      longitude: 42.512346,
    });
    expect(vi.mocked(apiRequest).mock.calls.map((call) => call[0])).toEqual([
      '/api/v1/customer/orders?size=20',
      '/api/v1/customer/orders/order%2F1',
      '/api/v1/customer/orders/order%2F1/reorder-quote',
      '/api/v1/customer/orders/order%2F1/cancel-request',
      '/api/v1/customer/addresses',
      '/api/v1/customer/addresses/address%2F1',
    ]);
    const addressPayload = JSON.parse(
      String(vi.mocked(apiRequest).mock.calls[4]?.[1]?.body),
    );
    expect(addressPayload).toEqual({
      label: 'Home',
      cityId: 'abha-city',
      neighborhoodId: 'abha-center',
      addressLine: 'Street 1',
      latitude: 18.2164,
      longitude: 42.5053,
    });
    const updateCall = vi.mocked(apiRequest).mock.calls[5];
    expect(updateCall?.[1]?.method).toBe('PATCH');
    expect(JSON.parse(String(updateCall?.[1]?.body))).toMatchObject({
      neighborhoodId: 'abha-mahalah',
      latitude: 18.223457,
      longitude: 42.512346,
    });
    await searchCities('أبها');
    await searchNeighborhoods('abha-city', 'وسط');
    await loadCity('abha-city');
    expect(vi.mocked(apiRequest).mock.calls.at(-3)?.[0]).toContain(
      '/api/v1/public/locations/cities?page=0&size=50&query=',
    );
    expect(vi.mocked(apiRequest).mock.calls.at(-2)?.[0]).toContain(
      '/api/v1/public/locations/cities/abha-city/neighborhoods?',
    );
    expect(vi.mocked(apiRequest).mock.calls.at(-1)?.[0]).toBe(
      '/api/v1/public/locations/cities/abha-city',
    );
  });
  it('marks a saved address as default and deletes it by id', async () => {
    vi.mocked(apiRequest).mockResolvedValueOnce({
      success: true,
      data: { id: 'address-2', defaultAddress: true },
    });
    await makeDefaultAddress('address/2');
    expect(apiRequest).toHaveBeenLastCalledWith(
      '/api/v1/customer/addresses/address%2F2/default',
      expect.objectContaining({ method: 'POST' }),
    );

    vi.mocked(apiRequest).mockResolvedValueOnce(undefined);
    await deleteAddress('address/2');
    expect(apiRequest).toHaveBeenLastCalledWith(
      '/api/v1/customer/addresses/address%2F2',
      expect.objectContaining({ method: 'DELETE' }),
    );
  });
  it('uses complaint, legal, loyalty, and offers contracts without fallback payloads', async () => {
    vi.mocked(apiRequest).mockResolvedValue({ success: true, data: {} });
    await createComplaint({
      brandId: 'brand',
      orderId: 'order',
      category: 'DELIVERY',
      subject: 'Late',
      description: 'Delivery was late',
    });
    await loadLegalDocuments();
    await loadLegalDocument('PRIVACY_POLICY');
    await loadBrandContact();
    await loadLoyalty();
    await loadPublicOffers();
    expect(vi.mocked(apiRequest).mock.calls.map((call) => call[0])).toEqual([
      '/api/v1/customer/complaints',
      '/api/v1/public/legal-documents',
      '/api/v1/public/legal-documents/PRIVACY_POLICY',
      '/api/v1/public/brands/LUQMA/contact',
      '/api/v1/customer/loyalty',
      '/api/v1/public/offers?brandCode=LUQMA&size=20',
    ]);
    const complaintPayload = JSON.parse(
      String(vi.mocked(apiRequest).mock.calls[0]?.[1]?.body),
    );
    expect(complaintPayload).toEqual({
      brandId: 'brand',
      orderId: 'order',
      category: 'DELIVERY',
      subject: 'Late',
      description: 'Delivery was late',
    });
  });

  it('scopes the public offer request to the unique cart menu items', async () => {
    vi.mocked(apiRequest).mockResolvedValue({ success: true, data: {} });

    await loadPublicOffers(['item/b', 'item-a', 'item/b']);

    expect(apiRequest).toHaveBeenCalledWith(
      '/api/v1/public/offers?brandCode=LUQMA&size=20&menuItemId=item-a&menuItemId=item%2Fb',
      undefined,
    );
  });

  it('preserves every menu-item target returned for an offer', async () => {
    vi.mocked(apiRequest).mockResolvedValue({
      success: true,
      data: {
        content: [
          {
            id: 'campaign',
            code: 'MEAL_DEAL',
            menuItemId: 'wrap',
            menuItemIds: ['wrap', 'drink', 'wrap'],
            startsAt: '2026-01-01T00:00:00Z',
          },
        ],
      },
    });

    const page = await loadPublicOffers();

    expect(page.content[0]?.menuItemIds).toEqual(['wrap', 'drink']);
  });

  it('uploads a validated profile photo through the signed private upload lifecycle', async () => {
    const fetchMock = vi.fn<typeof fetch>();
    vi.stubGlobal('fetch', fetchMock);
    vi.mocked(prepareLocalUploadFile).mockResolvedValue({
      uri: 'file:///profile.jpg',
      sizeBytes: 12,
    });
    vi.mocked(uploadLocalFile).mockResolvedValue(200);
    vi.mocked(apiRequest)
      .mockResolvedValueOnce({
        success: true,
        data: {
          uploadRequestId: 'upload/1',
          safeDisplayFilename: 'profile.jpg',
          upload: {
            uploadUrl: 'https://storage.example.test/private-upload',
            expiresAt: '2026-08-13T12:00:00Z',
            requiredHeaders: { 'Content-Type': 'image/jpeg' },
          },
        },
      })
      .mockResolvedValueOnce({
        success: true,
        data: {
          profileImageFileId: 'file-1',
          profileImageUrl: 'https://storage.example.test/private-download',
          profileImageUrlExpiresAt: '2026-08-13T12:05:00Z',
        },
      });

    await expect(
      uploadProfileImage({
        uri: 'file:///profile.jpg',
        fileName: 'profile.jpg',
        mimeType: 'image/jpeg',
        fileSize: 12,
      }),
    ).resolves.toMatchObject({ profileImageFileId: 'file-1' });

    expect(apiRequest).toHaveBeenNthCalledWith(
      1,
      '/api/v1/customer/profile/image/upload-request',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify({
          originalFilename: 'profile.jpg',
          contentType: 'image/jpeg',
          sizeBytes: 12,
        }),
      }),
    );
    expect(uploadLocalFile).toHaveBeenCalledWith(
      'https://storage.example.test/private-upload',
      'file:///profile.jpg',
      { 'Content-Type': 'image/jpeg' },
    );
    expect(fetchMock).not.toHaveBeenCalled();
    expect(apiRequest).toHaveBeenNthCalledWith(
      2,
      '/api/v1/customer/profile/image/upload-request/upload%2F1/complete',
      expect.objectContaining({ method: 'POST' }),
    );
  });

  it('infers the profile image type and size for native picker assets without metadata', async () => {
    vi.mocked(prepareLocalUploadFile).mockResolvedValue({
      uri: 'file:///cache/copied-44.jpg',
      sizeBytes: 2048,
    });
    vi.mocked(uploadLocalFile).mockResolvedValue(200);
    vi.mocked(apiRequest)
      .mockResolvedValueOnce({
        success: true,
        data: {
          uploadRequestId: 'upload/native',
          safeDisplayFilename: 'camera.jpg',
          upload: {
            uploadUrl: 'https://storage.example.test/private-upload',
            expiresAt: '2026-08-13T12:00:00Z',
            requiredHeaders: { 'Content-Type': 'image/jpeg' },
          },
        },
      })
      .mockResolvedValueOnce({
        success: true,
        data: {
          profileImageFileId: 'file-native',
          profileImageUrl: 'https://storage.example.test/private-download',
          profileImageUrlExpiresAt: '2026-08-13T12:05:00Z',
        },
      });

    expect(
      resolveProfileImageContentType({
        uri: 'content://media/external/images/media/44.jpg',
      }),
    ).toBe('image/jpeg');

    await expect(
      uploadProfileImage({
        uri: 'content://media/external/images/media/44.jpg',
      }),
    ).resolves.toMatchObject({ profileImageFileId: 'file-native' });

    expect(prepareLocalUploadFile).toHaveBeenCalledWith(
      'content://media/external/images/media/44.jpg',
    );
    expect(uploadLocalFile).toHaveBeenCalledWith(
      'https://storage.example.test/private-upload',
      'file:///cache/copied-44.jpg',
      { 'Content-Type': 'image/jpeg' },
    );
    expect(
      JSON.parse(String(vi.mocked(apiRequest).mock.calls[0]?.[1]?.body)),
    ).toEqual(
      expect.objectContaining({
        contentType: 'image/jpeg',
        sizeBytes: 2048,
      }),
    );
  });

  it('stops the profile photo flow when the native storage upload fails', async () => {
    vi.mocked(prepareLocalUploadFile).mockResolvedValue({
      uri: 'file:///profile.jpg',
      sizeBytes: 12,
    });
    vi.mocked(uploadLocalFile).mockResolvedValue(403);
    vi.mocked(apiRequest).mockResolvedValueOnce({
      success: true,
      data: {
        uploadRequestId: 'upload/failed',
        safeDisplayFilename: 'profile.jpg',
        upload: {
          uploadUrl: 'https://storage.example.test/private-upload',
          expiresAt: '2026-08-13T12:00:00Z',
          requiredHeaders: { 'Content-Type': 'image/jpeg' },
        },
      },
    });

    await expect(
      uploadProfileImage({
        uri: 'file:///profile.jpg',
        fileName: 'profile.jpg',
        mimeType: 'image/jpeg',
        fileSize: 12,
      }),
    ).rejects.toMatchObject({
      name: 'ProfileImageError',
      code: 'UPLOAD_URL_EXPIRED',
    });
    expect(apiRequest).toHaveBeenCalledTimes(1);
  });

  it('rejects oversized or unsupported profile images before requesting an upload grant', async () => {
    await expect(
      uploadProfileImage({
        uri: 'file:///profile.gif',
        fileName: 'profile.gif',
        mimeType: 'image/gif',
        fileSize: 3,
      }),
    ).rejects.toBeInstanceOf(ProfileImageError);
    await expect(
      uploadProfileImage({
        uri: 'file:///profile.heic',
        fileName: 'profile.heic',
        mimeType: 'image/heic',
        fileSize: 1024,
      }),
    ).rejects.toMatchObject({ code: 'UNSUPPORTED_FORMAT' });

    vi.mocked(prepareLocalUploadFile).mockResolvedValue({
      uri: 'file:///large.jpg',
      sizeBytes: 5 * 1024 * 1024 + 1,
    });
    await expect(
      uploadProfileImage({
        uri: 'file:///large.jpg',
        fileName: 'large.jpg',
        mimeType: 'image/jpeg',
        fileSize: 5 * 1024 * 1024 + 1,
      }),
    ).rejects.toMatchObject({ code: 'IMAGE_INVALID_SIZE' });
    expect(apiRequest).not.toHaveBeenCalled();
  });

  it.each(['image/jpeg', 'image/png', 'image/webp'] as const)(
    'accepts a valid %s profile image after measuring the native file',
    async (mimeType) => {
      const extension =
        mimeType === 'image/png'
          ? 'png'
          : mimeType === 'image/webp'
            ? 'webp'
            : 'jpg';
      vi.mocked(prepareLocalUploadFile).mockResolvedValue({
        uri: `file:///profile.${extension}`,
        sizeBytes: 2048,
      });
      vi.mocked(uploadLocalFile).mockResolvedValue(200);
      vi.mocked(apiRequest)
        .mockResolvedValueOnce({
          success: true,
          data: {
            uploadRequestId: `upload/${extension}`,
            safeDisplayFilename: `profile.${extension}`,
            upload: {
              uploadUrl: 'https://storage.example.test/private-upload',
              expiresAt: '2026-08-13T12:00:00Z',
              requiredHeaders: {
                'Content-Type': mimeType,
                'Content-Length': '9999',
              },
            },
          },
        })
        .mockResolvedValueOnce({
          success: true,
          data: {
            profileImageFileId: `file-${extension}`,
            profileImageUrl: 'https://storage.example.test/private-download',
            profileImageUrlExpiresAt: '2026-08-13T12:05:00Z',
          },
        });

      await expect(
        uploadProfileImage({
          uri: `file:///profile.${extension}`,
          fileName: `profile.${extension}`,
          mimeType,
          fileSize: 12,
        }),
      ).resolves.toMatchObject({ profileImageFileId: `file-${extension}` });
      expect(
        JSON.parse(String(vi.mocked(apiRequest).mock.calls[0]?.[1]?.body)),
      ).toEqual(
        expect.objectContaining({
          contentType: mimeType,
          sizeBytes: 2048,
        }),
      );
    },
  );

  it('maps completion and session failures to typed profile image errors', async () => {
    vi.mocked(prepareLocalUploadFile).mockResolvedValue({
      uri: 'file:///profile.jpg',
      sizeBytes: 12,
    });
    vi.mocked(uploadLocalFile).mockResolvedValue(200);
    const { ApiError } = await import('@/shared/api/errors');
    vi.mocked(apiRequest)
      .mockResolvedValueOnce({
        success: true,
        data: {
          uploadRequestId: 'upload/complete-fail',
          safeDisplayFilename: 'profile.jpg',
          upload: {
            uploadUrl: 'https://storage.example.test/private-upload',
            expiresAt: '2026-08-13T12:00:00Z',
            requiredHeaders: { 'Content-Type': 'image/jpeg' },
          },
        },
      })
      .mockRejectedValueOnce(
        new ApiError(
          'VALIDATION',
          'mismatch',
          400,
          undefined,
          undefined,
          'upload.file.signature_mismatch',
        ),
      );

    await expect(
      uploadProfileImage({
        uri: 'file:///profile.jpg',
        fileName: 'profile.jpg',
        mimeType: 'image/jpeg',
        fileSize: 12,
      }),
    ).rejects.toMatchObject({
      code: 'COMPLETION_FAILED',
      diagnosticCode: 'upload.file.signature_mismatch',
    });

    vi.mocked(apiRequest).mockReset();
    vi.mocked(apiRequest).mockRejectedValueOnce(
      new ApiError('UNAUTHORIZED', 'auth', 401),
    );
    await expect(
      uploadProfileImage({
        uri: 'file:///profile.jpg',
        fileName: 'profile.jpg',
        mimeType: 'image/jpeg',
        fileSize: 12,
      }),
    ).rejects.toMatchObject({ code: 'AUTH_EXPIRED' });
  });

  it('runs the full complaint attachment upload, complaint creation, and linking flow', async () => {
    const fetchMock = vi.fn<typeof fetch>();
    vi.stubGlobal('fetch', fetchMock);
    vi.mocked(prepareLocalUploadFile).mockResolvedValue({
      uri: 'file:///receipt.pdf',
      sizeBytes: 7,
    });
    vi.mocked(uploadLocalFile).mockResolvedValue(200);
    vi.mocked(apiRequest)
      .mockResolvedValueOnce({
        success: true,
        data: {
          uploadRequestId: 'upload/complaint',
          safeDisplayFilename: 'receipt.pdf',
          upload: {
            uploadUrl: 'https://storage.test/upload',
            expiresAt: '2026-08-15T20:00:00Z',
            requiredHeaders: { 'Content-Type': 'application/pdf' },
          },
        },
      })
      .mockResolvedValueOnce({
        success: true,
        data: {
          fileAssetId: 'file/receipt',
          safeDisplayFilename: 'receipt.pdf',
        },
      })
      .mockResolvedValueOnce({
        success: true,
        data: {
          id: 'complaint/1',
          brandId: 'brand',
          category: 'PAYMENT',
          subject: 'Receipt',
          status: 'OPEN',
          createdAt: '2026-08-15T19:00:00Z',
        },
      })
      .mockResolvedValueOnce({ success: true, data: { id: 'attachment/1' } });

    await expect(
      sendComplaint(
        {
          brandId: 'brand',
          orderId: 'order',
          category: 'PAYMENT',
          subject: 'Receipt',
          description: 'Please review the receipt',
        },
        [
          {
            uri: 'file:///receipt.pdf',
            name: 'receipt.pdf',
            mimeType: 'application/pdf',
            size: 7,
          },
        ],
      ),
    ).resolves.toMatchObject({ id: 'complaint/1' });

    expect(vi.mocked(apiRequest).mock.calls.map((call) => call[0])).toEqual([
      '/api/v1/customer/complaints/attachments/upload-request',
      '/api/v1/customer/complaints/attachments/upload-request/upload%2Fcomplaint/complete',
      '/api/v1/customer/complaints',
      '/api/v1/customer/complaints/complaint%2F1/attachments',
    ]);
    expect(uploadLocalFile).toHaveBeenCalledWith(
      'https://storage.test/upload',
      'file:///receipt.pdf',
      { 'Content-Type': 'application/pdf' },
    );
    expect(fetchMock).not.toHaveBeenCalled();
    expect(
      JSON.parse(String(vi.mocked(apiRequest).mock.calls[3]?.[1]?.body)),
    ).toEqual({ fileAssetId: 'file/receipt' });
  });

  it('stops the complaint flow when the native attachment upload fails', async () => {
    vi.mocked(apiRequest).mockResolvedValueOnce({
      success: true,
      data: {
        uploadRequestId: 'upload/failed',
        safeDisplayFilename: 'receipt.pdf',
        upload: {
          uploadUrl: 'https://storage.test/upload',
          expiresAt: '2026-08-15T20:00:00Z',
          requiredHeaders: { 'Content-Type': 'application/pdf' },
        },
      },
    });
    vi.mocked(prepareLocalUploadFile).mockResolvedValue({
      uri: 'file:///receipt.pdf',
      sizeBytes: 7,
    });
    vi.mocked(uploadLocalFile).mockResolvedValue(403);

    await expect(
      sendComplaint(
        {
          brandId: 'brand',
          category: 'OTHER',
          subject: 'Problem',
          description: 'Description',
        },
        [
          {
            uri: 'file:///receipt.pdf',
            name: 'receipt.pdf',
            mimeType: 'application/pdf',
            size: 7,
          },
        ],
      ),
    ).rejects.toThrow('attachment upload failed');

    expect(apiRequest).toHaveBeenCalledTimes(1);
  });

  it('rejects invalid complaint attachments before requesting storage', async () => {
    await expect(
      uploadComplaintAttachment({
        uri: 'file:///script.js',
        name: 'script.js',
        mimeType: 'application/javascript',
        size: 10,
      }),
    ).rejects.toThrow('selected attachment is invalid');
    await expect(
      sendComplaint(
        {
          brandId: 'brand',
          category: 'OTHER',
          subject: 'Problem',
          description: 'Description',
        },
        Array.from({ length: 4 }, (_, index) => ({
          uri: `file:///${index}.pdf`,
          name: `${index}.pdf`,
          mimeType: 'application/pdf',
          size: 1,
        })),
      ),
    ).rejects.toThrow('at most 3 attachments');
    expect(apiRequest).not.toHaveBeenCalled();
  });
});
