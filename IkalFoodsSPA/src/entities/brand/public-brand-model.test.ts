import { parsePublicBrandList } from './public-brand-model';

describe('public brand list', () => {
  it('parses zero, one, four, and more-than-four active brands', () => {
    expect(parsePublicBrandList([])).toEqual([]);

    const one = parsePublicBrandList([{ brandCode: 'a', displayName: 'A' }]);
    expect(one).toHaveLength(1);

    const four = parsePublicBrandList(
      ['a', 'b', 'c', 'd'].map((code) => ({ brandCode: code, displayName: code })),
    );
    expect(four).toHaveLength(4);

    const five = parsePublicBrandList(
      ['a', 'b', 'c', 'd', 'e'].map((code) => ({ brandCode: code, displayName: code })),
    );
    expect(five).toHaveLength(5);
  });

  it('rejects non-array payloads', () => {
    expect(() => parsePublicBrandList({})).toThrow(/array/i);
  });
});
