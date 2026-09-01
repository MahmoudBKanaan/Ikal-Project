const sections = [
  { path: "/brands", en: "Brands", ar: "العلامات" },
  {
    path: "/brands/legal-entities",
    en: "Legal entities",
    ar: "الكيانات القانونية",
  },
  { path: "/brands/outlets", en: "Outlets", ar: "الفروع" },
  { path: "/brands/kitchens", en: "Kitchens", ar: "المطابخ" },
] as const;

export function BrandsAdministrationNav({
  locale,
}: {
  readonly locale: "ar" | "en";
}) {
  return (
    <nav
      aria-label={
        locale === "ar"
          ? "إدارة العلامات والمواقع"
          : "Brand and location administration"
      }
    >
      <ul>
        {sections.map((section) => (
          <li key={section.path}>
            <a href={section.path}>
              {locale === "ar" ? section.ar : section.en}
            </a>
          </li>
        ))}
      </ul>
    </nav>
  );
}
