import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";

export function MenuDetailPage({
  locale,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
}) {
  const ar = locale === "ar";
  return (
    <section aria-labelledby="menu-detail-title">
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "القوائم", "التفاصيل"] : ["Home", "Menus", "Detail"]
        }
        title={ar ? "تفاصيل القائمة" : "Menu detail"}
      />
      <h1 id="menu-detail-title">{ar ? "تفاصيل القائمة" : "Menu detail"}</h1>
      <p role="status">
        {ar
          ? "تفاصيل القائمة غير متاحة حتى تفعيل العقد."
          : "Menu detail is unavailable until its contract is activated."}
      </p>
    </section>
  );
}

export default MenuDetailPage;
