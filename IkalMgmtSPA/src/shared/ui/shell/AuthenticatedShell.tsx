import { type PropsWithChildren, useEffect, useRef, useState } from "react";
import { useLocation } from "react-router-dom";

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
import { matchRoute } from "@routes/route-config";
import { embeddedParentPath } from "@routes/route-hierarchy";
import { BackendStatusButton } from "./BackendStatusButton";
import { TopBarAlerts } from "./TopBarAlerts";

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
  alertsEnabled = false,
  alertsResolveEnabled = false,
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
  readonly alertsEnabled?: boolean;
  readonly alertsResolveEnabled?: boolean;
  readonly navigationItems?: readonly NavigationItem[];
  readonly onToggleNavigation: () => void;
  readonly onToggleLocale: () => void;
  readonly onLogout?: () => Promise<void>;
  readonly banner?: {
    readonly kind: GlobalBannerKind;
    readonly message: string;
  };
}>) {
  const location = useLocation();
  const [isLoggingOut, setIsLoggingOut] = useState(false);
  const activeRoute = matchRoute(location.pathname);
  const parentPath = embeddedParentPath(location.pathname);
  const mainRef = useRef<HTMLElement>(null);
  const previousPathname = useRef(location.pathname);

  useEffect(() => {
    if (previousPathname.current === location.pathname) return;
    previousPathname.current = location.pathname;
    mainRef.current?.focus({ preventScroll: true });
  }, [location.pathname]);

  return (
    <div
      className="management-shell"
      data-navigation={navigationExpanded ? "expanded" : "collapsed"}
      dir={locale === "ar" ? "rtl" : "ltr"}
      lang={locale}
    >
      <a className="skip-link" href="#main-content">
        {translate(locale, "app.skipToContent")}
      </a>
      <aside
        aria-label={translate(locale, "app.sidebar")}
        className={`desktop-sidebar${navigationExpanded ? "" : " desktop-sidebar--collapsed"}`}
        hidden={!navigationExpanded}
      >
        <button
          aria-controls="desktop-navigation"
          aria-expanded={navigationExpanded}
          aria-label={translate(
            locale,
            navigationExpanded ? "app.hideSidebar" : "app.expandSidebar",
          )}
          className="sidebar-toggle"
          onClick={onToggleNavigation}
          title={translate(
            locale,
            navigationExpanded ? "app.hideSidebar" : "app.expandSidebar",
          )}
          type="button"
        >
          <span aria-hidden="true" className="sidebar-toggle-icon">
            <svg viewBox="0 0 24 24">
              <path d="m14.5 6-6 6 6 6" />
            </svg>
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
            <FullDesktopNavigation
              items={navigationItems}
              locale={locale}
              pathname={location.pathname}
            />
          ) : (
            destinations.map((key, index) =>
              (index === 0 && dashboardEnabled) ||
              (index === 1 && ordersEnabled) ||
              (index === 2 && menuEnabled) ||
              (index === 3 && customersEnabled) ||
              (index === 4 && moreEnabled) ? (
                <SpaLink
                  aria-current={
                    location.pathname ===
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
              activeRoute?.breadcrumbs[locale] ??
              (locale === "ar" ? ["الرئيسية"] : ["Home"])
            }
            title={activeRoute?.title[locale] ?? "IFM"}
          />
          <ActiveScopeIndicator locale={locale} scope={scope} />
          <BackendStatusButton locale={locale} />
          <button onClick={onToggleLocale} type="button">
            العربية / English
          </button>
          <TopBarAlerts
            canResolve={alertsResolveEnabled}
            enabled={alertsEnabled}
            locale={locale}
          />
          <button
            aria-label={
              isLoggingOut
                ? locale === "ar"
                  ? "جارٍ تسجيل الخروج…"
                  : "Signing out…"
                : locale === "ar"
                  ? "تسجيل الخروج"
                  : "Sign out"
            }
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
        {/* The main landmark owns the viewport's scroll region and receives route-change focus. */}
        <main
          className="shell-content"
          id="main-content"
          ref={mainRef}
          // This element owns scrolling on compact viewports. Keyboard access
          // is required by WCAG 2.1.1 and Safari's scroll-region behavior.
          // eslint-disable-next-line jsx-a11y/no-noninteractive-tabindex
          tabIndex={0}
        >
          {parentPath === null ? null : (
            <div className="embedded-page-return-row">
              <SpaLink className="embedded-page-return" href={parentPath}>
                <span aria-hidden="true">{locale === "ar" ? "→" : "←"}</span>
                {locale === "ar"
                  ? "العودة إلى الصفحة الأصلية"
                  : "Return to parent page"}
              </SpaLink>
            </div>
          )}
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
                  pathIsSelected(location.pathname, mobilePath(index))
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

function FullDesktopNavigation({
  items,
  locale,
  pathname,
}: {
  readonly items: readonly NavigationItem[];
  readonly locale: "ar" | "en";
  readonly pathname: string;
}) {
  const activeItem = activeNavigationItem(items, pathname);
  const [expandedGroups, setExpandedGroups] = useState<
    Readonly<Record<string, boolean>>
  >(() =>
    Object.fromEntries(
      items.map((item) => [item.group[locale], false] as const),
    ),
  );
  const groups = new Map<string, NavigationItem[]>();
  for (const item of items) {
    const key = item.group[locale];
    groups.set(key, [...(groups.get(key) ?? []), item]);
  }
  return (
    <>
      {[...groups.entries()].map(([group, groupItems], groupIndex) => {
        const isExpanded = expandedGroups[group] ?? false;
        const panelId = `desktop-navigation-group-${String(groupIndex)}`;
        return (
          <section className="desktop-navigation-group" key={group}>
            <h2>
              <button
                aria-controls={panelId}
                aria-expanded={isExpanded}
                aria-label={`${group}, ${
                  isExpanded
                    ? locale === "ar"
                      ? "طي القسم"
                      : "collapse section"
                    : locale === "ar"
                      ? "توسيع القسم"
                      : "expand section"
                }`}
                className="desktop-navigation-group__toggle"
                onClick={() => {
                  setExpandedGroups((current) => ({
                    ...current,
                    [group]: !isExpanded,
                  }));
                }}
                type="button"
              >
                <span>{group}</span>
                <span
                  aria-hidden="true"
                  className="desktop-navigation-group__chevron"
                  data-expanded={isExpanded}
                >
                  <svg viewBox="0 0 24 24">
                    <path d="m7 10 5 5 5-5" />
                  </svg>
                </span>
              </button>
            </h2>
            <div
              className="desktop-navigation-group__items"
              hidden={!isExpanded}
              id={panelId}
            >
              {groupItems.map((item) => (
                <SpaLink
                  aria-current={activeItem?.id === item.id ? "page" : undefined}
                  href={item.path}
                  key={item.id}
                >
                  {item.label[locale]}
                </SpaLink>
              ))}
            </div>
          </section>
        );
      })}
    </>
  );
}
