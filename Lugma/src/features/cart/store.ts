import AsyncStorage from '@react-native-async-storage/async-storage';
import { create } from 'zustand';
import { createJSONStorage, persist } from 'zustand/middleware';

export interface CartSelection { specificationId: string; optionIds: string[] }
export interface CartLineInput { key: string; menuItemId: string; quantity: number; selections: CartSelection[]; modifierIds?: string[]; note?: string }
interface CartState { outletId?: string; channel: 'MOBILE_PICKUP' | 'MOBILE_DELIVERY'; lines: CartLineInput[]; quantitiesByItemId: Record<string, number>; couponCode?: string; orderNote?: string; setContext(outletId: string, channel: CartState['channel']): void; replace(outletId: string, channel: CartState['channel'], lines: CartLineInput[], orderNote?: string): void; setCouponCode(value?: string): void; setOrderNote(value?: string): void; add(line: CartLineInput): void; remove(key: string): void; setQuantity(key: string, quantity: number): void; clear(): void }

export function indexCartQuantities(lines: readonly CartLineInput[]) {
  return lines.reduce<Record<string, number>>((quantities, line) => {
    // Cards control only the unconfigured `catalog:<itemId>` line. Modifier or
    // specification-specific lines remain independently editable in the cart.
    if (line.key === `catalog:${line.menuItemId}`) {
      quantities[line.menuItemId] = line.quantity;
    }
    return quantities;
  }, {});
}

export function upsertCartLine(
  lines: readonly CartLineInput[],
  incoming: CartLineInput,
): CartLineInput[] {
  const existingIndex = lines.findIndex((line) => line.key === incoming.key);
  if (existingIndex < 0) return [...lines, incoming];
  return lines.flatMap((line, index) => {
    if (line.key !== incoming.key) return [line];
    return index === existingIndex ? [incoming] : [];
  });
}

export function normalizeCartLines(
  lines: readonly CartLineInput[],
): CartLineInput[] {
  return lines.reduce<CartLineInput[]>(
    (normalized, line) => upsertCartLine(normalized, line),
    [],
  );
}

export const useCartStore = create<CartState>()(persist((set) => ({
  channel: 'MOBILE_PICKUP', lines: [], quantitiesByItemId: {},
  setContext: (outletId, channel) => set(state => state.outletId && state.outletId !== outletId ? { outletId, channel, lines: [], quantitiesByItemId: {}, couponCode: undefined, orderNote: undefined } : { outletId, channel }),
  replace: (outletId, channel, lines, orderNote) => set(() => {
    const normalizedLines = normalizeCartLines(lines);
    return { outletId, channel, lines: normalizedLines, quantitiesByItemId: indexCartQuantities(normalizedLines), couponCode: undefined, orderNote };
  }),
  setCouponCode: couponCode => set({ couponCode }), setOrderNote: orderNote => set({ orderNote }),
  add: line => set(state => {
    const lines = upsertCartLine(state.lines, line);
    return { lines, quantitiesByItemId: indexCartQuantities(lines) };
  }),
  remove: key => set(state => {
    const lines = state.lines.filter(line => line.key !== key);
    return { lines, quantitiesByItemId: indexCartQuantities(lines) };
  }),
  setQuantity: (key, quantity) => set(state => {
    const lines = quantity < 1
      ? state.lines.filter(line => line.key !== key)
      : state.lines.map(line => line.key === key ? { ...line, quantity } : line);
    return { lines, quantitiesByItemId: indexCartQuantities(lines) };
  }),
  clear: () => set({ outletId: undefined, lines: [], quantitiesByItemId: {}, couponCode: undefined, orderNote: undefined }),
}), {
  name: 'luqma.cart-input.v1',
  storage: createJSONStorage(() => AsyncStorage),
  partialize: state => ({ outletId: state.outletId, channel: state.channel, lines: state.lines, couponCode: state.couponCode, orderNote: state.orderNote }),
  merge: (persisted, current) => {
    const restored = { ...current, ...(persisted as Partial<CartState>) };
    const lines = normalizeCartLines(restored.lines);
    return { ...restored, lines, quantitiesByItemId: indexCartQuantities(lines) };
  },
}));

// Keep the derived index correct for development tools and tests that replace
// `lines` directly instead of going through the cart actions.
useCartStore.subscribe((state, previous) => {
  if (state.lines !== previous.lines && state.quantitiesByItemId === previous.quantitiesByItemId) {
    useCartStore.setState({ quantitiesByItemId: indexCartQuantities(state.lines) });
  }
});
