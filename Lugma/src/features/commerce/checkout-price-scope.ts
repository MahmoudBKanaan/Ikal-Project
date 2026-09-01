interface CheckoutPriceScope {
  outletId?: string;
  salesChannelId?: string;
  status?: string;
}

interface CheckoutCatalogEntry {
  detail: {
    prices?: CheckoutPriceScope[];
  };
}

/**
 * Global prices deliberately omit outlet and sales-channel ids. Orders still
 * require a concrete scope, so resolve it from the selected outlet and the
 * single active channel published by the current brand catalog.
 */
export function resolveCheckoutPriceScope(
  entries: readonly CheckoutCatalogEntry[],
  price: CheckoutPriceScope | undefined,
  selectedOutletId: string | undefined,
  selectedSalesChannelId?: string,
): { outletId: string; salesChannelId: string } | null {
  const outletId = price?.outletId ?? selectedOutletId;
  if (!outletId) return null;

  if (
    selectedSalesChannelId &&
    price?.salesChannelId &&
    price.salesChannelId !== selectedSalesChannelId
  ) {
    return null;
  }

  const salesChannelId =
    selectedSalesChannelId ??
    price?.salesChannelId ??
    inferCatalogSalesChannelId(entries, outletId);
  if (!salesChannelId) return null;

  return { outletId, salesChannelId };
}

export function inferCatalogSalesChannelId(
  entries: readonly CheckoutCatalogEntry[],
  outletId: string,
): string | undefined {
  const channelIds = new Set(
    entries.flatMap((entry) =>
      (entry.detail.prices ?? [])
        .filter(
          (candidate) =>
            candidate.status === 'ACTIVE' &&
            Boolean(candidate.salesChannelId) &&
            (!candidate.outletId || candidate.outletId === outletId),
        )
        .map((candidate) => candidate.salesChannelId!),
    ),
  );
  return channelIds.size === 1 ? [...channelIds][0] : undefined;
}
