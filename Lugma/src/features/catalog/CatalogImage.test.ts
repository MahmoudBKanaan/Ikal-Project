import { describe, expect, it } from 'vitest';
import { catalogCardImageSize } from './image-size';

describe('catalogCardImageSize', () => {
  it('uses 320px for 1x screens and 640px for denser screens', () => {
    expect(catalogCardImageSize(1)).toBe(320);
    expect(catalogCardImageSize(1.5)).toBe(640);
    expect(catalogCardImageSize(3)).toBe(640);
  });
});
