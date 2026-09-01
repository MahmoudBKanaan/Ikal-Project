import { useState } from "react";
import { useNavigate } from "react-router-dom";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import { Permission } from "@shared/permissions/permission-catalogue";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { accountingQueryKey, type Journal, type Period } from "./model";
import {
  loadAccounting,
  createAccount,
  createPeriod,
  createJournal,
  closePeriod,
  reopenPeriod,
  postJournal,
  reverseJournal,
  type AccountDraft,
  type PeriodDraft,
  type JournalDraft,
} from "./api";
import { AccountingPage, type AccountingView } from "./AccountingPage";
export function AccountingRuntimePage(p: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly view: AccountingView;
  readonly journalId: string | null;
}) {
  const navigate = useNavigate();
  const [revision, setRevision] = useState(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const allowed = sessionHasPermission(p.session, Permission.AccountingManage);
  const result = useBackendResource(
    JSON.stringify([
      accountingQueryKey(p.scope, p.locale, p.journalId),
      revision,
      allowed,
    ]),
    (signal) =>
      allowed
        ? loadAccounting(p.locale, p.journalId, signal)
        : Promise.reject(new Error("permission-limited")),
  );
  if (!allowed)
    return <p role="alert">Accounting management permission is required.</p>;
  if (result.kind !== "success")
    return (
      <p role={result.kind === "loading" ? "status" : "alert"}>
        {result.kind === "loading"
          ? "Loading accounting…"
          : "Accounting could not be loaded."}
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
    p.scope.legalEntity?.label ?? p.scope.company?.label ?? "Accounting scope";
  return (
    <AccountingPage
      locale={p.locale}
      view={p.view}
      workspace={result.value}
      legalEntityId={p.scope.legalEntity?.id ?? ""}
      busy={busy}
      error={error}
      onCreateAccount={(v: AccountDraft) =>
        void run(
          () => createAccount(p.locale, v),
          "/finance/accounting/accounts",
        )
      }
      onCreatePeriod={(v: PeriodDraft) =>
        void run(() => createPeriod(p.locale, v), "/finance/accounting/periods")
      }
      onCreateJournal={(v: JournalDraft) =>
        void run(
          () => createJournal(p.locale, v),
          "/finance/accounting/journals",
        )
      }
      onClose={(v: Period) =>
        void requestConfirmation({
          title: "Close accounting period",
          consequence:
            "Prevent every new posting in this period. Draft journals must be resolved first.",
          scope,
          execute: () => run(() => closePeriod(p.locale, v.id)),
        })
      }
      onReopen={(v: Period) =>
        void requestConfirmation({
          title: "Reopen accounting period",
          consequence:
            "Allow new postings in a previously closed period. A different approver and reason are required.",
          scope,
          reason: { required: true, minimumLength: 3 },
          execute: (reason) => run(() => reopenPeriod(p.locale, v.id, reason)),
        })
      }
      onPost={(v: Journal) =>
        void requestConfirmation({
          title: "Post journal",
          consequence:
            "Post a balanced entry. Posted lines are immutable and corrections require reversal.",
          scope,
          execute: () => run(() => postJournal(p.locale, v.id)),
        })
      }
      onReverse={(v: Journal) =>
        void requestConfirmation({
          title: "Reverse journal",
          consequence:
            "Create and post an equal opposite entry; the original remains immutable.",
          scope,
          reason: { required: true, minimumLength: 3 },
          execute: (reason) =>
            run(
              () => reverseJournal(p.locale, v.id, reason),
              "/finance/accounting/journals",
            ),
        })
      }
    />
  );
}
export default AccountingRuntimePage;
