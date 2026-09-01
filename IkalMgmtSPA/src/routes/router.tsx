import { createBrowserRouter, redirect } from "react-router-dom";

import { App } from "@app/App";
import { routeRegistry } from "./route-registry";
import { RouteErrorBoundary } from "./RouteErrorBoundary";
import { oidcCallbackRecoveryPath } from "./oidc-callback-recovery";

const canonicalRedirects = [
  ["/offers", "/marketing/offers"],
  ["/loyalty", "/marketing/loyalty"],
  ["/storage-locations", "/inventory"],
  ["/hr/hire", "/hr/onboarding"],
  ["/auth/forgot-password", "/auth/password-reset"],
  ["/delivery/couriers", "/delivery/carriers"],
  ["/content", "/content/ikal"],
  ["/content/pages/new", "/content/ikal/pages/new"],
  ["/content/banners", "/content/ikal/banners"],
  ["/content/faqs", "/content/ikal/faqs"],
  ["/content/legal", "/content/ikal/legal"],
  ["/content/contact-messages", "/content/ikal/contact-messages"],
  ["/content/hero", "/content/luqma"],
] as const;

export const appRouter = createBrowserRouter([
  {
    path: "/",
    element: <App />,
    errorElement: <RouteErrorBoundary />,
    children: [
      ...canonicalRedirects.map(([path, target]) => ({
        path,
        loader: () => redirect(target),
      })),
      {
        path: "/hr/termination/:employeeId",
        loader: () => redirect("/hr/terminations"),
      },
      {
        path: "/content/pages/:pageId/edit",
        loader: ({ params }) =>
          redirect(`/content/ikal/pages/${params["pageId"]}/edit`),
      },
      {
        path: "/content/pages/:pageId",
        loader: ({ params }) =>
          redirect(`/content/ikal/pages/${params["pageId"]}`),
      },
      {
        path: "/content/contact-messages/:messageId",
        loader: ({ params }) =>
          redirect(`/content/ikal/contact-messages/${params["messageId"]}`),
      },
      {
        path: "/auth/callback",
        loader: ({ request }) => {
          const recoveryPath = oidcCallbackRecoveryPath(request.url);
          return recoveryPath === null ? null : redirect(recoveryPath);
        },
      },
      ...routeRegistry
        .filter(({ id }) => id !== "auth-callback")
        .map(({ path }) => ({ path })),
      { path: "*" },
    ],
  },
]);
