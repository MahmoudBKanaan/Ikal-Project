import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  adaptEmployeeCreationOrchestration,
  toEmployeeCreationRequest,
} from "@features/employee-form/orchestration";
import {
  adaptHireCase,
  adaptHireCaseList,
  type EmployeeCreationCommand,
  type OnboardingAction,
  type OnboardingOrchestrationResult,
} from "./model";

export async function loadOnboardingCases(
  locale: ApiLocale,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "hr.onboarding.list",
      path: generatedOperationPath("listOnboardingCases"),
      locale,
      parseData: adaptHireCaseList,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadOnboardingCase(
  locale: ApiLocale,
  onboardingId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "hr.onboarding.detail",
      path: generatedOperationPath("getOnboardingCase", {
        path: { id: onboardingId },
      }),
      locale,
      parseData: adaptHireCase,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function createOnboardingCase(
  locale: ApiLocale,
  input: {
    readonly applicationId: string | null;
    readonly employeeId: string | null;
    readonly nameEn: string;
    readonly nameAr: string;
    readonly notes: string;
  },
  idempotencyKey: string,
) {
  return (
    await apiRequest({
      operationKey: "hr.onboarding.create",
      path: generatedOperationPath("createOnboardingCase"),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(input),
      parseData: adaptHireCase,
      retryMode: "none",
      idempotencyKey,
    })
  ).data;
}

export async function executeOnboardingAction(
  locale: ApiLocale,
  onboardingId: string,
  action: Exclude<OnboardingAction, "ACCEPT_APPLICATION" | "CREATE_EMPLOYEE">,
  idempotencyKey: string,
) {
  return (
    await apiRequest({
      operationKey: `hr.onboarding.action.${action.toLowerCase()}`,
      path: generatedOperationPath("executeOnboardingAction", {
        path: { id: onboardingId, action },
      }),
      locale,
      method: "POST",
      parseData: adaptHireCase,
      retryMode: "none",
      idempotencyKey,
    })
  ).data;
}

export async function acceptOnboardingApplication(
  locale: ApiLocale,
  onboardingId: string,
  idempotencyKey: string,
) {
  return (
    await apiRequest({
      operationKey: "hr.onboarding.accept-application",
      path: generatedOperationPath("acceptOnboardingApplication", {
        path: { id: onboardingId },
      }),
      locale,
      method: "POST",
      parseData: adaptHireCase,
      retryMode: "none",
      idempotencyKey,
    })
  ).data;
}

export async function orchestrateOnboardingEmployee(
  locale: ApiLocale,
  onboardingId: string,
  command: EmployeeCreationCommand,
  idempotencyKey: string,
): Promise<OnboardingOrchestrationResult> {
  return (
    await apiRequest({
      operationKey: "hr.onboarding.employee-orchestration",
      path: generatedOperationPath("orchestrateOnboardingEmployee", {
        path: { id: onboardingId },
      }),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(toEmployeeCreationRequest(command)),
      parseData: (value) => {
        if (
          typeof value !== "object" ||
          value === null ||
          Array.isArray(value)
        ) {
          throw new Error("Invalid onboarding orchestration result");
        }
        const data = value as Record<string, unknown>;
        return Object.freeze({
          onboarding: adaptHireCase(data["onboarding"]),
          employeeCreation: adaptEmployeeCreationOrchestration(
            data["employeeCreation"],
          ),
        });
      },
      retryMode: "none",
      idempotencyKey,
    })
  ).data;
}
