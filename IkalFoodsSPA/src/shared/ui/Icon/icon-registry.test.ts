import {
  businessIconNames,
  directionalIconNames,
  iconRegistry,
  isDirectionalIcon,
} from './icon-registry';

describe('approved Material Symbols registry', () => {
  it('contains the required business vocabulary', () => {
    expect(businessIconNames).toEqual([
      'brandDesign',
      'business',
      'storefront',
      'driveThrough',
      'restaurant',
      'handshake',
      'menuBook',
      'event',
      'mobileApp',
      'website',
      'shoppingBag',
      'pickup',
      'delivery',
      'work',
      'contact',
      'language',
      'policy',
      'accessibility',
      'visibility',
      'article',
      'search',
      'location',
      'uploadFile',
      'externalLink',
    ]);
  });

  it('excludes misleading decorative and ordering symbols', () => {
    const prohibitedSymbols = [
      'sports_esports',
      'diamond',
      'toys',
      'shopping_cart',
      'add_shopping_cart',
      'local_shipping',
    ];
    expect(Object.values(iconRegistry)).not.toEqual(expect.arrayContaining(prohibitedSymbols));
  });

  it('marks navigation glyphs directional and business symbols nondirectional', () => {
    expect(directionalIconNames).toEqual(['back', 'chevron', 'forward']);
    for (const name of directionalIconNames) expect(isDirectionalIcon(name)).toBe(true);
    for (const name of businessIconNames) expect(isDirectionalIcon(name)).toBe(false);
  });
});
