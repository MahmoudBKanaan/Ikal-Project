import type { CartLineInput } from '@/features/cart/store';

export const cartKey = (itemId: string) => `catalog:${itemId}`;
export const quantityFor = (lines: CartLineInput[], itemId: string) => lines.find(line => line.key === cartKey(itemId))?.quantity ?? 0;
