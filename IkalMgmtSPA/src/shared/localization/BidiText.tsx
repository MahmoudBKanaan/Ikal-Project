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
