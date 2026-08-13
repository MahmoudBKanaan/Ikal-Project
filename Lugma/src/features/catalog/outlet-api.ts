import { apiRequest } from '@/shared/api/http';
import { runtime } from '@/shared/config/runtime';

interface ApiEnvelope<T> { success?: boolean; data?: T }

export interface PublicOutlet {
  id: string;
  nameEn: string;
  nameAr: string;
  displayName: string;
  outletType: string;
  city?: string | null;
  addressEn?: string | null;
  addressAr?: string | null;
  latitude?: number | null;
  longitude?: number | null;
  isDefault: boolean;
}

export async function loadOutlets(): Promise<PublicOutlet[]> {
  const brandCode = encodeURIComponent(runtime.brandCode);
  const response = await apiRequest<ApiEnvelope<PublicOutlet[]>>(
    `/api/v1/public/brands/${brandCode}/outlets`,
  );
  if (!response.data) throw new Error('Backend outlet response data is missing');
  return response.data;
}

export function localizedOutletName(outlet: PublicOutlet, locale: 'ar' | 'en'): string {
  return (locale === 'ar' ? outlet.nameAr : outlet.nameEn) || outlet.displayName;
}

export function defaultOutlet(outlets: PublicOutlet[]): PublicOutlet | undefined {
  return outlets.find(outlet => outlet.isDefault);
}

export function nearestOutlet(
  outlets: PublicOutlet[],
  latitude: number,
  longitude: number,
): PublicOutlet | undefined {
  return outlets
    .filter((outlet): outlet is PublicOutlet & { latitude: number; longitude: number } =>
      typeof outlet.latitude === 'number' && typeof outlet.longitude === 'number')
    .map(outlet => ({
      outlet,
      distance: (outlet.latitude - latitude) ** 2 + (outlet.longitude - longitude) ** 2,
    }))
    .sort((left, right) => left.distance - right.distance)[0]?.outlet ?? outlets[0];
}
