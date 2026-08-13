import AsyncStorage from '@react-native-async-storage/async-storage';
import { create } from 'zustand';
import { createJSONStorage, persist } from 'zustand/middleware';

interface CatalogContextState {
  outletId?: string;
  favorites: string[];
  selectOutlet(outletId: string): void;
  toggleFavorite(itemId: string): void;
}

export const useCatalogContext = create<CatalogContextState>()(persist(set => ({
  favorites: [],
  selectOutlet: outletId => set({ outletId }),
  toggleFavorite: itemId => set(state => ({ favorites: state.favorites.includes(itemId) ? state.favorites.filter(id => id !== itemId) : [...state.favorites, itemId] })),
}), { name: 'luqma.catalog-context.v1', storage: createJSONStorage(() => AsyncStorage) }));

export async function loadPersistedOutletId(): Promise<string | undefined> {
  await useCatalogContext.persist.rehydrate();
  return useCatalogContext.getState().outletId;
}
