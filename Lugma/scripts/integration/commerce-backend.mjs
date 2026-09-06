const baseUrl = (process.env.LUGMA_API_URL ?? 'http://127.0.0.1:8080').replace(
  /\/$/,
  '',
);
const menuResponse = await fetch(`${baseUrl}/api/v1/public/brands/LUQMA/menu`, {
  headers: { 'Accept-Language': 'en' },
});
if (!menuResponse.ok)
  throw new Error(`Menu failed with ${menuResponse.status}`);
const menu = await menuResponse.json();
const itemId = menu.data?.items?.[0]?.id;
if (!itemId)
  throw new Error(
    'The live backend published no item for commerce verification.',
  );
const detail = await fetch(
  `${baseUrl}/api/v1/public/menu-items/${encodeURIComponent(itemId)}`,
);
if (!detail.ok) throw new Error(`Item detail failed with ${detail.status}`);
const ratings = await fetch(
  `${baseUrl}/api/v1/public/menu-items/${encodeURIComponent(itemId)}/ratings`,
);
if (![200, 404].includes(ratings.status))
  throw new Error(`Unexpected public rating status ${ratings.status}`);
const addresses = await fetch(`${baseUrl}/api/v1/customer/addresses`);
if (addresses.status !== 401)
  throw new Error(
    `Customer addresses must require authentication, received ${addresses.status}`,
  );
const profile = await fetch(`${baseUrl}/api/v1/customer/profile`);
if (profile.status !== 401)
  throw new Error(
    `Customer profile must require authentication, received ${profile.status}`,
  );
const quote = await fetch(`${baseUrl}/api/v1/customer/quotes`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: '{}',
});
if (quote.status !== 401)
  throw new Error(
    `Customer quote must require authentication, received ${quote.status}`,
  );
const orders = await fetch(`${baseUrl}/api/v1/customer/orders`);
if (orders.status !== 401)
  throw new Error(
    `Customer order history must require authentication, received ${orders.status}`,
  );
const protectedOrderId = crypto.randomUUID();
const orderDetail = await fetch(
  `${baseUrl}/api/v1/customer/orders/${protectedOrderId}`,
);
if (orderDetail.status !== 401)
  throw new Error(
    `Customer order detail must require authentication, received ${orderDetail.status}`,
  );
const cancellation = await fetch(
  `${baseUrl}/api/v1/customer/orders/${protectedOrderId}/cancel-request`,
  { method: 'POST', headers: { 'Idempotency-Key': crypto.randomUUID() } },
);
if (cancellation.status !== 401)
  throw new Error(
    `Customer cancellation must require authentication, received ${cancellation.status}`,
  );
const createCustomerAddress = await fetch(
  `${baseUrl}/api/v1/customer/addresses`,
  {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Idempotency-Key': crypto.randomUUID(),
    },
    body: '{}',
  },
);
if (createCustomerAddress.status !== 401)
  throw new Error(
    `Customer address creation must require authentication, received ${createCustomerAddress.status}`,
  );
const complaints = await fetch(`${baseUrl}/api/v1/customer/complaints`);
if (complaints.status !== 401)
  throw new Error(
    `Customer complaints must require authentication, received ${complaints.status}`,
  );
const createComplaint = await fetch(`${baseUrl}/api/v1/customer/complaints`, {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'Idempotency-Key': crypto.randomUUID(),
  },
  body: '{}',
});
if (createComplaint.status !== 401)
  throw new Error(
    `Customer complaint creation must require authentication, received ${createComplaint.status}`,
  );
const notifications = await fetch(`${baseUrl}/api/v1/customer/notifications`);
if (notifications.status !== 401)
  throw new Error(
    `Customer notifications must require authentication, received ${notifications.status}`,
  );
const loyalty = await fetch(`${baseUrl}/api/v1/customer/loyalty`);
if (loyalty.status !== 401)
  throw new Error(
    `Loyalty boundary must be protected; received ${loyalty.status}`,
  );
const offers = await fetch(
  `${baseUrl}/api/v1/public/offers?brandCode=LUQMA&size=20&menuItemId=${encodeURIComponent(itemId)}`,
);
if (offers.status !== 200)
  throw new Error(`Public offers contract returned ${offers.status}`);
const offersPayload = await offers.json();
const inapplicableOffer = offersPayload.data?.content?.find((offer) => {
  const targets = offer.menuItemIds?.length
    ? offer.menuItemIds
    : offer.menuItemId
      ? [offer.menuItemId]
      : [];
  return targets.length > 0 && !targets.includes(itemId);
});
if (inapplicableOffer)
  throw new Error(
    `Offer ${inapplicableOffer.code ?? inapplicableOffer.id} does not apply to cart item ${itemId}`,
  );
const allOffersResponse = await fetch(
  `${baseUrl}/api/v1/public/offers?brandCode=LUQMA&size=100`,
);
if (!allOffersResponse.ok)
  throw new Error(`Public offers failed with ${allOffersResponse.status}`);
const allOffersPayload = await allOffersResponse.json();
const catalogItemIds = new Set(menu.data?.items?.map((item) => item.id) ?? []);
for (const offer of allOffersPayload.data?.content ?? []) {
  const targets = offer.menuItemIds?.length
    ? offer.menuItemIds
    : offer.menuItemId
      ? [offer.menuItemId]
      : [];
  const missingTarget = targets.find((target) => !catalogItemIds.has(target));
  if (missingTarget)
    throw new Error(
      `Offer ${offer.code ?? offer.id} targets unpublished menu item ${missingTarget}`,
    );
  if (targets.length > 0 && offer.menuItemId !== targets[0])
    throw new Error(
      `Offer ${offer.code ?? offer.id} has inconsistent compatibility and authoritative targets`,
    );
  if (offer.imageUrl) {
    const image = await fetch(new URL(offer.imageUrl, baseUrl));
    if (!image.ok || !image.headers.get('content-type')?.startsWith('image/'))
      throw new Error(
        `Offer ${offer.code ?? offer.id} image failed with ${image.status}`,
      );
  }
}
const legal = await fetch(
  `${baseUrl}/api/v1/public/legal-documents/PRIVACY_POLICY`,
);
if (![200, 404].includes(legal.status))
  throw new Error(`Unexpected public legal-document status ${legal.status}`);
const payment = await fetch(
  `${baseUrl}/api/v1/customer/orders/${protectedOrderId}/payment`,
);
if (payment.status !== 401)
  throw new Error(
    `Customer payment status must require authentication, received ${payment.status}`,
  );
const order = await fetch(`${baseUrl}/api/v1/customer/orders`, {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'Idempotency-Key': crypto.randomUUID(),
  },
  body: '{}',
});
if (order.status !== 401)
  throw new Error(
    `Customer order creation must require authentication, received ${order.status}`,
  );
console.log(
  `Commerce contract passed for item ${itemId}. Public ratings: ${ratings.status === 200 ? 'available' : 'not published'}; customer profile/address/order/payment/complaint/notification/loyalty boundaries: protected; offers: available; legal: ${legal.status === 404 ? 'not published' : 'available'}.`,
);
