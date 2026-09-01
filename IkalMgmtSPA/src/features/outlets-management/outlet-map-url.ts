export function outletGoogleMapsUrl(outlet: {
  readonly latitude: string | null;
  readonly longitude: string | null;
}): string | null {
  if (outlet.latitude === null || outlet.longitude === null) return null;
  const latitude = Number(outlet.latitude);
  const longitude = Number(outlet.longitude);
  if (
    !Number.isFinite(latitude) ||
    !Number.isFinite(longitude) ||
    latitude < -90 ||
    latitude > 90 ||
    longitude < -180 ||
    longitude > 180
  ) {
    return null;
  }
  return `https://www.google.com/maps/search/?api=1&query=${latitude},${longitude}`;
}
