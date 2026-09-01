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
import type { HiringPostEditorState, JobQuestionViewModel } from "./model";
import type { HiringPostInput } from "./validation";
import { parseUtcInstant } from "@shared/api/adapters/date-time";
import { loadBrandChoices } from "@features/brand-selector/api";

export function HiringPostEditorRuntimePage(props: {
  readonly jobId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [draftQuestions, setDraftQuestions] = useState<
    readonly JobQuestionViewModel[]
  >([]);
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
        : await loadHiringQuestions(props.locale, props.jobId, signal);
      const preview = creating
        ? null
        : await loadHiringPostPreview(props.locale, props.jobId, signal);
      const brands =
        props.scope.company !== null
          ? await loadBrandChoices(
              props.locale,
              props.scope.company.id,
              props.scope.legalEntity?.id ?? null,
              signal,
            ).catch(() => [])
          : [];
      return { job, questions, preview, brands };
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
  const mayManageQuestions =
    sessionHasPermission(props.session, Permission.RecruitmentJobManage) &&
    (creating ||
      (result.kind === "success" && result.value.job.status === "DRAFT"));
  const save = async (input: HiringPostInput) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      if (creating) {
        const created = await createHiringPost(
          props.locale,
          input,
          draftQuestions,
        );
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
        !mayManageQuestions
          ? undefined
          : creating
            ? (input) => {
                setDraftQuestions((current) => [
                  ...current,
                  {
                    id: `draft-${crypto.randomUUID()}`,
                    jobPostId: "new",
                    promptEn: input.promptEn,
                    promptAr: input.promptAr,
                    responseType: input.responseType,
                    required: input.required,
                    options: input.options,
                    sortOrder: current.length,
                    version: 0,
                  },
                ]);
              }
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
        !mayManageQuestions
          ? undefined
          : creating
            ? (question) => {
                setDraftQuestions((current) =>
                  current.map((item) =>
                    item.id === question.id ? question : item,
                  ),
                );
              }
            : async (question) => {
                await updateHiringQuestion(props.locale, question);
                setGeneration((value) => value + 1);
              }
      }
      onReorderQuestions={
        !mayManageQuestions
          ? undefined
          : creating
            ? (ids) => {
                setDraftQuestions((current) =>
                  ids.flatMap((id, sortOrder) => {
                    const question = current.find((item) => item.id === id);
                    return question === undefined
                      ? []
                      : [{ ...question, sortOrder }];
                  }),
                );
              }
            : async (ids) => {
                await reorderHiringQuestions(props.locale, props.jobId, ids);
                setGeneration((value) => value + 1);
              }
      }
      onDeleteQuestion={
        !mayManageQuestions
          ? undefined
          : creating
            ? (questionId) => {
                setDraftQuestions((current) =>
                  current
                    .filter((question) => question.id !== questionId)
                    .map((question, sortOrder) => ({
                      ...question,
                      sortOrder,
                    })),
                );
              }
            : async (questionId, version) => {
                await deleteHiringQuestion(props.locale, questionId, version);
                setGeneration((value) => value + 1);
              }
      }
      questions={
        creating
          ? draftQuestions
          : result.kind === "success"
            ? result.value.questions
            : []
      }
      brandOptions={
        result.kind === "success"
          ? editorBrandOptions(result.value.brands, props.scope)
          : []
      }
      preview={result.kind === "success" ? result.value.preview : null}
      saving={submitting}
      state={state}
    />
  );
}

export default HiringPostEditorRuntimePage;

function editorBrandOptions(
  brands: readonly Readonly<{
    id: string;
    name: Readonly<{ en: string; ar: string }>;
    status: string;
  }>[],
  scope: CurrentScope,
) {
  const options = brands.map((brand) => ({
    id: brand.id,
    name: brand.name,
    status: brand.status,
  }));
  if (
    scope.brand !== null &&
    !options.some((brand) => brand.id === scope.brand?.id)
  ) {
    options.push({
      id: scope.brand.id,
      name: {
        en: scope.brand.labels?.en ?? scope.brand.label,
        ar: scope.brand.labels?.ar ?? scope.brand.label,
      },
      status: "ACTIVE",
    });
  }
  return options;
}
