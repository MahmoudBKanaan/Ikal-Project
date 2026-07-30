export type GlobalBannerKind = "maintenance" | "offline" | "session-expiry";

export function GlobalBanner({
  kind,
  message,
}: {
  readonly kind: GlobalBannerKind;
  readonly message: string;
}) {
  return (
    <div
      aria-live={kind === "session-expiry" ? "assertive" : "polite"}
      className="global-banner"
      role={kind === "session-expiry" ? "alert" : "status"}
    >
      {message}
    </div>
  );
}
