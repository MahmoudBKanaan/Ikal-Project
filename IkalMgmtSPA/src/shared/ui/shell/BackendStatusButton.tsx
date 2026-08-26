import { useEffect, useState } from "react";

import { checkBackendReadiness } from "@shared/api/adapters/backend-readiness";
import { translate } from "@shared/localization/messages";

type BackendStatus = "checking" | "connected" | "unavailable";

const refreshIntervalMs = 10_000;

export function BackendStatusButton({
  locale,
}: {
  readonly locale: "ar" | "en";
}) {
  const [status, setStatus] = useState<BackendStatus>("checking");

  useEffect(() => {
    let active = true;

    const refreshStatus = async () => {
      const connected = await checkBackendReadiness();
      if (active) {
        setStatus(connected ? "connected" : "unavailable");
      }
    };

    void refreshStatus();
    const refreshTimer = globalThis.setInterval(() => {
      void refreshStatus();
    }, refreshIntervalMs);

    return () => {
      active = false;
      globalThis.clearInterval(refreshTimer);
    };
  }, []);

  const statusLabel = translate(locale, `app.backendStatus.${status}`);

  return (
    <span
      aria-label={statusLabel}
      aria-busy={status === "checking"}
      className="backend-status-button"
      data-backend-status={status}
      role="status"
      title={statusLabel}
    >
      <span>{translate(locale, "app.backendStatus.label")}</span>
      <span aria-hidden="true" className="backend-status-indicator" />
    </span>
  );
}
