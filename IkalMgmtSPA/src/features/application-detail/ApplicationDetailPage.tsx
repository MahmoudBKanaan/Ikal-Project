import type { ReactNode } from "react";
import {
  requestConfirmation,
  requestTextInput,
} from "@shared/ui/confirmation-flow";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { authorizePiiReveal, presentPii } from "@shared/privacy/pii";
import { Permission } from "@shared/permissions/permission-catalogue";
import { PageMeta } from "@shared/ui/PageMeta";
import { FileStateIndicator } from "@shared/files/FileStateIndicator";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import { statusChangeConsequence } from "./operations";
import {
  allowedApplicationStatusTargets,
  applicationDetailAccess,
  applicationStatuses,
  communicationChannels,
  communicationDeliveryClaim,
  type ApplicantCommunication,
  type ApplicationDetailAccess,
  type ApplicationDetailState,
  type ApplicationInterview,
  type ApplicationNote,
  type ApplicationStatus,
  type CommunicationChannel,
} from "./model";

export function ApplicationDetailPage({
  locale,
  scope,
  session = null,
  applicationId,
  state = { kind: "disabled" },
  fileAdapterAvailable = false,
  onChangeStatus,
  onCreateNote,
  onCreateInterview,
  onUpdateInterview,
  onSendCommunication,
  onDownloadCv,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session?: CurrentUserSession | null;
  readonly applicationId: string;
  readonly state?: ApplicationDetailState;
  readonly fileAdapterAvailable?: boolean;
  readonly onChangeStatus?:
    ((status: ApplicationStatus) => Promise<void>) | undefined;
  readonly onCreateNote?:
    ((nameEn: string, nameAr: string) => Promise<void>) | undefined;
  readonly onCreateInterview?:
    ((scheduledAt: string, location: string) => Promise<void>) | undefined;
  readonly onUpdateInterview?:
    | ((
        interviewId: string,
        body: Readonly<{
          readonly scheduledAt: string;
          readonly location: string | null;
          readonly meetingUrl: string | null;
          readonly notes: string | null;
          readonly status: ApplicationInterview["status"];
        }>,
      ) => Promise<void>)
    | undefined;
  readonly onSendCommunication?:
    | ((body: {
        readonly channel: CommunicationChannel;
        readonly subjectEn: string;
        readonly subjectAr: string;
        readonly bodyEn: string;
        readonly bodyAr: string;
      }) => Promise<void>)
    | undefined;
  readonly onDownloadCv?: (() => Promise<void>) | undefined;
}) {
  const ar = locale === "ar";
  const piiGrant = authorizePiiReveal({
    session,
    permission: Permission.RecruitmentApplicationSensitiveRead,
    resourceId: applicationId,
    reason: "recruitment-application-detail",
  });
  const pii = (value: string, kind: "name" | "email" | "phone"): string =>
    presentPii({ value, kind, resourceId: applicationId, grant: piiGrant });
  void scope;
  return (
    <section
      aria-labelledby="application-detail-title"
      className="application-detail-page"
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "التوظيف", "الطلبات", "التفاصيل"]
            : ["Home", "Recruitment", "Applications", "Detail"]
        }
        title={ar ? "تفاصيل طلب التوظيف" : "Application detail"}
      />
      <h1 id="application-detail-title">
        {ar ? "تفاصيل طلب التوظيف" : "Application detail"}
      </h1>
      <bdi className="application-detail-id">{applicationId}</bdi>
      <div className="application-detail-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="application-detail-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          {state.kind === "success" ? (
            <SuccessBody
              ar={ar}
              locale={locale}
              pii={pii}
              state={state}
              fileAdapterAvailable={fileAdapterAvailable}
              onChangeStatus={onChangeStatus}
              onCreateNote={onCreateNote}
              onCreateInterview={onCreateInterview}
              onUpdateInterview={onUpdateInterview}
              onSendCommunication={onSendCommunication}
              onDownloadCv={onDownloadCv}
            />
          ) : state.kind === "disabled" ? (
            <p>
              {ar
                ? "لا يتم تحميل بيانات المتقدم حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "Applicant detail is not loaded until the session contract and module activation are complete."}
            </p>
          ) : null}
        </section>
      </div>
    </section>
  );
}

function SuccessBody({
  ar,
  locale,
  pii,
  state,
  fileAdapterAvailable,
  onChangeStatus,
  onCreateNote,
  onCreateInterview,
  onUpdateInterview,
  onSendCommunication,
  onDownloadCv,
}: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly pii: (value: string, kind: "name" | "email" | "phone") => string;
  readonly state: Extract<ApplicationDetailState, { kind: "success" }>;
  readonly fileAdapterAvailable: boolean;
  readonly onChangeStatus?:
    ((status: ApplicationStatus) => Promise<void>) | undefined;
  readonly onCreateNote?:
    ((nameEn: string, nameAr: string) => Promise<void>) | undefined;
  readonly onCreateInterview?:
    ((scheduledAt: string, location: string) => Promise<void>) | undefined;
  readonly onUpdateInterview?:
    | ((
        interviewId: string,
        body: Readonly<{
          readonly scheduledAt: string;
          readonly location: string | null;
          readonly meetingUrl: string | null;
          readonly notes: string | null;
          readonly status: ApplicationInterview["status"];
        }>,
      ) => Promise<void>)
    | undefined;
  readonly onSendCommunication?:
    | ((body: {
        readonly channel: CommunicationChannel;
        readonly subjectEn: string;
        readonly subjectAr: string;
        readonly bodyEn: string;
        readonly bodyAr: string;
      }) => Promise<void>)
    | undefined;
  readonly onDownloadCv?: (() => Promise<void>) | undefined;
}) {
  const access = resolveAccess(state);
  const notes = (state.notes ?? []) as readonly ApplicationNote[];
  const interviews = (state.interviews ??
    []) as readonly ApplicationInterview[];
  const nextStatuses = allowedApplicationStatusTargets(
    state.application.status,
  );
  return (
    <>
      <DetailSection
        id="identity"
        title={ar ? "الهوية" : "Identity"}
        allowed={access.mayReadIdentity}
        limited={
          ar
            ? "يتطلب قراءة حساسة للهوية"
            : "Identity requires sensitive application read"
        }
        ar={ar}
      >
        <dl className="application-detail-fields">
          <div>
            <dt>{ar ? "اسم المتقدم" : "Applicant"}</dt>
            <dd>{pii(state.application.applicantName, "name")}</dd>
          </div>
          <div>
            <dt>{ar ? "البريد الإلكتروني" : "Email"}</dt>
            <dd>
              <bdi>{pii(state.application.applicantEmail, "email")}</bdi>
            </dd>
          </div>
          <div>
            <dt>{ar ? "الهاتف" : "Phone"}</dt>
            <dd>
              <bdi>{pii(state.application.applicantPhone, "phone")}</bdi>
            </dd>
          </div>
        </dl>
      </DetailSection>
      <DetailSection
        id="answers"
        title={ar ? "الإجابات" : "Answers"}
        allowed={access.mayReadAnswers}
        limited={
          ar
            ? "يتطلب قراءة حساسة لإجابات المتقدم"
            : "Answers require sensitive application read"
        }
        ar={ar}
      >
        <p>
          {ar
            ? "عقد الطلب الحالي لا يُسقط إجابات أسئلة الوظيفة. يظهر خطاب التقديم فقط."
            : "The current generated application contract does not project job-question answers. Only the cover letter is shown."}
        </p>
        <section aria-labelledby="cover-letter-title">
          <h4 id="cover-letter-title">
            {ar ? "خطاب التقديم" : "Cover letter"}
          </h4>
          {state.application.coverLetter ? (
            <p>{state.application.coverLetter}</p>
          ) : (
            <p>{ar ? "لا يوجد خطاب تقديم" : "No cover letter"}</p>
          )}
        </section>
      </DetailSection>
      <DetailSection
        id="cv"
        title={ar ? "السيرة الذاتية" : "CV"}
        allowed={access.mayReadCv && fileAdapterAvailable}
        limited={
          ar
            ? "تنزيل السيرة يتطلب قراءة حساسة وصلاحية تنزيل الملف"
            : "CV requires sensitive read and a file download permission"
        }
        ar={ar}
      >
        {state.application.cvFileId ? (
          <>
            {state.cvScan ? (
              <FileStateIndicator state={state.cvScan.displayState} />
            ) : null}
            <button
              disabled={!state.canDownloadCv}
              onClick={() => {
                void onDownloadCv?.();
              }}
              type="button"
            >
              {ar ? "طلب تنزيل آمن" : "Request secure download"}
            </button>
            <p>
              {ar
                ? "كل نقرة تطلب منحة موقعة جديدة ويُسجل التنزيل على الخادم."
                : "Each click requests a fresh signed grant. The backend records the download audit."}
            </p>
          </>
        ) : (
          <p>{ar ? "لا توجد سيرة ذاتية" : "No CV on file"}</p>
        )}
      </DetailSection>
      <DetailSection
        id="notes"
        title={ar ? "الملاحظات الداخلية" : "Internal notes"}
        allowed={
          access.mayReadNotes && state.notesState?.kind !== "permission-limited"
        }
        limited={ar ? "قراءة الملاحظات غير متاحة" : "Notes are not available"}
        ar={ar}
      >
        {state.relatedLoading ? (
          <p>{ar ? "جارٍ تحميل الملاحظات" : "Loading notes"}</p>
        ) : notes.length === 0 ? (
          <p>{ar ? "لا توجد ملاحظات" : "No notes"}</p>
        ) : (
          <ul>
            {notes.map((note, index) => (
              <li key={noteKey(note, index)}>
                <strong>
                  {ar
                    ? noteLabel(note, "nameAr", "nameEn")
                    : noteLabel(note, "nameEn", "nameAr")}
                </strong>
                {noteField(note, "notes") ? (
                  <p>
                    <bdi>{noteField(note, "notes")}</bdi>
                  </p>
                ) : null}
              </li>
            ))}
          </ul>
        )}
        {access.mayWriteNotes && onCreateNote ? (
          <form
            onSubmit={(event) => {
              event.preventDefault();
              const data = new FormData(event.currentTarget);
              const text = formText(data, "note").trim();
              if (text === "") return;
              void onCreateNote(text, text);
              event.currentTarget.reset();
            }}
          >
            <label>
              {ar ? "ملاحظة جديدة" : "New note"}
              <textarea name="note" required />
            </label>
            <button type="submit">{ar ? "إضافة ملاحظة" : "Add note"}</button>
          </form>
        ) : null}
      </DetailSection>
      <DetailSection
        id="interviews"
        title={ar ? "المقابلات" : "Interviews"}
        allowed={
          access.mayReadInterviews &&
          state.interviewsState?.kind !== "permission-limited"
        }
        limited={
          ar
            ? "إدارة المقابلات تتطلب صلاحية إدارة الطلب"
            : "Interviews require application manage"
        }
        ar={ar}
      >
        {interviews.length === 0 ? (
          <p>{ar ? "لا توجد مقابلات" : "No interviews scheduled"}</p>
        ) : (
          <ul>
            {interviews.map((interview, index) => (
              <li key={interviewKey(interview, index)}>
                {interviewField(interview, "scheduledAt")}
                {interviewField(interview, "location")
                  ? ` — ${interviewField(interview, "location")}`
                  : ""}
                {interviewField(interview, "status")
                  ? ` (${operationalValueLabel(interviewField(interview, "status"), ar)})`
                  : ""}
                {access.mayUpdateInterview &&
                onUpdateInterview &&
                interviewField(interview, "status") === "SCHEDULED" ? (
                  <button
                    onClick={() => {
                      void updateInterviewLocation(
                        ar,
                        interview,
                        onUpdateInterview,
                      );
                    }}
                    type="button"
                  >
                    {ar ? "تعديل" : "Edit"}
                  </button>
                ) : null}
              </li>
            ))}
          </ul>
        )}
        {access.mayScheduleInterview && onCreateInterview ? (
          <form
            onSubmit={(event) => {
              event.preventDefault();
              const data = new FormData(event.currentTarget);
              const when = formText(data, "when").trim();
              const location = formText(data, "location").trim();
              const scheduledAt = new Date(when);
              if (location === "" || Number.isNaN(scheduledAt.valueOf()))
                return;
              void confirmAndCreateInterview(
                ar,
                scheduledAt.toISOString(),
                location,
                onCreateInterview,
              );
              event.currentTarget.reset();
            }}
          >
            <label>
              {ar ? "موعد المقابلة" : "Interview time"}
              <input name="when" type="datetime-local" required />
            </label>
            <label>
              {ar ? "الموقع" : "Location"}
              <input name="location" required />
            </label>
            <button type="submit">
              {ar ? "جدولة مقابلة" : "Schedule interview"}
            </button>
          </form>
        ) : null}
      </DetailSection>
      <DetailSection
        id="timeline"
        title={ar ? "الجدول الزمني" : "Timeline"}
        allowed={access.mayReadTimeline}
        limited={ar ? "الجدول الزمني غير متاح" : "Timeline is not available"}
        ar={ar}
      >
        <ol className="application-detail-timeline">
          <li>
            <time dateTime={state.application.submittedAt}>
              {formatRiyadhInstant(state.application.submittedAt, locale)}
            </time>
            {ar ? " — قُدّم الطلب" : " — submitted"}
          </li>
          <li>
            <bdi>{operationalValueLabel(state.application.status, ar)}</bdi>
            {ar ? " — الحالة الحالية من الخادم" : " — current server status"}
          </li>
          {state.lastStatusChange ? (
            <li>
              <time dateTime={state.lastStatusChange.changedAt}>
                {formatRiyadhInstant(state.lastStatusChange.changedAt, locale)}
              </time>
              {` — ${operationalValueLabel(state.lastStatusChange.status, ar)}`}
            </li>
          ) : null}
        </ol>
        <p>
          {ar
            ? "لا يُشتق تاريخ الحالات من الحالة الحالية. يظهر فقط ما يعيده الخادم."
            : "History is not inferred from the current status. Only backend-owned points are shown."}
        </p>
        <label>
          {ar ? "تغيير الحالة" : "Change status"}
          <select
            defaultValue={state.application.status}
            disabled={!state.canChangeStatus || onChangeStatus === undefined}
            onChange={(event) => {
              const status = applicationStatuses.find(
                (candidate) => candidate === event.currentTarget.value,
              );
              if (
                status === undefined ||
                status === state.application.status ||
                onChangeStatus === undefined
              ) {
                return;
              }
              void confirmStatusChange(ar, status, onChangeStatus);
            }}
          >
            <option value={state.application.status}>
              {operationalValueLabel(state.application.status, ar)}
            </option>
            {nextStatuses.map((status) => (
              <option key={status} value={status}>
                {operationalValueLabel(status, ar)}
              </option>
            ))}
          </select>
        </label>
      </DetailSection>
      <DetailSection
        id="communication"
        title={ar ? "مراسلة المتقدم" : "Applicant communication"}
        allowed={access.mayCommunicate}
        limited={
          ar
            ? "المراسلة تتطلب صلاحية إدارة الطلب"
            : "Communication requires application manage"
        }
        ar={ar}
      >
        {state.lastCommunication ? (
          <CommunicationReceipt
            ar={ar}
            communication={state.lastCommunication}
          />
        ) : (
          <p>
            {ar
              ? "لا يوفّر العقد قائمة رسائل. يظهر فقط إيصال الإرسال الأخير من الخادم."
              : "The generated contract has no message list. Only the latest server send receipt is shown."}
          </p>
        )}
        {onSendCommunication ? (
          <form
            onSubmit={(event) => {
              event.preventDefault();
              const data = new FormData(event.currentTarget);
              const subject = formText(data, "subject").trim();
              const body = formText(data, "body").trim();
              const channel = communicationChannels.find(
                (item) => item === formText(data, "channel"),
              );
              if (subject === "" || body === "" || channel === undefined)
                return;
              void confirmAndSend(
                ar,
                channel,
                subject,
                body,
                onSendCommunication,
              );
              event.currentTarget.reset();
            }}
          >
            <label>
              {ar ? "القناة" : "Channel"}
              <select name="channel">
                {communicationChannels.map((channel) => (
                  <option key={channel} value={channel}>
                    {operationalValueLabel(channel, ar)}
                  </option>
                ))}
              </select>
            </label>
            <label>
              {ar ? "الموضوع" : "Subject"}
              <input name="subject" required />
            </label>
            <label>
              {ar ? "الرسالة" : "Message"}
              <textarea name="body" required />
            </label>
            <button type="submit">{ar ? "إرسال" : "Send"}</button>
          </form>
        ) : null}
      </DetailSection>
    </>
  );
}

function DetailSection({
  id,
  title,
  allowed,
  limited,
  ar,
  children,
}: {
  readonly id: string;
  readonly title: string;
  readonly allowed: boolean;
  readonly limited: string;
  readonly ar: boolean;
  readonly children: ReactNode;
}) {
  return (
    <section
      aria-labelledby={`${id}-title`}
      className="application-detail-section-card"
      data-section={id}
      data-section-allowed={allowed ? "true" : "false"}
    >
      <header className="application-detail-section-card__header">
        <span
          aria-hidden="true"
          className="application-detail-section-card__icon"
        >
          <svg viewBox="0 0 24 24">
            <path d={sectionIconPath(id)} />
          </svg>
        </span>
        <h3 id={`${id}-title`}>{title}</h3>
      </header>
      {allowed ? (
        children
      ) : (
        <p>{limited || (ar ? "غير متاح" : "Unavailable")}</p>
      )}
    </section>
  );
}

function sectionIconPath(id: string): string {
  switch (id) {
    case "identity":
      return "M4 5h16v14H4V5Zm3 9h5m-5 2h8m1-7a2 2 0 1 1-4 0 2 2 0 0 1 4 0Z";
    case "answers":
      return "M5 4h14v16H5V4Zm4 5a3 3 0 1 1 4.8 2.4c-1.2.9-1.8 1.4-1.8 2.6m0 2.5h.01";
    case "cv":
      return "M6 2h8l4 4v16H6V2Zm8 0v5h5M9 12h6m-6 4h6";
    case "notes":
      return "M5 3h14v18H5V3Zm4 5h6m-6 4h6m-6 4h4";
    case "interviews":
      return "M4 6h16v14H4V6Zm4-3v6m8-6v6M4 10h16m-12 4h3m2 0h3";
    case "timeline":
      return "M12 4a8 8 0 1 1-8 8 8 8 0 0 1 8-8Zm0 4v5l3 2";
    case "communication":
      return "M3 5h18v14H3V5Zm1 1 8 7 8-7";
    default:
      return "M5 5h14v14H5V5Z";
  }
}

function CommunicationReceipt({
  ar,
  communication,
}: {
  readonly ar: boolean;
  readonly communication: ApplicantCommunication;
}) {
  const claim = communicationDeliveryClaim(communication.status);
  return (
    <p data-communication-status={communication.status} data-delivery={claim}>
      {claim === "queued-not-delivered"
        ? ar
          ? "أُدرجت الرسالة في قائمة الانتظار. التسليم ملك للخادم ولم يُؤكد."
          : "Message queued. Delivery is backend-owned and is not confirmed."
        : claim === "sent-by-backend"
          ? ar
            ? "الخادم سجّل الرسالة كمرسلة."
            : "The backend recorded the message as sent."
          : ar
            ? "فشل الإرسال على الخادم."
            : "Backend send failed."}
    </p>
  );
}

function resolveAccess(
  state: Extract<ApplicationDetailState, { kind: "success" }>,
): ApplicationDetailAccess {
  if (state.access) return state.access;
  const inferred = applicationDetailAccess(new Set());
  return Object.freeze({
    ...inferred,
    mayRead: true,
    mayReadSensitive: true,
    mayReadIdentity: true,
    mayReadAnswers: true,
    mayReadCv: true,
    mayChangeStatus: state.canChangeStatus,
    mayRequestCvDownload: state.canDownloadCv,
    mayReadNotes: true,
    mayWriteNotes: true,
    mayReadInterviews: true,
    mayScheduleInterview: true,
    mayUpdateInterview: true,
    mayCommunicate: true,
    mayReadTimeline: true,
  });
}

async function confirmStatusChange(
  ar: boolean,
  status: ApplicationStatus,
  onChangeStatus: (status: ApplicationStatus) => Promise<void>,
) {
  if (
    await requestConfirmation({
      title: ar ? "تأكيد تغيير الحالة؟" : "Confirm status change?",
      consequence: statusChangeConsequence(status, ar),
    })
  ) {
    await onChangeStatus(status);
  }
}

async function confirmAndCreateInterview(
  ar: boolean,
  scheduledAt: string,
  location: string,
  onCreateInterview: (scheduledAt: string, location: string) => Promise<void>,
) {
  if (
    await requestConfirmation({
      title: ar ? "تأكيد جدولة المقابلة؟" : "Confirm interview scheduling?",
      consequence: ar
        ? "سيحاول الخادم إشعار المتقدم. التسليم غير مؤكد من هذه الشاشة."
        : "The backend will attempt to notify the applicant. Delivery is not confirmed here.",
    })
  ) {
    await onCreateInterview(scheduledAt, location);
  }
}

async function updateInterviewLocation(
  ar: boolean,
  interview: ApplicationInterview | Record<string, unknown>,
  onUpdateInterview: (
    interviewId: string,
    body: Readonly<{
      readonly scheduledAt: string;
      readonly location: string | null;
      readonly meetingUrl: string | null;
      readonly notes: string | null;
      readonly status: ApplicationInterview["status"];
    }>,
  ) => Promise<void>,
) {
  const location = await requestTextInput(
    ar ? "الموقع الجديد" : "New location",
    interviewField(interview, "location"),
  );
  if (location === null || location.trim() === "") return;
  await onUpdateInterview(interviewField(interview, "id"), {
    scheduledAt: interviewField(interview, "scheduledAt"),
    location: location.trim(),
    meetingUrl: optionalInterviewField(interview, "meetingUrl"),
    notes: optionalInterviewField(interview, "notes"),
    status: "SCHEDULED",
  });
}

async function confirmAndSend(
  ar: boolean,
  channel: CommunicationChannel,
  subject: string,
  body: string,
  onSendCommunication: (body: {
    readonly channel: CommunicationChannel;
    readonly subjectEn: string;
    readonly subjectAr: string;
    readonly bodyEn: string;
    readonly bodyAr: string;
  }) => Promise<void>,
) {
  if (
    await requestConfirmation({
      title: ar ? "تأكيد إرسال الرسالة؟" : "Confirm applicant message?",
      consequence: ar
        ? "ستُدرج الرسالة للمتقدم. التسليم ملك للخادم ولا يُؤكد هنا."
        : "The message will be queued for the applicant. Delivery is backend-owned and is not confirmed here.",
    })
  ) {
    await onSendCommunication({
      channel,
      subjectEn: subject,
      subjectAr: subject,
      bodyEn: body,
      bodyAr: body,
    });
  }
}

function message(kind: ApplicationDetailState["kind"], ar: boolean) {
  const messages = {
    loading: ["جارٍ تحميل الطلب", "Loading application"],
    empty: ["لا توجد بيانات", "No application detail"],
    "filtered-empty": ["لا توجد نتيجة مطابقة", "No matching application"],
    "permission-limited": [
      "الوصول غير متاح",
      "Application access is unavailable",
    ],
    validation: ["تعذر التحقق من الطلب", "Application validation failed"],
    conflict: ["تغير الطلب على الخادم", "Application changed on the server"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة التوظيف غير متاحة",
      "Recruitment service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["تفاصيل الطلب غير متاحة", "Application Detail is unavailable"],
    submitting: ["جارٍ تحديث الطلب", "Updating application"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["بيانات المتقدم", "Applicant information"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: ApplicationDetailState["kind"]) {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}

export default ApplicationDetailPage;

function noteKey(
  note: ApplicationNote | Record<string, unknown>,
  index: number,
) {
  return display(field(note, "id"), String(index));
}

function noteLabel(
  note: ApplicationNote | Record<string, unknown>,
  primary: "nameAr" | "nameEn",
  fallback: "nameAr" | "nameEn",
) {
  return display(field(note, primary), display(field(note, fallback)));
}

function noteField(
  note: ApplicationNote | Record<string, unknown>,
  key: string,
) {
  return display(field(note, key));
}

function interviewKey(
  interview: ApplicationInterview | Record<string, unknown>,
  index: number,
) {
  return display(field(interview, "id"), String(index));
}

function interviewField(
  interview: ApplicationInterview | Record<string, unknown>,
  key: string,
) {
  return display(field(interview, key));
}

function optionalInterviewField(
  interview: ApplicationInterview | Record<string, unknown>,
  key: string,
): string | null {
  const value = field(interview, key);
  return typeof value === "string" && value.trim() !== "" ? value : null;
}

function field(
  record: ApplicationNote | ApplicationInterview | Record<string, unknown>,
  key: string,
): unknown {
  return (record as Record<string, unknown>)[key];
}

function display(value: unknown, fallback = ""): string {
  return typeof value === "string" || typeof value === "number"
    ? String(value)
    : fallback;
}

function formText(data: FormData, key: string): string {
  const value = data.get(key);
  return typeof value === "string" ? value : "";
}
