import { notifyRouteChange } from "@shared/api/client/request-lifecycle";

type NavigateOptions = Readonly<{ replace?: boolean; state?: unknown }>;
type RouterNavigate = (path: string, options?: NavigateOptions) => void;

let routerNavigate: RouterNavigate | null = null;

export function configureRouterNavigation(
  navigate: RouterNavigate | null,
): void {
  routerNavigate = navigate;
}

export function navigateTo(path: string, options?: NavigateOptions): void {
  if (routerNavigate === null)
    throw new Error("Declarative router is not ready");
  notifyRouteChange();
  routerNavigate(path, options);
}

export function replaceRoute(path: string, state?: unknown): void {
  navigateTo(path, { replace: true, state });
}
