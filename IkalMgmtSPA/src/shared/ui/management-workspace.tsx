import { useId, type ReactNode, type SyntheticEvent } from "react";
import { useFocusLayer } from "./use-focus-layer";

export type ManagementStateKind =
  | "loading"
  | "empty"
  | "filtered-empty"
  | "permission-limited"
  | "validation"
  | "conflict"
  | "rate-limited"
  | "integration-error"
  | "offline"
  | "disabled"
  | "submitting"
  | "not-found"
  | "success";

function managementStateMessage(
  kind: ManagementStateKind,
  locale: "ar" | "en",
  labels: Readonly<{ empty: string; success: string }>,
): string {
  const ar = locale === "ar";
  switch (kind) {
    case "loading":
      return ar ? "جارٍ التحميل" : "Loading";
    case "empty":
      return labels.empty;
    case "filtered-empty":
      return ar ? "لا توجد نتائج مطابقة" : "No matching results";
    case "permission-limited":
      return ar ? "الوصول غير متاح" : "Access is unavailable";
    case "validation":
      return ar ? "تعذر التحقق من البيانات" : "Validation failed";
    case "conflict":
      return ar ? "تغير السجل على الخادم" : "The record changed on the server";
    case "rate-limited":
      return ar ? "طلبات كثيرة جدًا" : "Too many requests";
    case "integration-error":
      return ar ? "الخدمة غير متاحة" : "The service is unavailable";
    case "offline":
      return ar ? "أنت غير متصل بالإنترنت" : "You are offline";
    case "disabled":
      return ar ? "هذه الوحدة غير متاحة" : "This module is unavailable";
    case "submitting":
      return ar ? "جارٍ الحفظ" : "Saving";
    case "not-found":
      return ar ? "السجل غير متاح" : "Record unavailable";
    case "success":
      return labels.success;
  }
}

export function ManagementStateBanner({
  kind,
  locale,
  labels,
}: {
  readonly kind: ManagementStateKind;
  readonly locale: "ar" | "en";
  readonly labels: Readonly<{ empty: string; success: string }>;
}) {
  const error =
    kind !== "loading" &&
    kind !== "empty" &&
    kind !== "filtered-empty" &&
    kind !== "success" &&
    kind !== "submitting" &&
    kind !== "disabled";
  return (
    <section
      aria-busy={kind === "loading" || kind === "submitting"}
      role={error ? "alert" : "status"}
    >
      <h2>{managementStateMessage(kind, locale, labels)}</h2>
    </section>
  );
}

export function LifecycleConfirmDialog({
  locale,
  title,
  consequence,
  requireReason = false,
  onCancel,
  onConfirm,
}: {
  readonly locale: "ar" | "en";
  readonly title: string;
  readonly consequence: string;
  readonly requireReason?: boolean;
  readonly onCancel: () => void;
  readonly onConfirm: (reason: string) => void;
}) {
  const titleId = useId();
  const reasonId = useId();
  const dialogRef = useFocusLayer<HTMLDialogElement>(onCancel);
  const ar = locale === "ar";
  return (
    <dialog aria-labelledby={titleId} aria-modal="true" open ref={dialogRef}>
      <form
        onSubmit={(event) => {
          event.preventDefault();
          const rawReason = new FormData(event.currentTarget).get("reason");
          const reason = typeof rawReason === "string" ? rawReason.trim() : "";
          if (requireReason && reason.length === 0) return;
          onConfirm(reason);
        }}
      >
        <h2 id={titleId}>{title}</h2>
        <p>{consequence}</p>
        {requireReason ? (
          <label htmlFor={reasonId}>
            {ar ? "السبب" : "Reason"}
            <textarea id={reasonId} name="reason" required rows={3} />
          </label>
        ) : null}
        <div>
          <button onClick={onCancel} type="button">
            {ar ? "إلغاء" : "Cancel"}
          </button>
          <button type="submit">{ar ? "تأكيد" : "Confirm"}</button>
        </div>
      </form>
    </dialog>
  );
}

export function ManagementFormDialog({
  locale,
  title,
  children,
  submitting = false,
  onCancel,
  onSubmit,
}: {
  readonly locale: "ar" | "en";
  readonly title: string;
  readonly children: ReactNode;
  readonly submitting?: boolean;
  readonly onCancel: () => void;
  readonly onSubmit: (data: FormData) => void;
}) {
  const titleId = useId();
  const dialogRef = useFocusLayer<HTMLDialogElement>(onCancel);
  const ar = locale === "ar";
  const handleSubmit = (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    onSubmit(new FormData(event.currentTarget));
  };
  return (
    <dialog aria-labelledby={titleId} aria-modal="true" open ref={dialogRef}>
      <form onSubmit={handleSubmit}>
        <h2 id={titleId}>{title}</h2>
        {children}
        <div>
          <button onClick={onCancel} type="button">
            {ar ? "إلغاء" : "Cancel"}
          </button>
          <button disabled={submitting} type="submit">
            {ar ? "حفظ" : "Save"}
          </button>
        </div>
      </form>
    </dialog>
  );
}
