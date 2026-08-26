type OrderReference = { id: string; orderNumber?: string };

/** Uses the server-owned number, with a stable fallback for pre-migration cached records. */
export function customerOrderNumber(order: OrderReference): string {
  const published = order.orderNumber?.trim();
  if (published) return published;
  return order.id.startsWith('LQ-')
    ? order.id
    : `LQ-${order.id.slice(0, 8).toUpperCase()}`;
}

