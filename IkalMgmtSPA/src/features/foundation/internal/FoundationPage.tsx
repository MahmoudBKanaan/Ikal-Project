import { environment } from "@shared/config/environment";
import { HealthBuildInfo } from "@shared/ui/HealthBuildInfo";

export function FoundationPage() {
  return (
    <div className="app-shell">
      <section aria-labelledby="foundation-title" className="foundation-card">
        <p className="eyebrow">Ikal Foods Management</p>
        <h1 id="foundation-title">IFM application foundation</h1>
        <p>
          The strict frontend foundation is ready. Product routes remain
          intentionally unavailable until their P0 decisions, API contracts, and
          permissions are approved.
        </p>
        <dl>
          <div>
            <dt>Environment</dt>
            <dd>{environment.appEnvironment}</dd>
          </div>
          <div>
            <dt>Release</dt>
            <dd>{environment.releaseId}</dd>
          </div>
        </dl>
        <HealthBuildInfo />
      </section>
    </div>
  );
}
