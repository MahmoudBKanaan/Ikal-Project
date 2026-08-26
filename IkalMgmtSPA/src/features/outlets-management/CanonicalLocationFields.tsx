import { SaudiLocationFields } from "@shared/location";

export function CanonicalLocationFields({
  locale,
  initialCityId = "",
  initialNeighborhoodId = "",
  neighborhoodRequired = false,
}: {
  readonly locale: "ar" | "en";
  readonly initialCityId?: string;
  readonly initialNeighborhoodId?: string;
  readonly neighborhoodRequired?: boolean;
}) {
  return (
    <SaudiLocationFields
      locale={locale}
      initialCityId={initialCityId}
      initialNeighborhoodId={initialNeighborhoodId}
      neighborhoodRequired={neighborhoodRequired}
    />
  );
}
