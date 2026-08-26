import { apiRequest } from '@/shared/api/http';
import { runtime } from '@/shared/config/runtime';

interface ApiEnvelope<T> {
  success?: boolean;
  data?: T;
}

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
  const response = await apiRequest<
    ApiEnvelope<PublicOutlet[] | { content?: PublicOutlet[] }>
  >(`/api/v1/public/brands/${brandCode}/outlets`);
  const outlets = unwrapOutletList(response.data);
  if (!outlets) throw new Error('Backend outlet response data is missing');
  return outlets;
}

export function unwrapOutletList(
  value: PublicOutlet[] | { content?: PublicOutlet[] } | null | undefined,
): PublicOutlet[] | null {
  if (Array.isArray(value)) return value;
  if (Array.isArray(value?.content)) return value.content;
  return null;
}

export function localizedOutletName(
  outlet: PublicOutlet,
  locale: 'ar' | 'en',
): string {
  return (
    (locale === 'ar' ? outlet.nameAr : outlet.nameEn)?.trim() ||
    outlet.displayName?.trim() ||
    (locale === 'ar' ? outlet.nameEn : outlet.nameAr)?.trim() ||
    ''
  );
}

export function formatBranchLabel(
  outlet: PublicOutlet | undefined,
  locale: 'ar' | 'en',
): string {
  const name = outlet ? localizedOutletName(outlet, locale) : '';
  if (!name) return locale === 'ar' ? 'اختر الفرع' : 'Choose outlet';
  if (locale === 'ar') return name.startsWith('فرع') ? name : `فرع: ${name}`;
  return name;
}

export function defaultOutlet(
  outlets: PublicOutlet[],
): PublicOutlet | undefined {
  return outlets.find((outlet) => outlet.isDefault);
}

export function nearestOutlet(
  outlets: PublicOutlet[],
  latitude: number,
  longitude: number,
): PublicOutlet | undefined {
  return (
    outlets
      .filter((outlet) => outlet.latitude != null && outlet.longitude != null)
      .map((outlet) => ({
        outlet,
        distance:
          (Number(outlet.latitude) - latitude) ** 2 +
          (Number(outlet.longitude) - longitude) ** 2,
      }))
      .sort((left, right) => left.distance - right.distance)[0]?.outlet ??
    outlets[0]
  );
}
