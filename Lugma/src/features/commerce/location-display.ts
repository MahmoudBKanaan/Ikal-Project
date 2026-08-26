import type { AppLocale } from '@/shared/i18n';
import type { CustomerAddress, LocationRecord } from './commerce-api';

export function localizedLocationName(
  record:
    | Pick<LocationRecord, 'name' | 'nameAr' | 'nameEn'>
    | null
    | undefined,
  locale: AppLocale,
): string {
  if (!record) return '';
  if (locale === 'ar') {
    return record.nameAr || record.name || record.nameEn || '';
  }
  return record.nameEn || record.name || record.nameAr || '';
}

export function cityRecordFromAddress(
  address: CustomerAddress,
  locale: AppLocale,
): LocationRecord | null {
  if (!address.cityId) return null;
  return {
    id: address.cityId,
    name: localizedLocationName(
      {
        name: address.city,
        nameAr: address.cityAr ?? undefined,
        nameEn: address.cityEn ?? undefined,
      },
      locale,
    ),
    nameAr: address.cityAr ?? undefined,
    nameEn: address.cityEn ?? undefined,
  };
}

export function neighborhoodRecordFromAddress(
  address: CustomerAddress,
  locale: AppLocale,
): LocationRecord | null {
  if (!address.neighborhoodId) return null;
  return {
    id: address.neighborhoodId,
    cityId: address.cityId ?? undefined,
    name: localizedLocationName(
      {
        name: address.district,
        nameAr: address.districtAr ?? undefined,
        nameEn: address.districtEn ?? undefined,
      },
      locale,
    ),
    nameAr: address.districtAr ?? undefined,
    nameEn: address.districtEn ?? undefined,
  };
}

export function neighborhoodBelongsToCity(
  neighborhood: LocationRecord | null,
  cityId: string | undefined,
): boolean {
  if (!neighborhood || !cityId) return false;
  return neighborhood.cityId === cityId;
}
