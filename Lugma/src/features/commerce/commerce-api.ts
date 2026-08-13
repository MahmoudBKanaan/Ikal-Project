import { apiRequest, idempotencyHeaders, jsonBody } from '@/shared/api/http';
import { clearSession, loadSession } from '@/shared/auth/session-store';
import { clearPrivateClientState } from '@/shared/auth/private-state-cleanup';
import type { CartLineInput } from '@/features/cart/store';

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
}
export interface RatingFeed {
  average?: number;
  total?: number;
  ratings?: PublicRating[];
}
export interface CustomerAddress {
  id: string;
  label: string;
  city: string;
  district: string;
  addressLine: string;
  latitude?: number;
  longitude?: number;
  defaultAddress?: boolean;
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
export interface OrderCreated {
  id: string;
  status: string;
  grandTotal: string;
  currency: string;
  placedAt?: string;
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
  brandId: string;
  outletId: string;
  orderType: 'PICKUP' | 'DELIVERY';
  status: string;
  grandTotal: string;
  currency: string;
  placedAt?: string;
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
}
export interface CustomerOrderDetail extends CustomerOrderSummary {
  salesChannelId: string;
  subtotal: string;
  discountTotal: string;
  deliveryFee: string;
  taxTotal: string;
  customerNote?: string;
  createdAt?: string;
  items: CustomerOrderItem[];
}
export interface PaymentResult {
  id?: string;
  orderId?: string;
  status?: string;
  providerReference?: string;
  amount?: string;
  currency?: string;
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
  customerNote?: string;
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
export interface LegalDocument {
  type: string;
  version: string;
  title: string;
  body: string;
  publishedAt: string;
}
export interface LoyaltyAccount {
  pointsBalance?: number;
  availablePoints?: number;
  tierName?: string;
  transactions?: unknown[];
}
export interface PublicOffer {
  id: string;
  title?: string;
  titleAr?: string;
  titleEn?: string;
  description?: string;
  descriptionAr?: string;
  descriptionEn?: string;
  price?: string;
  currency?: string;
  menuItemId?: string;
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
export const loadAddresses = () =>
  unwrap<CustomerAddress[]>('/api/v1/customer/addresses');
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
  const body = jsonBody({ menuItemId, rating, comment });
  return unwrap<PublicRating>(
    `/api/v1/customer/orders/${encodeURIComponent(orderId)}/rating`,
    {
      method: 'POST',
      ...body,
      headers: { ...body.headers, ...idempotencyHeaders() },
    },
  );
}

export function createOrder(context: CreateOrderContext) {
  const body = jsonBody({
    brandId: context.brandId,
    outletId: context.outletId,
    salesChannelId: context.salesChannelId,
    orderType: context.orderType,
    customerNote: context.customerNote,
    items: context.lines.map((line) => ({
      menuItemId: line.menuItemId,
      quantity: line.quantity,
      modifierIds: line.modifierIds ?? [],
      specificationOptionIds: line.selections.flatMap(
        (selection) => selection.optionIds,
      ),
    })),
  });
  return unwrap<OrderCreated>('/api/v1/customer/orders', {
    method: 'POST',
    ...body,
    headers: { ...body.headers, ...idempotencyHeaders() },
  });
}

export function requestOrderCancellation(orderId: string) {
  return unwrap<OrderTransition>(
    `/api/v1/customer/orders/${encodeURIComponent(orderId)}/cancel-request`,
    { method: 'POST', headers: idempotencyHeaders() },
  );
}

export interface CreateAddressInput {
  label: string;
  city: string;
  district: string;
  addressLine: string;
  latitude?: number;
  longitude?: number;
}
export function createAddress(input: CreateAddressInput) {
  const body = jsonBody(input);
  return unwrap<CustomerAddress>('/api/v1/customer/addresses', {
    method: 'POST',
    ...body,
    headers: { ...body.headers, ...idempotencyHeaders() },
  });
}

export function createComplaint(input: CreateComplaintInput) {
  const body = jsonBody(input);
  return unwrap<CustomerComplaint>('/api/v1/customer/complaints', {
    method: 'POST',
    ...body,
    headers: { ...body.headers, ...idempotencyHeaders() },
  });
}

export const loadLegalDocument = (type: string) =>
  unwrap<LegalDocument>(
    `/api/v1/public/legal-documents/${encodeURIComponent(type)}`,
  );
export const loadLoyalty = () =>
  unwrap<LoyaltyAccount>('/api/v1/customer/loyalty');
export const loadPublicOffers = () =>
  unwrap<PageResult<PublicOffer>>(
    '/api/v1/public/offers?brandCode=LUQMA&size=20',
  );

export async function logoutCustomer(): Promise<void> {
  const session = await loadSession();
  try {
    if (session?.refreshToken) {
      const body = jsonBody({ refreshToken: session.refreshToken });
      await apiRequest('/api/v1/auth/logout', { method: 'POST', ...body });
    }
  } finally {
    await Promise.all([clearSession(), clearPrivateClientState()]);
  }
}

export async function uploadProfileImage(asset: ProfileImageAsset) {
  const localResponse = await fetch(asset.uri);
  if (!localResponse.ok)
    throw new Error('The selected image could not be read');
  const body = await localResponse.blob();
  const sizeBytes = asset.fileSize ?? body.size;
  const contentType = asset.mimeType ?? body.type;
  if (!sizeBytes || !contentType.startsWith('image/'))
    throw new Error('The selected image is invalid');
  const extension =
    contentType === 'image/png'
      ? 'png'
      : contentType === 'image/webp'
        ? 'webp'
        : 'jpg';
  const originalFilename =
    asset.fileName || `profile-${Date.now()}.${extension}`;
  const requestBody = jsonBody({ originalFilename, contentType, sizeBytes });
  const grant = await unwrap<ProfileImageUploadGrant>(
    '/api/v1/customer/profile/image/upload-request',
    {
      method: 'POST',
      ...requestBody,
      headers: { ...requestBody.headers, ...idempotencyHeaders() },
    },
  );
  const upload = await fetch(grant.upload.uploadUrl, {
    method: 'PUT',
    headers: grant.upload.requiredHeaders,
    body,
  });
  if (!upload.ok) throw new Error('The profile image upload failed');
  return unwrap<ProfileImageUploadResult>(
    `/api/v1/customer/profile/image/upload-request/${encodeURIComponent(grant.uploadRequestId)}/complete`,
    {
      method: 'POST',
      headers: idempotencyHeaders(),
    },
  );
}
