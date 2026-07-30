import { useEffect } from "react";

export function PageMeta({
  title,
  breadcrumbs,
}: {
  readonly title: string;
  readonly breadcrumbs: readonly string[];
}) {
  useEffect(() => {
    document.title = `${title} · IFM`;
  }, [title]);
  return (
    <nav aria-label="Breadcrumb">
      <ol>
        {breadcrumbs.map((item) => (
          <li key={item}>{item}</li>
        ))}
      </ol>
    </nav>
  );
}
