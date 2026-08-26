import { Image as ExpoImage, type ImageStyle } from 'expo-image';
import { useState } from 'react';
import { PixelRatio, type StyleProp } from 'react-native';
import type { PublicMenuItemResponse } from '@/shared/api/generated/types.gen';
import { catalogAssets } from './assets';
import {
  catalogImageCacheKey,
  menuItemImageUri,
  stableFallbackSlot,
} from './catalog-api';
import { catalogCardImageSize } from './image-size';

type CatalogImageProps = {
  item: PublicMenuItemResponse;
  fallbackIndex?: number;
  detail?: boolean;
  compact?: boolean;
  style: StyleProp<ImageStyle>;
  testID?: string;
};

export function CatalogImage({
  item,
  fallbackIndex = 0,
  detail = false,
  compact = false,
  style,
  testID,
}: CatalogImageProps) {
  const size = catalogCardImageSize(PixelRatio.get());
  const requested = detail ? 'original' : compact ? 320 : size;
  const uri = menuItemImageUri(item, requested);
  const identity = catalogImageCacheKey(item.id, requested, uri);
  const [failedIdentity, setFailedIdentity] = useState<string | null>(null);
  const failed = failedIdentity === identity;
  const missingFallback =
    catalogAssets.items[
      stableFallbackSlot(item.id, fallbackIndex, catalogAssets.items.length)
    ]![size];
  return (
    <ExpoImage
      testID={testID}
      source={uri && !failed ? { uri, cacheKey: identity } : missingFallback}
      contentFit="cover"
      cachePolicy="memory-disk"
      transition={0}
      recyclingKey={identity}
      onError={() => setFailedIdentity(identity)}
      style={style}
    />
  );
}
