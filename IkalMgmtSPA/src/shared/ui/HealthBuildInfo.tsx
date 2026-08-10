import { environment } from "@shared/config/environment";

export type BackendReachability = "not-checked" | "reachable" | "unreachable";

export function HealthBuildInfo({
  backendReachability = "not-checked",
}: {
  readonly backendReachability?: BackendReachability;
}) {
  return (
    <section aria-labelledby="health-build-title" className="health-build-info">
      <h2 id="health-build-title">Build information</h2>
      <dl>
        <div>
          <dt>Frontend release</dt>
          <dd>
            <bdi>{environment.releaseId}</bdi>
          </dd>
        </div>
        <div>
          <dt>Environment</dt>
          <dd>
            <bdi>{environment.appEnvironment}</bdi>
          </dd>
        </div>
        <div>
          <dt>Backend reachability</dt>
          <dd>
            <bdi>{backendReachability}</bdi>
          </dd>
        </div>
      </dl>
      <p>
        This view excludes endpoint URLs, credentials, tokens, provider details,
        hostnames, database state, and backend version internals.
      </p>
    </section>
  );
}
