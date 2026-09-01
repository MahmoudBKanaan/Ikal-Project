import { apiRequest, idempotencyHeaders, jsonBody } from '@/shared/api/http';
import { clearSession, loadSession } from '@/shared/auth/session-store';
import { unregisterCurrentDevice } from '@/shared/notifications/push-notifications';
import { clearPrivateClientState } from '@/shared/auth/private-state-cleanup';
import type { CartLineInput } from '@/features/cart/store';
import { runtime } from '@/shared/config/runtime';
import {
  prepareLocalUploadFile,
  uploadLocalFile,
} from '@/shared/files/native-file-upload';
import {
  ProfileImageError,
  profileImageErrorMessage,
  toProfileImageError,
} from './profile-image-errors';

interface Envelope<T> {
  success?: boolean;
  data?: T;
}
export interface PublicRating {
  id?: string;
  displayName?: string;
  rating?: number;
  comment?: string;
  createdAt?: string;
  verifiedPurchase?: boolean;
  status?: string;
}
export interface RatingFeed {
  average?: number | string;
  total?: number;
  distribution?: Partial<Record<number, number>>;
  ratings?: PublicRating[];
}
export interface RatingEligibility {
  eligible: boolean;
  orderId?: string | null;
  menuItemId: string;
  alreadyRated: boolean;
}
export interface CustomerAddress {
  id: string;
  label: string;
  city: string;
  district: string;
  cityId?: string | null;
  neighborhoodId?: string | null;
  cityAr?: string | null;
  cityEn?: string | null;
  districtAr?: string | null;
  districtEn?: string | null;
  locationResolutionStatus?: 'RESOLVED' | 'UNRESOLVED' | 'AMBIGUOUS';
  addressLine: string;
  latitude?: number;
  longitude?: number;
  defaultAddress?: boolean;
}
export interface SavedPaymentMethod {
  id: string;
  method: 'CARD' | 'MADA';
  cardBrand: 'MADA' | 'VISA' | 'MASTERCARD' | 'AMEX' | 'OTHER';
  maskedNumber: string;
  expiryMonth?: number;
  expiryYear?: number;
  defaultMethod: boolean;
  createdAt: string;
}
export interface CustomerProfile {
  id: string;
  fullName?: string;
  phone?: string;
  email?: string;
  status?: string;
  profileImageFileId?: string;
  profileImageUrl?: string;
  profileImageUrlExpiresAt?: string;
}
export interface ProfileImageAsset {
  uri: string;
  fileName?: string | null;
  mimeType?: string | null;
  fileSize?: number | null;
  uploadFilename?: string;
}
interface ProfileImageUploadGrant {
  uploadRequestId: string;
  safeDisplayFilename: string;
  upload: {
    uploadUrl: string;
    expiresAt: string;
    requiredHeaders: Record<string, string>;
  };
}
interface ProfileImageUploadResult {
  profileImageFileId: string;
  profileImageUrl: string;
  profileImageUrlExpiresAt: string;
}
export const MAX_PROFILE_IMAGE_BYTES = 5 * 1024 * 1024;
export const PROFILE_IMAGE_CONTENT_TYPES = new Set([
  'image/jpeg',
  'image/png',
  'image/webp',
]);
export interface OrderCreated {
  id: string;
  orderNumber?: string;
  status: string;
  grandTotal: string;
  currency: string;
  placedAt?: string;
}
export interface CheckoutQuote {
  subtotal: string;
  discountTotal: string;
  deliveryFee: string;
  taxTotal: string;
  taxRate?: string;
  grandTotal: string;
  currency: string;
  estimatedFulfillmentMinutes: number;
  paymentMethods: ('CASH' | 'MADA' | 'APPLE_PAY' | 'CARD')[];
  lines: {
    menuItemId: string;
    quantity: number;
    unitPrice: string;
    totalPrice: string;
  }[];
  appliedOffers: AppliedOffer[];
}
export interface AppliedOffer {
  id: string;
  code: string;
  titleEn: string;
  titleAr: string;
  discountAmount: string;
  explanationEn: string;
  explanationAr: string;
}
export interface PageResult<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}
export interface CustomerOrderSummary {
  id: string;
  orderNumber?: string;
  brandId: string;
  outletId: string;
  outletNameEn?: string | null;
  outletNameAr?: string | null;
  outletLatitude?: string | number | null;
  outletLongitude?: string | number | null;
  orderType: 'PICKUP' | 'DELIVERY';
  status: string;
  grandTotal: string;
  currency: string;
  placedAt?: string;
  firstItemMenuItemId?: string | null;
  firstItemImageFileId?: string | null;
}
export interface CustomerOrderItem {
  id: string;
  menuItemId: string;
  nameEn?: string;
  nameAr?: string;
  quantity: number;
  unitPrice: string;
  totalPrice: string;
  status: string;
  modifiers: {
    id: string;
    modifierId: string;
    nameEn?: string;
    nameAr?: string;
    priceDelta: string;
  }[];
  specifications?: {
    id: string;
    specificationId: string;
    optionId: string;
    specificationNameEn?: string;
    specificationNameAr?: string;
    optionNameEn?: string;
    optionNameAr?: string;
    priceDelta: string;
  }[];
}
export interface CustomerOrderDetail extends CustomerOrderSummary {
  deliveryAddressLabel?: string;
  deliveryCity?: string;
  deliveryDistrict?: string;
  deliveryAddressLine?: string;
  salesChannelId: string;
  subtotal: string;
  discountTotal: string;
  deliveryFee: string;
  taxTotal: string;
  taxRate?: string;
  customerNote?: string;
  createdAt?: string;
  items: CustomerOrderItem[];
  appliedOffers: AppliedOffer[];
}

export interface CustomerReorderQuote {
  brandId: string;
  outletId: string;
  salesChannelId: string;
  orderType: 'PICKUP' | 'DELIVERY';
  customerNote?: string;
  subtotal: string;
  discountTotal: string;
  grandTotal: string;
  currency: string;
  appliedOffers: AppliedOffer[];
  items: {
    menuItemId: string;
    quantity: number;
    modifierIds: string[];
    selections: { specificationId: string; optionIds: string[] }[];
  }[];
}
export interface PaymentResult {
  id?: string;
  orderId: string;
  status: string;
  providerReference?: string;
  amount: string;
  currency: string;
  paymentMethod?: string;
  maskedPan?: string;
}
export interface OrderTransition {
  orderId: string;
  status: string;
  changedAt: string;
}
export interface CreateOrderContext {
  brandId: string;
  outletId: string;
  salesChannelId: string;
  orderType: 'PICKUP' | 'DELIVERY';
  deliveryAddressId?: string;
  paymentMethod: 'CASH';
  externalOrderId: string;
  customerNote?: string;
  offerCode?: string;
  lines: CartLineInput[];
}
export interface CustomerComplaint {
  id: string;
  orderId?: string;
  brandId: string;
  category: string;
  subject: string;
  status: string;
  createdAt: string;
  closedAt?: string;
}
export interface CreateComplaintInput {
  brandId: string;
  orderId?: string;
  category:
    | 'FOOD_QUALITY'
    | 'ORDER_ACCURACY'
    | 'DELIVERY'
    | 'SERVICE'
    | 'PAYMENT'
    | 'REFUND'
    | 'OTHER';
  subject: string;
  description: string;
}
export interface ComplaintAttachmentAsset {
  uri: string;
  name: string;
  mimeType?: string | null;
  size?: number | null;
}
interface ComplaintAttachmentUploadGrant {
  uploadRequestId: string;
  safeDisplayFilename: string;
  upload: {
    uploadUrl: string;
    expiresAt: string;
    requiredHeaders: Record<string, string>;
  };
}
interface ComplaintAttachmentUploadResult {
  fileAssetId: string;
  safeDisplayFilename: string;
}
const MAX_COMPLAINT_ATTACHMENT_BYTES = 10 * 1024 * 1024;
const COMPLAINT_ATTACHMENT_TYPES = new Set([
  'image/jpeg',
  'image/png',
  'image/webp',
  'application/pdf',
]);
const COMPLAINT_ATTACHMENT_EXTENSION_TYPES: Record<string, string> = {
  jpg: 'image/jpeg',
  jpeg: 'image/jpeg',
  png: 'image/png',
  webp: 'image/webp',
  pdf: 'application/pdf',
};
export interface LegalDocument {
  type: string;
  version: string;
  title: string;
  body: string;
  publishedAt: string;
}
export interface BrandContact {
  brandCode: string;
  phone: string;
  email: string;
  googleMapsUrl: string;
  instagramUrl: string;
  tiktokUrl: string;
  snapchatUrl: string;
}
export interface LoyaltyAccount {
  accountId: string;
  pointsBalance: number;
  availablePoints: number;
  walletCurrency: string;
  walletBalance: string;
  lifetimePointsEarned: number;
  lifetimePointsRedeemed: number;
  tierCode: string;
  tierName: string;
  tierNameEn: string;
  tierNameAr: string;
  nextTierPoints?: number | null;
  pointsExpiring: number;
  pointsExpiryAt?: string | null;
}
export interface PublicOffer {
  id: string;
  code: string;
  title?: string;
  titleAr?: string;
  titleEn?: string;
  description?: string;
  descriptionAr?: string;
  descriptionEn?: string;
  terms?: string | null;
  price?: string | number | null;
  currency?: string | null;
  menuItemId?: string | null;
  menuItemIds?: string[];
  discountType?: 'PERCENTAGE' | 'FIXED_AMOUNT' | 'FIXED_ITEM_PRICE' | null;
  discountValue?: string | number | null;
  minimumSubtotal?: string | number | null;
  combinable?: boolean;
  imageUrl?: string | null;
  startsAt: string;
  endsAt?: string | null;
}

async function unwrap<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await apiRequest<Envelope<T>>(path, init);
  if (response.data === undefined)
    throw new Error('Backend response data is missing');
  return response.data;
}

export const loadRatings = (menuItemId: string) =>
  unwrap<RatingFeed>(
    `/api/v1/public/menu-items/${encodeURIComponent(menuItemId)}/ratings`,
  );
export const loadRatingEligibility = (menuItemId: string) =>
  unwrap<RatingEligibility>(
    `/api/v1/customer/rating-eligibility?menuItemId=${encodeURIComponent(menuItemId)}`,
  );
export const loadAddresses = () =>
  unwrap<CustomerAddress[]>('/api/v1/customer/addresses');

function locationQuery(query?: string) {
  const params = new URLSearchParams({ page: '0', size: '50' });
  if (query?.trim()) params.set('query', query.trim());
  return params.toString();
}

export function searchCities(query?: string) {
  return unwrap<LocationPage<LocationRecord>>(
    `/api/v1/public/locations/cities?${locationQuery(query)}`,
  );
}

export function loadCity(cityId: string) {
  return unwrap<LocationRecord>(
    `/api/v1/public/locations/cities/${encodeURIComponent(cityId)}`,
  );
}

export function searchNeighborhoods(cityId: string, query?: string) {
  return unwrap<LocationPage<LocationRecord>>(
    `/api/v1/public/locations/cities/${encodeURIComponent(cityId)}/neighborhoods?${locationQuery(query)}`,
  );
}

export function isResolvedAddress(address: CustomerAddress) {
  return Boolean(
    address.locationResolutionStatus === 'RESOLVED' &&
    address.cityId &&
    address.neighborhoodId,
  );
}
export const loadSavedPaymentMethods = () =>
  unwrap<SavedPaymentMethod[]>('/api/v1/customer/payment-methods');
export const makeDefaultPaymentMethod = (paymentMethodId: string) =>
  unwrap<SavedPaymentMethod>(
    `/api/v1/customer/payment-methods/${encodeURIComponent(paymentMethodId)}/default`,
    { method: 'PUT', headers: idempotencyHeaders() },
  );
export async function deleteSavedPaymentMethod(
  paymentMethodId: string,
): Promise<void> {
  await apiRequest(
    `/api/v1/customer/payment-methods/${encodeURIComponent(paymentMethodId)}`,
    { method: 'DELETE', headers: idempotencyHeaders() },
  );
}
export const loadProfile = () =>
  unwrap<CustomerProfile>('/api/v1/customer/profile');
export const loadOrders = () =>
  unwrap<PageResult<CustomerOrderSummary>>('/api/v1/customer/orders?size=20');
export const loadOrderHistory = (status?: string) =>
  unwrap<PageResult<CustomerOrderSummary>>(
    `/api/v1/customer/orders?size=20${status ? `&status=${encodeURIComponent(status)}` : ''}`,
  );
export const loadOrder = (orderId: string) =>
  unwrap<CustomerOrderDetail>(
    `/api/v1/customer/orders/${encodeURIComponent(orderId)}`,
  );
export const loadPayment = (orderId: string) =>
  unwrap<PaymentResult>(
    `/api/v1/customer/orders/${encodeURIComponent(orderId)}/payment`,
  );

export function submitRating(
  orderId: string,
  menuItemId: string,
  rating: number,
  comment: string,
) {
  const trimmedComment = comment.trim();
  const body = jsonBody({
    menuItemId,
    rating,
    ...(trimmedComment ? { comment: trimmedComment } : {}),
  });
  return unwrap<PublicRating>(
    `/api/v1/customer/orders/${encodeURIComponent(orderId)}/rating`,
    {
      method: 'POST',
      ...body,
      headers: { ...body.headers, ...idempotencyHeaders() },
    },
  );
}

function checkoutRequest(context: CreateOrderContext) {
  return {
    brandId: context.brandId,
    outletId: context.outletId,
    salesChannelId: context.salesChannelId,
    orderType: context.orderType,
    deliveryAddressId: context.deliveryAddressId,
    paymentMethod: context.paymentMethod,
    externalOrderId: context.externalOrderId,
    offerCode: context.offerCode,
    customerNote: context.customerNote,
    items: context.lines.map((line) => ({
      menuItemId: line.menuItemId,
      quantity: line.quantity,
      modifierIds: line.modifierIds ?? [],
      specificationOptionIds: line.selections.flatMap(
        (selection) => selection.optionIds,
      ),
    })),
  };
}

export function loadCheckoutQuote(context: CreateOrderContext) {
  const body = jsonBody(checkoutRequest(context));
  return unwrap<CheckoutQuote>('/api/v1/customer/quotes', {
    method: 'POST',
    ...body,
  });
}

export function createOrder(context: CreateOrderContext) {
  const body = jsonBody(checkoutRequest(context));
  return unwrap<OrderCreated>('/api/v1/customer/orders', {
    method: 'POST',
    ...body,
    headers: {
      ...body.headers,
      ...idempotencyHeaders(context.externalOrderId),
    },
  });
}

export function requestOrderCancellation(orderId: string) {
  return unwrap<OrderTransition>(
    `/api/v1/customer/orders/${encodeURIComponent(orderId)}/cancel-request`,
    { method: 'POST', headers: idempotencyHeaders() },
  );
}

export function loadReorderQuote(orderId: string) {
  return unwrap<CustomerReorderQuote>(
    `/api/v1/customer/orders/${encodeURIComponent(orderId)}/reorder-quote`,
    { method: 'POST' },
  );
}

export interface LocationRecord {
  id: string;
  officialCode?: string;
  name: string;
  nameAr?: string;
  nameEn?: string;
  cityId?: string;
}
export interface LocationPage<T> {
  content: T[];
}
export interface CreateAddressInput {
  label: string;
  cityId: string;
  neighborhoodId: string;
  addressLine: string;
  latitude: number;
  longitude: number;
}
export function createAddress(input: CreateAddressInput) {
  const body = jsonBody(input);
  return unwrap<CustomerAddress>('/api/v1/customer/addresses', {
    method: 'POST',
    ...body,
    headers: { ...body.headers, ...idempotencyHeaders() },
  });
}

export function updateAddress(addressId: string, input: CreateAddressInput) {
  const body = jsonBody(input);
  return unwrap<CustomerAddress>(
    `/api/v1/customer/addresses/${encodeURIComponent(addressId)}`,
    {
      method: 'PATCH',
      ...body,
      headers: { ...body.headers, ...idempotencyHeaders() },
    },
  );
}

export function makeDefaultAddress(addressId: string) {
  return unwrap<CustomerAddress>(
    `/api/v1/customer/addresses/${encodeURIComponent(addressId)}/default`,
    { method: 'POST', headers: idempotencyHeaders() },
  );
}

export async function deleteAddress(addressId: string): Promise<void> {
  await apiRequest(
    `/api/v1/customer/addresses/${encodeURIComponent(addressId)}`,
    { method: 'DELETE', headers: idempotencyHeaders() },
  );
}

export function createComplaint(input: CreateComplaintInput) {
  const body = jsonBody(input);
  return unwrap<CustomerComplaint>('/api/v1/customer/complaints', {
    method: 'POST',
    ...body,
    headers: { ...body.headers, ...idempotencyHeaders() },
  });
}

export async function uploadComplaintAttachment(
  asset: ComplaintAttachmentAsset,
): Promise<ComplaintAttachmentUploadResult> {
  const extension = asset.name.split('.').pop()?.toLowerCase() ?? '';
  const contentType =
    asset.mimeType?.toLowerCase() ??
    COMPLAINT_ATTACHMENT_EXTENSION_TYPES[extension];
  if (
    !asset.name ||
    (asset.size != null &&
      (asset.size <= 0 || asset.size > MAX_COMPLAINT_ATTACHMENT_BYTES)) ||
    !contentType ||
    !COMPLAINT_ATTACHMENT_TYPES.has(contentType)
  ) {
    throw new Error('The selected attachment is invalid');
  }

  const isNativeFile = /^(file|content):\/\//i.test(asset.uri);
  let uploadBody: Blob | undefined;
  let uploadUri = asset.uri;
  let sizeBytes = asset.size ?? undefined;
  if (isNativeFile) {
    const prepared = await prepareLocalUploadFile(asset.uri);
    uploadUri = prepared.uri;
    sizeBytes = prepared.sizeBytes;
  } else {
    const localResponse = await fetch(asset.uri);
    if (!localResponse.ok)
      throw new Error('The selected attachment could not be read');
    uploadBody = await localResponse.blob();
    sizeBytes ??= uploadBody.size;
  }
  if (
    !sizeBytes ||
    sizeBytes > MAX_COMPLAINT_ATTACHMENT_BYTES ||
    !COMPLAINT_ATTACHMENT_TYPES.has(contentType)
  ) {
    throw new Error('The selected attachment is invalid');
  }
  const requestBody = jsonBody({
    originalFilename: asset.name,
    contentType,
    sizeBytes,
  });
  const grant = await unwrap<ComplaintAttachmentUploadGrant>(
    '/api/v1/customer/complaints/attachments/upload-request',
    {
      method: 'POST',
      ...requestBody,
      headers: { ...requestBody.headers, ...idempotencyHeaders() },
    },
  );
  if (isNativeFile) {
    const uploadStatus = await uploadLocalFile(
      grant.upload.uploadUrl,
      uploadUri,
      grant.upload.requiredHeaders,
    );
    if (uploadStatus < 200 || uploadStatus >= 300)
      throw new Error('The attachment upload failed');
  } else {
    const upload = await fetch(grant.upload.uploadUrl, {
      method: 'PUT',
      headers: grant.upload.requiredHeaders,
      body: uploadBody,
    });
    if (!upload.ok) throw new Error('The attachment upload failed');
  }
  return unwrap<ComplaintAttachmentUploadResult>(
    `/api/v1/customer/complaints/attachments/upload-request/${encodeURIComponent(grant.uploadRequestId)}/complete`,
    { method: 'POST', headers: idempotencyHeaders() },
  );
}

export async function sendComplaint(
  input: CreateComplaintInput,
  attachments: ComplaintAttachmentAsset[],
) {
  if (attachments.length > 3)
    throw new Error('A complaint may have at most 3 attachments');
  const uploaded = await Promise.all(
    attachments.map(uploadComplaintAttachment),
  );
  const complaint = await createComplaint(input);
  await Promise.all(
    uploaded.map(({ fileAssetId }) => {
      const body = jsonBody({ fileAssetId });
      return unwrap(
        `/api/v1/customer/complaints/${encodeURIComponent(complaint.id)}/attachments`,
        {
          method: 'POST',
          ...body,
          headers: { ...body.headers, ...idempotencyHeaders() },
        },
      );
    }),
  );
  return complaint;
}

export const loadLegalDocuments = () =>
  unwrap<LegalDocument[]>('/api/v1/public/legal-documents');
export const loadLegalDocument = (type: string) =>
  unwrap<LegalDocument>(
    `/api/v1/public/legal-documents/${encodeURIComponent(type)}`,
  );
export const loadBrandContact = (brandCode = runtime.brandCode) =>
  unwrap<BrandContact>(
    `/api/v1/public/brands/${encodeURIComponent(brandCode)}/contact`,
  );
export const loadLoyalty = () =>
  unwrap<LoyaltyAccount>('/api/v1/customer/loyalty');
export function publicOfferImageUri(value?: string | null): string | null {
  const normalized = value?.trim();
  if (!normalized) return null;
  if (/^https?:\/\//i.test(normalized)) return normalized;
  if (!normalized.startsWith('/')) return null;
  return `${runtime.apiUrl}${normalized}`;
}

export const loadPublicOffers = (menuItemIds: readonly string[] = []) =>
  unwrap<PageResult<PublicOffer>>(
    `/api/v1/public/offers?brandCode=LUQMA&size=20${[...new Set(menuItemIds)]
      .sort()
      .map((id) => `&menuItemId=${encodeURIComponent(id)}`)
      .join('')}`,
  ).then((page) => ({
    ...page,
    content: (page.content ?? []).map((offer) => {
      const menuItemIds = [
        ...new Set(
          (Array.isArray(offer.menuItemIds)
            ? offer.menuItemIds
            : offer.menuItemId
              ? [offer.menuItemId]
              : []
          )
            .map((id) => id.trim())
            .filter(Boolean),
        ),
      ];
      return {
        ...offer,
        menuItemIds,
        imageUrl: publicOfferImageUri(offer.imageUrl),
      };
    }),
  }));

export async function logoutCustomer(): Promise<void> {
  const session = await loadSession();
  try {
    try {
      await unregisterCurrentDevice();
    } catch {
      // Logout must still clear the local session if device de-registration is offline.
    }
    if (session?.refreshToken) {
      const body = jsonBody({ refreshToken: session.refreshToken });
      await apiRequest('/api/v1/auth/logout', { method: 'POST', ...body });
    }
  } finally {
    await Promise.all([clearSession(), clearPrivateClientState()]);
  }
}

export function resolveProfileImageContentType(
  asset: ProfileImageAsset,
): string | undefined {
  const declared = asset.mimeType?.trim().toLowerCase();
  if (declared)
    return PROFILE_IMAGE_CONTENT_TYPES.has(declared) ? declared : undefined;
  const source = `${asset.fileName ?? ''} ${asset.uri}`.toLowerCase();
  if (/\.png(?:$|[?#])/i.test(source)) return 'image/png';
  if (/\.webp(?:$|[?#])/i.test(source)) return 'image/webp';
  if (/\.jpe?g(?:$|[?#])/i.test(source)) return 'image/jpeg';
  return undefined;
}

function isNativeLocalFile(uri: string): boolean {
  return /^(file|content):\/\//i.test(uri);
}

function profileImageFailure(
  code: ProfileImageError['code'],
  diagnosticCode?: string,
): ProfileImageError {
  return new ProfileImageError(
    code,
    profileImageErrorMessage(code, 'en'),
    diagnosticCode ?? code,
  );
}

export async function uploadProfileImage(asset: ProfileImageAsset) {
  const nativeFile = isNativeLocalFile(asset.uri);
  const contentType = resolveProfileImageContentType(asset);
  if (!contentType || !PROFILE_IMAGE_CONTENT_TYPES.has(contentType)) {
    throw profileImageFailure('UNSUPPORTED_FORMAT');
  }

  let uploadBody: Blob | undefined;
  let uploadUri = asset.uri;
  let sizeBytes: number;
  try {
    if (nativeFile) {
      const prepared = await prepareLocalUploadFile(asset.uri);
      uploadUri = prepared.uri;
      sizeBytes = prepared.sizeBytes;
    } else {
      const localResponse = await fetch(asset.uri);
      if (!localResponse.ok) throw profileImageFailure('FILE_UNREADABLE');
      uploadBody = await localResponse.blob();
      sizeBytes = uploadBody.size;
    }
  } catch (error) {
    throw toProfileImageError(error);
  }

  if (sizeBytes <= 0 || sizeBytes > MAX_PROFILE_IMAGE_BYTES) {
    throw profileImageFailure('IMAGE_INVALID_SIZE');
  }

  const extension =
    contentType === 'image/png'
      ? 'png'
      : contentType === 'image/webp'
        ? 'webp'
        : 'jpg';
  const originalFilename =
    asset.uploadFilename?.trim() ||
    asset.fileName?.trim() ||
    `profile-${Date.now()}.${extension}`;
  const requestBody = jsonBody({ originalFilename, contentType, sizeBytes });
  let grant: ProfileImageUploadGrant;
  try {
    grant = await unwrap<ProfileImageUploadGrant>(
      '/api/v1/customer/profile/image/upload-request',
      {
        method: 'POST',
        ...requestBody,
        headers: { ...requestBody.headers, ...idempotencyHeaders() },
      },
    );
  } catch (error) {
    throw toProfileImageError(error);
  }

  try {
    if (nativeFile) {
      const uploadStatus = await uploadLocalFile(
        grant.upload.uploadUrl,
        uploadUri,
        grant.upload.requiredHeaders,
      );
      if (uploadStatus === 403) throw profileImageFailure('UPLOAD_URL_EXPIRED');
      if (uploadStatus < 200 || uploadStatus >= 300) {
        throw profileImageFailure(
          'STORAGE_UPLOAD_FAILED',
          `HTTP_${uploadStatus}`,
        );
      }
    } else {
      const upload = await fetch(grant.upload.uploadUrl, {
        method: 'PUT',
        headers: grant.upload.requiredHeaders,
        body: uploadBody,
      });
      if (upload.status === 403)
        throw profileImageFailure('UPLOAD_URL_EXPIRED');
      if (!upload.ok) {
        throw profileImageFailure(
          'STORAGE_UPLOAD_FAILED',
          `HTTP_${upload.status}`,
        );
      }
    }
  } catch (error) {
    throw toProfileImageError(error);
  }

  try {
    return await unwrap<ProfileImageUploadResult>(
      `/api/v1/customer/profile/image/upload-request/${encodeURIComponent(grant.uploadRequestId)}/complete`,
      {
        method: 'POST',
        headers: idempotencyHeaders(),
      },
    );
  } catch (error) {
    throw toProfileImageError(error);
  }
}
