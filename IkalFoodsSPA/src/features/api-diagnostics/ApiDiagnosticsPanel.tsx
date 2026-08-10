import {
  clearApiDiagnostics,
  getApiDiagnosticsSnapshot,
  subscribeToApiDiagnostics,
} from '@shared/api/diagnostics';
import { resolveCaptchaSession } from '@shared/security/captcha-mode';
import { useMemo, useState, useSyncExternalStore } from 'react';

/**
 * Local-only diagnostics (L-017): operation names, phases, HTTP status, request IDs, duration.
 * Never displays URLs, headers, bodies, tokens, CAPTCHA secrets, signed URLs, or PII.
 * R-008: when CAPTCHA runs in local dev-not-required mode, show a visible marker (no token).
 */
export function ApiDiagnosticsPanel() {
  const [open, setOpen] = useState(false);
  const entries = useSyncExternalStore(
    subscribeToApiDiagnostics,
    getApiDiagnosticsSnapshot,
    getApiDiagnosticsSnapshot,
  );
  const captchaSession = useMemo(() => resolveCaptchaSession(), []);

  return (
    <aside
      aria-label="Local API diagnostics"
      className="api-diagnostics"
      data-testid="api-diagnostics"
    >
      <button
        aria-expanded={open}
        className="m3-button--tonal"
        onClick={() => {
          setOpen((value) => !value);
        }}
        type="button"
      >
        API diagnostics ({entries.length})
      </button>
      {open ? (
        <div className="api-diagnostics__panel m3-surface" data-surface="menu">
          <p>
            Development metadata only. Safe fields: operation name, phase, status, request ID,
            duration. Request bodies, URLs, headers, tokens, CAPTCHA secrets, signed uploads, and PII
            are excluded.
          </p>
          {captchaSession.isDevMode ? (
            <p
              className="api-diagnostics__captcha-dev type-label-large"
              data-testid="diagnostics-captcha-dev-mode"
              role="status"
            >
              {captchaSession.diagnosticLabel}
            </p>
          ) : null}
          <button
            className="m3-button--text"
            disabled={entries.length === 0}
            onClick={clearApiDiagnostics}
            type="button"
          >
            Clear
          </button>
          {entries.length === 0 ? (
            <p>No operations recorded yet.</p>
          ) : (
            <ol>
              {entries.map((entry) => (
                <li key={entry.id}>
                  <bdi>{entry.operationName}</bdi> · {entry.phase}
                  {entry.status !== undefined ? ` · ${String(entry.status)}` : ''}
                  {entry.durationMs !== undefined ? ` · ${String(entry.durationMs)}ms` : ''}
                  {entry.requestId ? (
                    <>
                      {' · '}
                      <bdi>{entry.requestId}</bdi>
                    </>
                  ) : null}
                </li>
              ))}
            </ol>
          )}
        </div>
      ) : null}
    </aside>
  );
}
