import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { UnderDevelopmentCard } from "@shared/ui/UnderDevelopmentCard";
import type { PayrollView } from "./model";

export function PayrollUnderDevelopmentPage({
  locale,
}: {
  readonly locale: "ar" | "en";
  readonly scope?: CurrentScope;
  readonly session?: CurrentUserSession | null;
  readonly view?: PayrollView;
  readonly employeeId?: string | null;
  readonly runId?: string | null;
}) {
  const ar = locale === "ar";

  return (
    <section
      aria-labelledby="payroll-development-title"
      className="management-workspace"
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الموارد البشرية", "الرواتب"]
            : ["Home", "HR", "Payroll"]
        }
        title={ar ? "الرواتب" : "Payroll"}
      />
      <h1 id="payroll-development-title">{ar ? "الرواتب" : "Payroll"}</h1>
      <UnderDevelopmentCard locale={locale} testId="payroll-development-card" />
    </section>
  );
}

export default PayrollUnderDevelopmentPage;
