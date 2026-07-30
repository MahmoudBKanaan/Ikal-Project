import type { PropsWithChildren } from "react";

export function AuthShell({
  children,
  locale,
  onToggleLocale,
}: PropsWithChildren<{
  readonly locale: "ar" | "en";
  readonly onToggleLocale: () => void;
}>) {
  return (
    <main className="auth-shell" dir={locale === "ar" ? "rtl" : "ltr"}>
      <header>
        <strong>Ikal Foods Management</strong>
        <button onClick={onToggleLocale} type="button">
          العربية / English
        </button>
      </header>
      <section aria-label="Secure authentication">{children}</section>
    </main>
  );
}
