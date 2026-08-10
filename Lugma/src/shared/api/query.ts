import { QueryClient } from '@tanstack/react-query';
import type { AppLocale } from '@/shared/i18n';

export const queryClient = new QueryClient({ defaultOptions: { queries: { staleTime: 30_000, retry: (count, error) => count < 1 && !['UNAUTHORIZED','FORBIDDEN','NOT_FOUND','VALIDATION'].includes('code' in error ? String(error.code) : '') }, mutations: { retry: false } } });
export interface QueryScope { userId?: string; brandCode: string; outletId?: string; channel?: string; locale: AppLocale }
export const queryKey = (scope: QueryScope, feature: string, ...parts: readonly unknown[]) => ['mobile', scope.userId ?? 'anonymous', scope.brandCode, scope.outletId ?? 'none', scope.channel ?? 'none', scope.locale, feature, ...parts] as const;
export async function clearPrivateQueries(): Promise<void> { await queryClient.cancelQueries(); queryClient.removeQueries({ predicate: query => query.queryKey[1] !== 'anonymous' }); }
