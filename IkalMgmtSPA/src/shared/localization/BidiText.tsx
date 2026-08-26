import type { ReactNode } from "react";

export function BidiText({
  children,
  language,
}: {
  readonly children: ReactNode;
  readonly language?: "ar" | "en";
}) {
  return (
    <bdi className="bidi-isolate" dir="auto" lang={language}>
      {children}
    </bdi>
  );
}

export type BidiValueKind =
  "email" | "phone" | "id" | "url" | "code" | "mixed-name";

export function BidiValue({
  children,
  kind,
}: {
  readonly children: ReactNode;
  readonly kind: BidiValueKind;
}) {
  return (
    <bdi
      className={`bidi-isolate bidi-value bidi-value--${kind}`}
      data-bidi-kind={kind}
      dir={kind === "mixed-name" ? "auto" : "ltr"}
    >
      {children}
    </bdi>
  );
}
