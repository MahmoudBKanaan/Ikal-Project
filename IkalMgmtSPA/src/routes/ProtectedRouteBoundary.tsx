import type { PropsWithChildren } from "react";
import { Navigate, useLocation } from "react-router-dom";

import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { matchRoute } from "./route-config";
import { routeAcceptsCurrentScope, routeIsPermitted } from "./route-access";

type SessionResolution = "loading" | "authenticated" | "anonymous";

export function ProtectedRouteBoundary({
  children,
  session,
  sessionResolution,
  capabilities,
  currentScope,
  locale,
}: PropsWithChildren<{
  readonly session: CurrentUserSession | null;
  readonly sessionResolution: SessionResolution;
  readonly capabilities: Readonly<Record<string, boolean>>;
  readonly currentScope: CurrentScope;
  readonly locale: "ar" | "en";
}>) {
  const location = useLocation();
  const route = matchRoute(location.pathname);

  if (route === null) return <ConcealedNotFound locale={locale} />;
  if (route.authentication === "anonymous") return children;
  if (sessionResolution === "loading")
    return <SessionLoading locale={locale} />;
  if (sessionResolution !== "authenticated" || session === null) {
    return (
      <Navigate
        replace
        state={{ returnTo: `${location.pathname}${location.search}` }}
        to="/auth/login"
      />
    );
  }
  if (
    !routeIsPermitted(route, session, capabilities) ||
    !routeAcceptsCurrentScope(route, currentScope)
  ) {
    return route.sensitivity === "internal" ? (
      <Forbidden locale={locale} />
    ) : (
      <ConcealedNotFound locale={locale} />
    );
  }
  return children;
}

function SessionLoading({ locale }: { readonly locale: "ar" | "en" }) {
  return (
    <main aria-busy="true" className="app-shell" role="status">
      <p>{locale === "ar" ? "جارٍ التحقق من الوصول…" : "Resolving access…"}</p>
    </main>
  );
}

function Forbidden({ locale }: { readonly locale: "ar" | "en" }) {
  return (
    <main className="app-shell">
      <h1>{locale === "ar" ? "غير مسموح" : "Access denied"}</h1>
      <p>
        {locale === "ar"
          ? "لا تملك الإذن المطلوب."
          : "You do not have the required permission."}
      </p>
    </main>
  );
}

function ConcealedNotFound({ locale }: { readonly locale: "ar" | "en" }) {
  return (
    <main className="app-shell">
      <h1>{locale === "ar" ? "الصفحة غير موجودة" : "Page not found"}</h1>
      <p>
        {locale === "ar"
          ? "تعذر العثور على المورد المطلوب."
          : "The requested resource could not be found."}
      </p>
    </main>
  );
}
