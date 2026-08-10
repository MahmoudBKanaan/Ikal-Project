import { type PropsWithChildren, useEffect, useRef, useState } from "react";

import type { CurrentScope } from "@shared/scope/current-scope";
import { ActiveScopeIndicator } from "@shared/scope/ActiveScopeIndicator";
import { translate, type MessageKey } from "@shared/localization/messages";
import { GlobalBanner, type GlobalBannerKind } from "@shared/ui/GlobalBanner";
import { PageMeta } from "@shared/ui/PageMeta";
import {
  activeNavigationItem,
  type NavigationItem,
} from "@routes/navigation-catalog";
import { SpaLink } from "@shared/ui/SpaLink";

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
  onLogout = () => Promise.resolve(),
  banner,
  dashboardEnabled = false,
  menuEnabled = false,
  customersEnabled = false,
  ordersEnabled = false,
  moreEnabled = false,
  navigationItems,
  children,
}: PropsWithChildren<{
  readonly scope: CurrentScope;
  readonly locale: "ar" | "en";
  readonly navigationExpanded: boolean;
  readonly dashboardEnabled?: boolean;
  readonly menuEnabled?: boolean;
  readonly customersEnabled?: boolean;
  readonly ordersEnabled?: boolean;
  readonly moreEnabled?: boolean;
  readonly navigationItems?: readonly NavigationItem[];
  readonly onToggleNavigation: () => void;
  readonly onToggleLocale: () => void;
  readonly onLogout?: () => Promise<void>;
  readonly banner?: {
    readonly kind: GlobalBannerKind;
    readonly message: string;
  };
}>) {
  const [isHidingSidebar, setIsHidingSidebar] = useState(false);
  const [isLoggingOut, setIsLoggingOut] = useState(false);
  const activeItem = activeNavigationItem(
    navigationItems ?? [],
    window.location.pathname,
  );
  const hideTimer = useRef<number | null>(null);

  useEffect(
    () => () => {
      if (hideTimer.current !== null) {
        window.clearTimeout(hideTimer.current);
      }
    },
    [],
  );

  const hideSidebar = () => {
    if (isHidingSidebar) {
      return;
    }
    if (prefersReducedMotion()) {
      onToggleNavigation();
      return;
    }
    setIsHidingSidebar(true);
    hideTimer.current = window.setTimeout(() => {
      hideTimer.current = null;
      setIsHidingSidebar(false);
      onToggleNavigation();
    }, 950);
  };

  return (
    <div
      className={`management-shell${isHidingSidebar ? " management-shell--blasting" : ""}`}
      data-navigation={navigationExpanded ? "expanded" : "collapsed"}
      dir={locale === "ar" ? "rtl" : "ltr"}
      lang={locale}
    >
      <a className="skip-link" href="#main-content">
        {translate(locale, "app.skipToContent")}
      </a>
      {isHidingSidebar ? (
        <div aria-hidden="true" className="viewport-nuclear-blast">
          <span className="blast-flash" />
          <span className="blast-shockwave" />
          <span className="blast-ground-wave" />
          <span className="blast-embers" />
        </div>
      ) : null}
      <aside
        aria-label={translate(locale, "app.sidebar")}
        className={`desktop-sidebar${navigationExpanded ? "" : " desktop-sidebar--collapsed"}${isHidingSidebar ? " desktop-sidebar--detonating" : ""}`}
        hidden={!navigationExpanded}
      >
        <strong>IFM</strong>
        <button
          aria-controls="desktop-navigation"
          aria-expanded={navigationExpanded}
          aria-label={translate(
            locale,
            navigationExpanded ? "app.hideSidebar" : "app.expandSidebar",
          )}
          className="sidebar-toggle"
          disabled={isHidingSidebar}
          onClick={hideSidebar}
          title={translate(
            locale,
            navigationExpanded ? "app.hideSidebar" : "app.expandSidebar",
          )}
          type="button"
        >
          <span aria-hidden="true" className="sidebar-toggle-icon">
            {navigationExpanded
              ? locale === "ar"
                ? "›"
                : "‹"
              : locale === "ar"
                ? "‹"
                : "›"}
          </span>
          <span className="sidebar-toggle-label">
            {translate(
              locale,
              navigationExpanded ? "app.hideSidebar" : "app.expandSidebar",
            )}
          </span>
        </button>
        <nav
          aria-label={translate(locale, "app.desktopNavigation")}
          hidden={!navigationExpanded}
          id="desktop-navigation"
        >
          {navigationItems !== undefined ? (
            <FullDesktopNavigation items={navigationItems} locale={locale} />
          ) : (
            destinations.map((key, index) =>
              (index === 0 && dashboardEnabled) ||
              (index === 1 && ordersEnabled) ||
              (index === 2 && menuEnabled) ||
              (index === 3 && customersEnabled) ||
              (index === 4 && moreEnabled) ? (
                <SpaLink
                  aria-current={
                    window.location.pathname ===
                    (index === 0
                      ? "/dashboard"
                      : index === 1
                        ? "/orders"
                        : index === 2
                          ? "/menus"
                          : index === 3
                            ? "/customers"
                            : "/settings")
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
                          : index === 3
                            ? "/customers"
                            : "/settings"
                  }
                  key={key}
                >
                  {translate(locale, key)}
                </SpaLink>
              ) : (
                <button disabled key={key} type="button">
                  {translate(locale, key)}
                </button>
              ),
            )
          )}
        </nav>
      </aside>
      <div className="shell-workspace">
        <div aria-label={translate(locale, "app.globalMessages")} role="region">
          {banner === undefined ? null : <GlobalBanner {...banner} />}
        </div>
        <header className="top-app-bar">
          <span className="mobile-brand">IFM</span>
          {!navigationExpanded ? (
            <button
              aria-controls="desktop-navigation"
              aria-expanded="false"
              className="show-sidebar-button"
              onClick={onToggleNavigation}
              type="button"
            >
              <span aria-hidden="true">{locale === "ar" ? "‹" : "›"}</span>
              {translate(locale, "app.showSidebar")}
            </button>
          ) : null}
          <PageMeta
            breadcrumbs={
              activeItem?.breadcrumbs[locale] ??
              (locale === "ar" ? ["الرئيسية"] : ["Home"])
            }
            title={activeItem?.label[locale] ?? "IFM"}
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
            disabled={isLoggingOut}
            onClick={() => {
              if (isLoggingOut) return;
              setIsLoggingOut(true);
              void onLogout().finally(() => {
                setIsLoggingOut(false);
              });
            }}
            type="button"
          >
            {isLoggingOut
              ? locale === "ar"
                ? "جارٍ تسجيل الخروج…"
                : "Signing out…"
              : locale === "ar"
                ? "تسجيل الخروج"
                : "Sign out"}
          </button>
        </header>
        {/* The main landmark owns the viewport's scroll region and must be keyboard-focusable. */}
        {/* eslint-disable-next-line jsx-a11y/no-noninteractive-tabindex */}
        <main className="shell-content" id="main-content" tabIndex={0}>
          {children}
        </main>
        {navigationItems !== undefined && navigationItems.length > 0 ? (
          <details className="mobile-all-functions">
            <summary>
              {locale === "ar" ? "كل الوظائف" : "All functions"}
            </summary>
            <nav
              aria-label={
                locale === "ar"
                  ? "جميع وظائف الإدارة"
                  : "All management functions"
              }
            >
              {navigationItems.map((item) => (
                <SpaLink href={item.path} key={item.id}>
                  {item.label[locale]}
                </SpaLink>
              ))}
            </nav>
          </details>
        ) : null}
        <nav
          aria-label={translate(locale, "app.mobileNavigation")}
          className="mobile-navigation"
        >
          {destinations.map((key, index) =>
            (index === 0 && dashboardEnabled) ||
            (index === 1 && ordersEnabled) ||
            (index === 2 && menuEnabled) ||
            (index === 3 && customersEnabled) ||
            (index === 4 && moreEnabled) ? (
              <SpaLink
                aria-current={
                  pathIsSelected(window.location.pathname, mobilePath(index))
                    ? "page"
                    : undefined
                }
                href={mobilePath(index)}
                key={key}
              >
                {translate(locale, key)}
              </SpaLink>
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

function mobilePath(index: number): string {
  return index === 0
    ? "/dashboard"
    : index === 1
      ? "/orders"
      : index === 2
        ? "/menus"
        : index === 3
          ? "/customers"
          : "/settings";
}

function pathIsSelected(pathname: string, path: string): boolean {
  return pathname === path || pathname.startsWith(`${path}/`);
}

function prefersReducedMotion(): boolean {
  const browserWindow: {
    readonly matchMedia?: (query: string) => MediaQueryList;
  } = window;
  return (
    browserWindow.matchMedia?.("(prefers-reduced-motion: reduce)").matches ??
    false
  );
}

function FullDesktopNavigation({
  items,
  locale,
}: {
  readonly items: readonly NavigationItem[];
  readonly locale: "ar" | "en";
}) {
  const groups = new Map<string, NavigationItem[]>();
  for (const item of items) {
    const key = item.group[locale];
    groups.set(key, [...(groups.get(key) ?? []), item]);
  }
  return (
    <>
      {[...groups.entries()].map(([group, groupItems]) => (
        <section className="desktop-navigation-group" key={group}>
          <h2>{group}</h2>
          {groupItems.map((item) => (
            <SpaLink
              aria-current={
                activeNavigationItem([item], window.location.pathname) !== null
                  ? "page"
                  : undefined
              }
              href={item.path}
              key={item.id}
            >
              {item.label[locale]}
            </SpaLink>
          ))}
        </section>
      ))}
    </>
  );
}
