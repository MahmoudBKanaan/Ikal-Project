import type { PropsWithChildren } from "react";

import type { CurrentScope } from "@shared/scope/current-scope";
import { ActiveScopeIndicator } from "@shared/scope/ActiveScopeIndicator";
import { translate, type MessageKey } from "@shared/localization/messages";
import { GlobalBanner, type GlobalBannerKind } from "@shared/ui/GlobalBanner";
import { PageMeta } from "@shared/ui/PageMeta";

const destinations: readonly MessageKey[] = [
  "navigation.dashboard",
  "navigation.orders",
  "navigation.menu",
  "navigation.people",
  "navigation.more",
];

export function AuthenticatedShell({
  scope,
  locale,
  navigationExpanded,
  onToggleNavigation,
  onToggleLocale,
  banner,
  dashboardEnabled = false,
  menuEnabled = false,
  customersEnabled = false,
  ordersEnabled = false,
  children,
}: PropsWithChildren<{
  readonly scope: CurrentScope;
  readonly locale: "ar" | "en";
  readonly navigationExpanded: boolean;
  readonly dashboardEnabled?: boolean;
  readonly menuEnabled?: boolean;
  readonly customersEnabled?: boolean;
  readonly ordersEnabled?: boolean;
  readonly onToggleNavigation: () => void;
  readonly onToggleLocale: () => void;
  readonly banner?: {
    readonly kind: GlobalBannerKind;
    readonly message: string;
  };
}>) {
  return (
    <div
      className="management-shell"
      dir={locale === "ar" ? "rtl" : "ltr"}
      lang={locale}
    >
      <a className="skip-link" href="#main-content">
        {translate(locale, "app.skipToContent")}
      </a>
      <aside
        aria-label={translate(locale, "app.sidebar")}
        className="desktop-sidebar"
      >
        <strong>IFM</strong>
        <button
          aria-controls="desktop-navigation"
          aria-expanded={navigationExpanded}
          onClick={onToggleNavigation}
          type="button"
        >
          {translate(locale, "app.collapseSidebar")}
        </button>
        <nav
          aria-label={translate(locale, "app.desktopNavigation")}
          hidden={!navigationExpanded}
          id="desktop-navigation"
        >
          {destinations.map((key, index) =>
            (index === 0 && dashboardEnabled) ||
            (index === 1 && ordersEnabled) ||
            (index === 2 && menuEnabled) ||
            (index === 3 && customersEnabled) ? (
              <a
                aria-current={
                  window.location.pathname ===
                  (index === 0
                    ? "/dashboard"
                    : index === 1
                      ? "/orders"
                      : index === 2
                        ? "/menus"
                        : "/customers")
                    ? "page"
                    : undefined
                }
                href={
                  index === 0
                    ? "/dashboard"
                    : index === 1
                      ? "/orders"
                      : index === 2
                        ? "/menus"
                        : "/customers"
                }
                key={key}
              >
                {translate(locale, key)}
              </a>
            ) : (
              <button disabled key={key} type="button">
                {translate(locale, key)}
              </button>
            ),
          )}
        </nav>
      </aside>
      <div className="shell-workspace">
        <div aria-label={translate(locale, "app.globalMessages")} role="region">
          {banner === undefined ? null : <GlobalBanner {...banner} />}
        </div>
        <header className="top-app-bar">
          <span className="mobile-brand">IFM</span>
          <PageMeta
            breadcrumbs={
              locale === "ar"
                ? ["الرئيسية", "لوحة التحكم"]
                : ["Home", "Dashboard"]
            }
            title={locale === "ar" ? "لوحة التحكم" : "Dashboard"}
          />
          <ActiveScopeIndicator scope={scope} />
          <button onClick={onToggleLocale} type="button">
            العربية / English
          </button>
          <button aria-label={translate(locale, "app.alerts")} type="button">
            {translate(locale, "app.alerts")}
          </button>
          <button
            aria-label={translate(locale, "app.sessionMenu")}
            type="button"
          >
            {translate(locale, "app.sessionMenu")}
          </button>
        </header>
        <main className="shell-content" id="main-content" tabIndex={-1}>
          {children}
        </main>
        <nav
          aria-label={translate(locale, "app.mobileNavigation")}
          className="mobile-navigation"
        >
          {destinations.map((key, index) =>
            (index === 0 && dashboardEnabled) ||
            (index === 1 && ordersEnabled) ||
            (index === 2 && menuEnabled) ||
            (index === 3 && customersEnabled) ? (
              <a
                aria-current={
                  window.location.pathname ===
                  (index === 0
                    ? "/dashboard"
                    : index === 1
                      ? "/orders"
                      : index === 2
                        ? "/menus"
                        : "/customers")
                    ? "page"
                    : undefined
                }
                href={
                  index === 0
                    ? "/dashboard"
                    : index === 1
                      ? "/orders"
                      : index === 2
                        ? "/menus"
                        : "/customers"
                }
                key={key}
              >
                {translate(locale, key)}
              </a>
            ) : (
              <button disabled key={key} type="button">
                {translate(locale, key)}
              </button>
            ),
          )}
        </nav>
      </div>
    </div>
  );
}
