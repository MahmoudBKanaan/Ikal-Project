import AsyncStorage from '@react-native-async-storage/async-storage';
import { create } from 'zustand';
import { createJSONStorage, persist } from 'zustand/middleware';

export interface CartSelection { specificationId: string; optionIds: string[] }
export interface CartLineInput { key: string; menuItemId: string; quantity: number; selections: CartSelection[]; modifierIds?: string[]; note?: string }
interface CartState { outletId?: string; channel: 'MOBILE_PICKUP' | 'MOBILE_DELIVERY'; lines: CartLineInput[]; couponCode?: string; orderNote?: string; setContext(outletId: string, channel: CartState['channel']): void; setCouponCode(value?: string): void; setOrderNote(value?: string): void; add(line: CartLineInput): void; remove(key: string): void; setQuantity(key: string, quantity: number): void; clear(): void }

export const useCartStore = create<CartState>()(persist((set) => ({
  channel: 'MOBILE_PICKUP', lines: [],
  setContext: (outletId, channel) => set(state => state.outletId && state.outletId !== outletId ? { outletId, channel, lines: [], couponCode: undefined, orderNote: undefined } : { outletId, channel }),
  setCouponCode: couponCode => set({ couponCode }), setOrderNote: orderNote => set({ orderNote }),
  add: line => set(state => ({ lines: [...state.lines, line] })), remove: key => set(state => ({ lines: state.lines.filter(line => line.key !== key) })),
  setQuantity: (key, quantity) => set(state => ({ lines: quantity < 1 ? state.lines.filter(line => line.key !== key) : state.lines.map(line => line.key === key ? { ...line, quantity } : line) })),
  clear: () => set({ outletId: undefined, lines: [], couponCode: undefined, orderNote: undefined }),
}), { name: 'luqma.cart-input.v1', storage: createJSONStorage(() => AsyncStorage), partialize: state => ({ outletId: state.outletId, channel: state.channel, lines: state.lines, couponCode: state.couponCode, orderNote: state.orderNote }) }));
