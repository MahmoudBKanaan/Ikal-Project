import { notifyRouteChange } from "@shared/api/client/request-lifecycle";

export function navigateTo(path: string): void {
  notifyRouteChange();
  window.history.pushState(null, "", path);
  window.dispatchEvent(new PopStateEvent("popstate"));
}
