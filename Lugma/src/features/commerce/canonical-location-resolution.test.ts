import { beforeEach, describe, expect, it, vi } from 'vitest';
import { searchCities, searchNeighborhoods } from './commerce-api';
import {
  exactCanonicalMatch,
  resolveCanonicalLocation,
} from './canonical-location-resolution';

vi.mock('./commerce-api', () => ({
  searchCities: vi.fn(),
  searchNeighborhoods: vi.fn(),
}));

const abha = {
  id: 'abha',
  name: 'Abha',
  nameAr: 'أبها',
  nameEn: 'Abha',
};
const manhal = {
  id: 'manhal',
  cityId: 'abha',
  name: 'Al Manhal Dist.',
  nameAr: 'حي المنهل',
  nameEn: 'Al Manhal Dist.',
};

describe('canonical location resolution', () => {
  beforeEach(() => {
    vi.mocked(searchCities).mockReset();
    vi.mocked(searchNeighborhoods).mockReset();
  });

  it('matches Arabic catalogue names despite the neighborhood prefix', () => {
    expect(exactCanonicalMatch([manhal], 'المنهل')?.id).toBe('manhal');
  });

  it('resolves GPS provider text to canonical city and neighborhood ids', async () => {
    vi.mocked(searchCities).mockResolvedValue({ content: [abha] });
    vi.mocked(searchNeighborhoods).mockResolvedValue({ content: [manhal] });

    await expect(
      resolveCanonicalLocation({ city: 'Abha', district: 'Al Manhal' }),
    ).resolves.toEqual({ city: abha, neighborhood: manhal });
    expect(searchNeighborhoods).toHaveBeenCalledWith('abha', 'Al Manhal');
  });

  it('never turns an ambiguous provider value into a canonical selection', async () => {
    vi.mocked(searchCities).mockResolvedValue({
      content: [abha, { ...abha, id: 'other', name: 'Abha Province' }],
    });
    vi.mocked(searchNeighborhoods).mockResolvedValue({ content: [] });

    const result = await resolveCanonicalLocation({ city: 'Unknown' });
    expect(result).toEqual({ city: null, neighborhood: null });
    expect(searchNeighborhoods).not.toHaveBeenCalled();
  });
});
