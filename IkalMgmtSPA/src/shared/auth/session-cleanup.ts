import { requestLifecycle } from "@shared/api/client/request-lifecycle";
import { clearServerState } from "@shared/api/server-state";

type Cleanup = () => void | Promise<void>;
const cleanups = new Set<Cleanup>();
const signedUrls = new Set<string>();

export function registerSensitiveCleanup(cleanup: Cleanup): () => void {
  cleanups.add(cleanup);
  return () => cleanups.delete(cleanup);
}

export function trackSignedUrl(url: string): string {
  signedUrls.add(url);
  return url;
}

export async function clearSensitiveRuntimeData(): Promise<void> {
  requestLifecycle.cancelAll("logout");
  await clearServerState();
  for (const url of signedUrls) URL.revokeObjectURL(url);
  signedUrls.clear();
  await Promise.all([...cleanups].map((cleanup) => Promise.resolve(cleanup())));
  if ("serviceWorker" in navigator) {
    const registrations = await navigator.serviceWorker.getRegistrations();
    await Promise.all(
      registrations.map((registration) => registration.unregister()),
    );
  }
  if ("caches" in globalThis) {
    const keys = await caches.keys();
    await Promise.all(
      keys
        .filter((key) => key.startsWith("ikal-ifm-"))
        .map((key) => caches.delete(key)),
    );
  }
}
