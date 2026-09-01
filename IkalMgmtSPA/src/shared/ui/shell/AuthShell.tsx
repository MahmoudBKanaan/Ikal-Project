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
      <div aria-hidden="true" className="auth-shell__backdrop" />
      <header className="auth-shell__topbar">
        <div className="auth-shell__brand">
          <span aria-hidden="true" className="auth-shell__brand-mark">
            <svg viewBox="0 0 24 24">
              <path d="M12 3 4.5 6v5.3c0 4.7 3.1 8.3 7.5 9.7 4.4-1.4 7.5-5 7.5-9.7V6L12 3Z" />
              <path d="m8.8 12 2 2 4.5-4.5" />
            </svg>
          </span>
          <span className="auth-shell__brand-copy">
            <strong>Ikal Foods Management</strong>
            <small>
              {locale === "ar" ? "بوابة الإدارة" : "Management portal"}
            </small>
          </span>
        </div>
        <button
          className="auth-shell__locale-button"
          onClick={onToggleLocale}
          type="button"
        >
          العربية / English
        </button>
      </header>
      <section
        aria-label="Secure authentication"
        className="auth-shell__content"
      >
        {children}
      </section>
    </main>
  );
}
