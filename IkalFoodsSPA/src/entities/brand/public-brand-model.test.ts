import { parsePublicBrand, parsePublicBrandList } from './public-brand-model';

describe('public brand list', () => {
  it('passes backend-owned bilingual names through unchanged', () => {
    expect(
      parsePublicBrand({
        brandCode: 'CHEESYPAL',
        nameEn: 'CheesyPal',
        nameAr: 'تشيزي بال',
        displayName: 'تشيزي بال',
      }),
    ).toMatchObject({
      brandCode: 'CHEESYPAL',
      nameEn: 'CheesyPal',
      nameAr: 'تشيزي بال',
      displayName: 'تشيزي بال',
    });
  });

  it('retains the approved Arabic names supplied by the backend', () => {
    const brands = parsePublicBrandList([
      { brandCode: 'SHHALA', nameAr: 'شهلا', displayName: 'شهلا' },
      { brandCode: 'SHABAB', nameAr: 'شبب', displayName: 'شبب' },
      { brandCode: 'CHEESYPAL', nameAr: 'تشيزي بال', displayName: 'تشيزي بال' },
      { brandCode: 'LUQMA', nameAr: 'لقمة', displayName: 'لقمة' },
    ]);

    expect(brands.map(({ nameAr }) => nameAr)).toEqual(['شهلا', 'شبب', 'تشيزي بال', 'لقمة']);
    expect(brands.map(({ displayName }) => displayName)).toEqual([
      'شهلا',
      'شبب',
      'تشيزي بال',
      'لقمة',
    ]);
  });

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
