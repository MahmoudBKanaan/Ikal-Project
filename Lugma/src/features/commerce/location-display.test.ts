import { describe, expect, it } from 'vitest';
import type { CustomerAddress } from './commerce-api';
import {
  cityRecordFromAddress,
  localizedLocationName,
  neighborhoodBelongsToCity,
  neighborhoodRecordFromAddress,
} from './location-display';

const address: CustomerAddress = {
  id: 'home',
  label: 'Home',
  city: 'ابها',
  district: 'حي المنهل',
  cityId: 'abha-city',
  neighborhoodId: 'abha-manhal',
  cityAr: 'ابها',
  cityEn: 'Abha',
  districtAr: 'حي المنهل',
  districtEn: 'Al Manhal Dist.',
  addressLine: 'Street 1',
};

describe('location display', () => {
  it('uses Arabic or English names without treating them as identifiers', () => {
    expect(localizedLocationName(cityRecordFromAddress(address, 'ar'), 'ar')).toBe(
      'ابها',
    );
    expect(localizedLocationName(cityRecordFromAddress(address, 'en'), 'en')).toBe(
      'Abha',
    );
    expect(cityRecordFromAddress(address, 'ar')?.id).toBe('abha-city');
    expect(cityRecordFromAddress(address, 'en')?.id).toBe('abha-city');
    expect(neighborhoodRecordFromAddress(address, 'en')?.id).toBe(
      'abha-manhal',
    );
  });

  it('clears a neighborhood that does not belong to the next city', () => {
    const neighborhood = neighborhoodRecordFromAddress(address, 'en');
    expect(neighborhoodBelongsToCity(neighborhood, 'abha-city')).toBe(true);
    expect(neighborhoodBelongsToCity(neighborhood, 'riyadh-city')).toBe(false);
    expect(neighborhoodBelongsToCity({ id: 'orphan', name: 'X' }, 'abha-city')).toBe(
      false,
    );
    expect(neighborhoodBelongsToCity(null, 'abha-city')).toBe(false);
  });
});
