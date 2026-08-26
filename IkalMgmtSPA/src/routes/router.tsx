import { createBrowserRouter, redirect } from "react-router-dom";

import { App } from "@app/App";
import { routeRegistry } from "./route-registry";
import { RouteErrorBoundary } from "./RouteErrorBoundary";

const canonicalRedirects = [
  ["/offers", "/marketing/offers"],
  ["/loyalty", "/marketing/loyalty"],
  ["/storage-locations", "/inventory"],
  ["/hr/hire", "/hr/onboarding"],
  ["/auth/forgot-password", "/auth/password-reset"],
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
      ...routeRegistry.map(({ path }) => ({ path })),
      { path: "*" },
    ],
  },
]);
