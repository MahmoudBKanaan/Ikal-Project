import { matchPath } from "react-router-dom";

import { matchRoute } from "./route-config";
import { routeRegistry, type AppRoute } from "./route-registry";

const explicitParents: Partial<
  Readonly<Record<AppRoute, (pathname: string) => string>>
> = {
  "item-editor-create": () => "/menus",
  "item-editor": () => "/menus",
  "price-editor": (pathname) => pathname.replace(/\/prices$/u, "/edit"),
};

/** Resolves the closest registered page that contains the current SPA page. */
export function embeddedParentPath(pathname: string): string | null {
  const current = matchRoute(pathname);
  if (current?.authentication !== "authenticated") return null;

  const explicitParent = explicitParents[current.id];
  if (explicitParent !== undefined) return explicitParent(pathname);

  const currentDepth = routeDepth(current.path);
  const candidates = routeRegistry
    .filter(
      (candidate) =>
        candidate.authentication === "authenticated" &&
        candidate.id !== "foundation" &&
        candidate.id !== current.id &&
        routeDepth(candidate.path) < currentDepth,
    )
    .map((candidate) => ({
      candidate,
      match: matchPath({ path: candidate.path, end: false }, pathname),
    }))
    .filter(
      (
        entry,
      ): entry is typeof entry & {
        readonly match: NonNullable<typeof entry.match>;
      } => entry.match !== null,
    )
    .sort(
      (left, right) =>
        routeDepth(right.candidate.path) - routeDepth(left.candidate.path),
    );

  return candidates[0]?.match.pathnameBase ?? null;
}

function routeDepth(path: string): number {
  return path.split("/").filter(Boolean).length;
}
