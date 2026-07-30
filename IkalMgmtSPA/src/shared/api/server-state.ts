import { QueryClient } from "@tanstack/react-query";

export const serverStateDefaults = Object.freeze({
  staleTime: 0,
  gcTime: 5 * 60 * 1000,
  retry: 1,
});

export const sensitiveServerStateDefaults = Object.freeze({
  staleTime: 0,
  gcTime: 0,
  retry: false,
});

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      ...serverStateDefaults,
      refetchOnWindowFocus: true,
    },
    mutations: {
      retry: false,
    },
  },
});

export async function clearServerState(): Promise<void> {
  await queryClient.cancelQueries();
  queryClient.clear();
}

export async function refreshLocalizedServerState(): Promise<void> {
  await queryClient.cancelQueries();
  await queryClient.invalidateQueries({ refetchType: "active" });
}
