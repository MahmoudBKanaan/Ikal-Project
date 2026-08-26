import { requestLifecycle } from "@shared/api/client/request-lifecycle";
import { cancelActiveApiRequests } from "@shared/api/client/request";
import { clearServerState } from "@shared/api/server-state";
import { replaceRoute } from "@routes/navigation";

const detailClosers = new Set<() => void>();

export function registerSensitiveDetailCloser(close: () => void): () => void {
  detailClosers.add(close);
  return () => detailClosers.delete(close);
}

export async function prepareScopeTransition(validPath = "/"): Promise<void> {
  // Abort reads, polling and mutations before any scoped cache is discarded.
  requestLifecycle.cancelAll("scope-change");
  cancelActiveApiRequests("scope-change");
  await clearServerState();
  for (const close of detailClosers) close();
  replaceRoute(validPath);
}
