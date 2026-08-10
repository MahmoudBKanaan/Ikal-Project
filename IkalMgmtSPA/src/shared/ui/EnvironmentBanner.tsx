import { environment } from "@shared/config/environment";

export function EnvironmentBanner() {
  if (environment.appEnvironment === "production") return null;

  return (
    <div
      aria-label={`Non-production environment: ${environment.appEnvironment}`}
      className="environment-banner"
      role="status"
    >
      <span>NON-PRODUCTION</span>
      <bdi>{environment.appEnvironment}</bdi>
      <span aria-hidden="true">·</span>
      <span>بيئة غير إنتاجية</span>
    </div>
  );
}
