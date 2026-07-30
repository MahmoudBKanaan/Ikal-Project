import { requestLifecycle } from "@shared/api/client/request-lifecycle";
import { clearServerState } from "@shared/api/server-state";

const detailClosers = new Set<() => void>();

export function registerSensitiveDetailCloser(close: () => void): () => void {
  detailClosers.add(close);
  return () => detailClosers.delete(close);
}

export async function prepareScopeTransition(validPath = "/"): Promise<void> {
  requestLifecycle.cancelAll("scope-change");
  await clearServerState();
  for (const close of detailClosers) close();
  window.history.replaceState(null, "", validPath);
  window.dispatchEvent(new PopStateEvent("popstate"));
}
