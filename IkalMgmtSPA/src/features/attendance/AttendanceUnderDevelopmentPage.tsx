import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { UnderDevelopmentCard } from "@shared/ui/UnderDevelopmentCard";
import type { AttendanceView } from "./AttendancePage";

export function AttendanceUnderDevelopmentPage({
  locale,
}: {
  readonly locale: "ar" | "en";
  readonly scope?: CurrentScope;
  readonly session?: CurrentUserSession | null;
  readonly view?: AttendanceView;
  readonly shiftId?: string | null;
  readonly recordId?: string | null;
  readonly correctionId?: string | null;
}) {
  const ar = locale === "ar";

  return (
    <section
      aria-labelledby="attendance-development-title"
      className="management-workspace"
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الموارد البشرية", "الحضور"]
            : ["Home", "HR", "Attendance"]
        }
        title={ar ? "الحضور" : "Attendance"}
      />
      <h1 id="attendance-development-title">
        {ar ? "الحضور والورديات" : "Attendance and shifts"}
      </h1>
      <UnderDevelopmentCard
        locale={locale}
        testId="attendance-development-card"
      />
    </section>
  );
}

export default AttendanceUnderDevelopmentPage;
