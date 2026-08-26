import type { PublicBrandResponse } from '@shared/api/generated/types.gen';

type Translate = (key: string) => string;

export function brandTypeLabel(
  brandType: NonNullable<PublicBrandResponse['brandType']>,
  t: Translate,
): string {
  switch (brandType) {
    case 'DRIVE_THROUGH_CAFE':
      return t('routes.brands.brandType.driveThroughCafe');
    case 'TRADITIONAL_KITCHEN':
      return t('routes.brands.brandType.traditionalKitchen');
    case 'CASUAL_FAST_FOOD':
      return t('routes.brands.brandType.casualFastFood');
    case 'ONLINE_ORDERING_RESTAURANT':
      return t('routes.brands.brandType.onlineOrderingRestaurant');
    case 'GENERAL_RESTAURANT':
      return t('routes.brands.brandType.generalRestaurant');
    case 'RESTAURANT':
      return t('routes.brands.brandType.restaurant');
    case 'CLOUD':
      return t('routes.brands.brandType.cloudKitchen');
  }
}

export function brandPositioningLabel(
  positioning: NonNullable<PublicBrandResponse['positioning']>,
  t: Translate,
): string {
  switch (positioning) {
    case 'CORE':
      return t('routes.brands.positioning.core');
    case 'VALUE':
      return t('routes.brands.positioning.value');
    case 'PREMIUM':
      return t('routes.brands.positioning.premium');
  }
}
