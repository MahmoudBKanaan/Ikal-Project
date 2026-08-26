import {
  searchCities,
  searchNeighborhoods,
  type LocationRecord,
} from './commerce-api';

export interface ReverseGeocodedLocation {
  city?: string | null;
  district?: string | null;
  subregion?: string | null;
  region?: string | null;
}

export interface CanonicalLocationResolution {
  city: LocationRecord | null;
  neighborhood: LocationRecord | null;
}

function normalizedName(value?: string | null) {
  return (value ?? '')
    .normalize('NFKD')
    .replace(/[\u0640\u064B-\u065F\u0670]/g, '')
    .toLocaleLowerCase('en-US')
    .replace(/\b(city of|city|district|dist|neighborhood)\b/g, ' ')
    .replace(/^(مدينة|حي|منطقة)\s+/u, '')
    .replace(/[\p{P}\p{S}\s]+/gu, ' ')
    .trim();
}

function names(record: LocationRecord) {
  return [record.name, record.nameAr, record.nameEn]
    .map(normalizedName)
    .filter(Boolean);
}

export function exactCanonicalMatch(
  records: LocationRecord[],
  candidate: string,
) {
  const normalizedCandidate = normalizedName(candidate);
  if (!normalizedCandidate) return null;
  return (
    records.find((record) => names(record).includes(normalizedCandidate)) ??
    (records.length === 1 ? records[0] : null)
  );
}

function candidates(values: (string | null | undefined)[]) {
  const seen = new Set<string>();
  return values.filter((value): value is string => {
    const normalized = normalizedName(value);
    if (!normalized || seen.has(normalized)) return false;
    seen.add(normalized);
    return true;
  });
}

async function resolveCity(values: string[]) {
  for (const value of values) {
    const page = await searchCities(value);
    const match = exactCanonicalMatch(page.content ?? [], value);
    if (match) return match;
  }
  return null;
}

async function resolveNeighborhood(cityId: string, values: string[]) {
  for (const value of values) {
    const page = await searchNeighborhoods(cityId, value);
    const match = exactCanonicalMatch(page.content ?? [], value);
    if (match) return match;
  }
  return null;
}

/**
 * Maps provider-specific reverse-geocoding text onto the backend's permanent
 * National Address identifiers. Ambiguous results are deliberately left for
 * the customer to select; free text is never treated as canonical identity.
 */
export async function resolveCanonicalLocation(
  geocode: ReverseGeocodedLocation,
): Promise<CanonicalLocationResolution> {
  const city = await resolveCity(
    candidates([geocode.city, geocode.subregion, geocode.region]),
  );
  if (!city) return { city: null, neighborhood: null };

  const cityNames = new Set(names(city));
  const neighborhoodCandidates = candidates([
    geocode.district,
    geocode.subregion,
  ]).filter((value) => !cityNames.has(normalizedName(value)));
  const neighborhood = await resolveNeighborhood(
    city.id,
    neighborhoodCandidates,
  );
  return { city, neighborhood };
}
