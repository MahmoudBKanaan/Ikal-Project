import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useState } from "react";
import { navigateTo } from "@routes/navigation";
import { useBackendResource } from "@shared/api/use-backend-resource";
import {
  createHiringPost,
  createHiringQuestion,
  deleteHiringQuestion,
  loadHiringPost,
  loadHiringPostPreview,
  loadHiringQuestions,
  reorderHiringQuestions,
  transitionHiringPost,
  updateHiringQuestion,
  updateHiringPost,
} from "./api";
import { HiringPostEditorPage } from "./HiringPostEditorPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import type { HiringPostEditorState } from "./model";
import type { HiringPostInput } from "./validation";
import { parseUtcInstant } from "@shared/api/adapters/date-time";

export function HiringPostEditorRuntimePage(props: {
  readonly jobId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const creating = props.jobId === "new";
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, props.jobId, generation]),
    async (signal) => {
      const openAt = new Date();
      const closeAt = new Date(openAt.getTime() + 30 * 86_400_000);
      const job = creating
        ? {
            id: "new",
            companyId: props.scope.company?.id ?? "new",
            title: { en: "", ar: "" },
            description: { en: "", ar: "" },
            requirements: { en: "", ar: "" },
            jobType: "FULL_TIME" as const,
            status: "DRAFT" as const,
            publishedAt: null,
            closedAt: null,
            archivedAt: null,
            brandId: props.scope.brand?.id ?? null,
            departmentId: props.scope.department?.id ?? null,
            outletId: props.scope.outlet?.id ?? null,
            applicationsOpenAt: parseUtcInstant(openAt.toISOString()),
            applicationsCloseAt: parseUtcInstant(closeAt.toISOString()),
            version: 0,
            allowedActions: ["EDIT", "PREVIEW"] as const,
          }
        : await loadHiringPost(props.locale, props.jobId, signal);
      const questions = creating
        ? []
        : await loadHiringQuestions(props.locale, props.jobId, signal).catch(
            () => [],
          );
      const preview = creating
        ? null
        : await loadHiringPostPreview(props.locale, props.jobId, signal);
      return { job, questions, preview };
    },
  );
  const state: HiringPostEditorState =
    result.kind === "success"
      ? {
          kind: "success",
          job: result.value.job,
          canSave: sessionHasPermission(
            props.session,
            Permission.RecruitmentJobManage,
          ),
        }
      : result;
  const save = async (input: HiringPostInput) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      if (creating) {
        const created = await createHiringPost(props.locale, input);
        navigateTo(`/recruitment/jobs/${created.id}/edit`);
      } else {
        await updateHiringPost(props.locale, props.jobId, input);
        setGeneration((value) => value + 1);
      }
    } finally {
      setSubmitting(false);
    }
  };
  return (
    <HiringPostEditorPage
      {...props}
      onSave={save}
      onPublish={
        creating ||
        result.kind !== "success" ||
        !result.value.job.allowedActions.includes("PUBLISH")
          ? undefined
          : async () => {
              if (result.kind !== "success") return;
              await transitionHiringPost(
                props.locale,
                props.jobId,
                "publish",
                result.value.job.version,
              );
              setGeneration((value) => value + 1);
            }
      }
      onClose={
        creating ||
        result.kind !== "success" ||
        !result.value.job.allowedActions.includes("CLOSE")
          ? undefined
          : async () => {
              if (result.kind !== "success") return;
              await transitionHiringPost(
                props.locale,
                props.jobId,
                "close",
                result.value.job.version,
              );
              setGeneration((value) => value + 1);
            }
      }
      onArchive={
        creating ||
        result.kind !== "success" ||
        !result.value.job.allowedActions.includes("ARCHIVE")
          ? undefined
          : async () => {
              if (result.kind !== "success") return;
              await transitionHiringPost(
                props.locale,
                props.jobId,
                "archive",
                result.value.job.version,
              );
              setGeneration((value) => value + 1);
            }
      }
      onCreateQuestion={
        creating
          ? undefined
          : async (input) => {
              await createHiringQuestion(
                props.locale,
                props.jobId,
                input,
                result.kind === "success" ? result.value.questions.length : 0,
              );
              setGeneration((value) => value + 1);
            }
      }
      onUpdateQuestion={
        creating
          ? undefined
          : async (question) => {
              await updateHiringQuestion(props.locale, question);
              setGeneration((value) => value + 1);
            }
      }
      onReorderQuestions={
        creating
          ? undefined
          : async (ids) => {
              await reorderHiringQuestions(props.locale, props.jobId, ids);
              setGeneration((value) => value + 1);
            }
      }
      onDeleteQuestion={
        creating
          ? undefined
          : async (questionId, version) => {
              await deleteHiringQuestion(props.locale, questionId, version);
              setGeneration((value) => value + 1);
            }
      }
      questions={result.kind === "success" ? result.value.questions : []}
      preview={result.kind === "success" ? result.value.preview : null}
      state={submitting ? { kind: "submitting" } : state}
    />
  );
}

export default HiringPostEditorRuntimePage;
