import { useEffect } from "react";
import { BidiText } from "@shared/localization/BidiText";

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
        {breadcrumbs.map((item, index) => (
          <li
            aria-current={index === breadcrumbs.length - 1 ? "page" : undefined}
            key={`${item}-${String(index)}`}
          >
            <BidiText>{item}</BidiText>
          </li>
        ))}
      </ol>
    </nav>
  );
}
