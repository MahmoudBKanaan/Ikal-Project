import type { PublicBrandResponse } from '@shared/api/generated/types.gen';

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function asString(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim().length > 0 ? value.trim() : undefined;
}

export function parsePublicBrand(data: unknown): PublicBrandResponse {
  if (!isRecord(data)) {
    throw new Error('Public brand projection must be an object.');
  }
  return {
    brandCode: asString(data.brandCode),
    nameEn: asString(data.nameEn),
    nameAr: asString(data.nameAr),
    displayName: asString(data.displayName),
    brandType: asString(data.brandType) as PublicBrandResponse['brandType'],
    positioning: asString(data.positioning) as PublicBrandResponse['positioning'],
    descriptionEn: asString(data.descriptionEn),
    descriptionAr: asString(data.descriptionAr),
    displayDescription: asString(data.displayDescription),
    imageUrl: asString(data.imageUrl),
    phone: asString(data.phone),
    email: asString(data.email),
    googleMapsUrl: asString(data.googleMapsUrl),
    instagramUrl: asString(data.instagramUrl),
    tiktokUrl: asString(data.tiktokUrl),
    snapchatUrl: asString(data.snapchatUrl),
    whatsappUrl: asString(data.whatsappUrl),
  };
}

export function parsePublicBrandList(data: unknown): PublicBrandResponse[] {
  if (!Array.isArray(data)) {
    throw new Error('Public brand list must be an array.');
  }
  return data.map(parsePublicBrand);
}
