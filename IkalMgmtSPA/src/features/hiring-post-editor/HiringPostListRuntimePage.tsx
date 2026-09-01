import { useBackendResource } from "@shared/api/use-backend-resource";
import type { CurrentScope } from "@shared/scope/current-scope";
import { loadHiringPosts } from "./api";
import { HiringPostListPage } from "./HiringPostListPage";

export function HiringPostListRuntimePage({
  locale,
  scope,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
}) {
  const result = useBackendResource(
    JSON.stringify(["recruitment-jobs", locale, scope]),
    (signal) => loadHiringPosts(locale, signal),
  );
  return (
    <HiringPostListPage
      locale={locale}
      jobs={result.kind === "success" ? result.value : []}
      loading={result.kind === "loading"}
      loadFailed={result.kind !== "loading" && result.kind !== "success"}
      scope={scope}
    />
  );
}

export default HiringPostListRuntimePage;
