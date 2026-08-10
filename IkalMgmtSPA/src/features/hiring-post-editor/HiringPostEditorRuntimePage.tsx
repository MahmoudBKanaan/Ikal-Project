import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useState } from "react";
import { navigateTo } from "@routes/navigation";
import { useBackendResource } from "@shared/api/use-backend-resource";
import {
  createHiringPost,
  loadHiringPost,
  loadHiringPosts,
  updateHiringPost,
} from "./api";
import { HiringPostEditorPage } from "./HiringPostEditorPage";
import type { HiringPostEditorState } from "./model";
import type { HiringPostInput } from "./validation";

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
      const jobs = await loadHiringPosts(props.locale, signal);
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
          }
        : await loadHiringPost(props.locale, props.jobId, signal);
      return { job, jobs };
    },
  );
  const state: HiringPostEditorState =
    result.kind === "success"
      ? {
          kind: "success",
          job: result.value.job,
          canSave:
            props.session?.effectivePermissions.includes(
              "recruitment.manage",
            ) ?? false,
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
      jobs={result.kind === "success" ? result.value.jobs : []}
      onSave={save}
      state={submitting ? { kind: "submitting" } : state}
    />
  );
}

export default HiringPostEditorRuntimePage;
