import { useState } from "react";
import { useNavigate } from "react-router-dom";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { loadUsers } from "@features/users/api";
import {
  createTemplate,
  loadAttempts,
  loadHistory,
  loadTemplate,
  loadTemplates,
  previewTemplate,
  retryNotification,
  sendNotification,
  updateTemplate,
  type SendDraft,
  type TemplateDraft,
} from "./api";
import {
  notificationQueryKey,
  type DeliveryAttempt,
  type NotificationDispatch,
  type Preview,
} from "./model";
import { NotificationsPage, type NotificationsView } from "./NotificationsPage";

export function NotificationsRuntimePage(p: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly view: NotificationsView;
  readonly templateId: string | null;
}) {
  const navigate = useNavigate();
  const [revision, setRevision] = useState(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [preview, setPreview] = useState<Preview | null>(null);
  const [attempts, setAttempts] = useState<readonly DeliveryAttempt[]>([]);
  const mayTemplates = sessionHasPermission(
    p.session,
    Permission.NotificationTemplateManage,
  );
  const maySend = sessionHasPermission(p.session, Permission.NotificationSend);
  const mayReadUsers = sessionHasPermission(
    p.session,
    Permission.SecurityUserRead,
  );
  const allowed = mayTemplates || maySend;
  const result = useBackendResource(
    JSON.stringify([
      notificationQueryKey(p.scope, p.locale, p.templateId),
      revision,
      allowed,
      mayReadUsers,
    ]),
    async (signal) => {
      if (!allowed) throw new Error("permission-limited");
      const [templates, history, selected, users] = await Promise.all([
        loadTemplates(p.locale, signal),
        loadHistory(p.locale, signal),
        p.templateId ? loadTemplate(p.locale, p.templateId, signal) : null,
        mayReadUsers ? loadUsers(p.locale, signal) : Promise.resolve([]),
      ]);
      return Object.freeze({ templates, history, selected, users });
    },
  );
  if (!allowed)
    return (
      <p role="alert">
        {p.locale === "ar"
          ? "يلزم إذن إدارة القوالب أو إرسال الإشعارات."
          : "Template-management or notification-send permission is required."}
      </p>
    );
  if (result.kind !== "success")
    return (
      <p role={result.kind === "loading" ? "status" : "alert"}>
        {result.kind === "loading"
          ? p.locale === "ar"
            ? "جارٍ تحميل الإشعارات…"
            : "Loading notifications…"
          : p.locale === "ar"
            ? "تعذر تحميل الإشعارات."
            : "Notifications could not be loaded."}
      </p>
    );
  const run = async <T,>(action: () => Promise<T>, to?: string) => {
    if (busy) return;
    setBusy(true);
    setError(null);
    try {
      await action();
      setRevision((v) => v + 1);
      if (to) void navigate(to);
    } catch {
      setError(
        p.locale === "ar"
          ? "تعذر تنفيذ العملية. احتُفظت المدخلات."
          : "The operation failed. Your input has been preserved.",
      );
    } finally {
      setBusy(false);
    }
  };
  const scope =
    p.scope.company?.label ??
    (p.locale === "ar" ? "نطاق الشركة" : "Company scope");
  return (
    <NotificationsPage
      locale={p.locale}
      view={p.view}
      templates={result.value.templates}
      selected={result.value.selected}
      history={result.value.history}
      attempts={attempts}
      users={result.value.users}
      busy={busy}
      error={error}
      preview={preview}
      onSave={(value: TemplateDraft) =>
        void run(
          () =>
            p.templateId
              ? updateTemplate(p.locale, p.templateId, value)
              : createTemplate(p.locale, value),
          p.templateId
            ? `/notifications/templates/${p.templateId}`
            : "/notifications/templates",
        )
      }
      onPreview={(locale, variables) => {
        const templateId = p.templateId;
        if (templateId)
          void run(async () => {
            setPreview(
              await previewTemplate(p.locale, templateId, locale, variables),
            );
          });
      }}
      onSend={(value: SendDraft) =>
        void requestConfirmation({
          title: p.locale === "ar" ? "إرسال الإشعار" : "Send notification",
          consequence:
            p.locale === "ar"
              ? "سيتم إنشاء إشعار وتسجيل محاولة تسليم عبر القناة المحددة."
              : "A notification and an audited delivery attempt will be created for the selected channel.",
          scope,
          execute: () =>
            run(
              () => sendNotification(p.locale, value),
              "/notifications/history",
            ),
        })
      }
      onRetry={(value: NotificationDispatch) =>
        void requestConfirmation({
          title: p.locale === "ar" ? "إعادة محاولة التسليم" : "Retry delivery",
          consequence:
            p.locale === "ar"
              ? "ستُضاف محاولة جديدة؛ ولن تُحذف المحاولة الفاشلة."
              : "A new attempt will be appended; the failed attempt remains in history.",
          scope,
          execute: () => run(() => retryNotification(p.locale, value.id)),
        })
      }
      onInspect={(value) =>
        void run(async () => {
          setAttempts(await loadAttempts(p.locale, value.id));
        })
      }
    />
  );
}
export default NotificationsRuntimePage;
