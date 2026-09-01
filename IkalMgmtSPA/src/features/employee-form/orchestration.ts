import type { CreateEmployeeCommand } from "./model";

export const employeeCreationSteps = [
  "IDENTITY",
  "ASSIGNMENT",
  "ACCOUNT",
  "ROLES",
  "SCOPES",
  "DOCUMENTS",
] as const;

export type EmployeeCreationStep = (typeof employeeCreationSteps)[number];
export type EmployeeCreationStepStatus =
  "COMPLETED" | "SKIPPED" | "FAILED" | "COMPENSATED" | "BLOCKED";

export interface EmployeeAssignmentCommand {
  readonly legalEntityId: string | null;
  readonly brandId: string | null;
  readonly outletId: string | null;
  readonly departmentId: string | null;
  readonly positionTitleEn: string;
  readonly positionTitleAr: string;
  readonly startDate: string;
  readonly endDate: string | null;
}

export interface EmployeeDocumentCommand {
  readonly type: string;
  readonly fileId: string;
  readonly expiresAt: string | null;
  readonly filename?: string;
}

export interface EmployeeCreationCommand {
  readonly identity: CreateEmployeeCommand;
  readonly assignment: EmployeeAssignmentCommand | null;
  readonly account: { readonly email: string } | null;
  readonly roleIds: readonly string[];
  readonly accessScopeIds: readonly string[];
  readonly documents: readonly EmployeeDocumentCommand[];
}

export interface EmployeeCreationStepOutcome {
  readonly id: EmployeeCreationStep;
  readonly status: EmployeeCreationStepStatus;
  readonly resourceId: string | null;
  readonly errorCode: string | null;
}

export interface EmployeeCreationOrchestrationResult {
  readonly status: "COMPLETED" | "PARTIAL" | "FAILED";
  readonly employeeId: string | null;
  readonly userId: string | null;
  readonly assignmentId: string | null;
  readonly recoverable: boolean;
  readonly steps: readonly EmployeeCreationStepOutcome[];
}

export function adaptEmployeeCreationOrchestration(
  value: unknown,
): EmployeeCreationOrchestrationResult {
  if (!isRecord(value))
    throw new Error("Invalid employee orchestration result");
  const status = enumValue(value["status"], ["COMPLETED", "PARTIAL", "FAILED"]);
  if (
    typeof value["recoverable"] !== "boolean" ||
    !Array.isArray(value["steps"])
  )
    throw new Error("Invalid employee orchestration result");
  return Object.freeze({
    status,
    employeeId: optionalUuid(value["employeeId"]),
    userId: optionalUuid(value["userId"]),
    assignmentId: optionalUuid(value["assignmentId"]),
    recoverable: value["recoverable"],
    steps: Object.freeze(
      value["steps"].map((step) => {
        if (!isRecord(step)) throw new Error("Invalid orchestration step");
        return Object.freeze({
          id: enumValue(step["id"], employeeCreationSteps),
          status: enumValue(step["status"], [
            "COMPLETED",
            "SKIPPED",
            "FAILED",
            "COMPENSATED",
            "BLOCKED",
          ]),
          resourceId: optionalUuid(step["resourceId"]),
          errorCode:
            step["errorCode"] === null
              ? null
              : typeof step["errorCode"] === "string"
                ? step["errorCode"]
                : (() => {
                    throw new Error("Invalid orchestration error code");
                  })(),
        });
      }),
    ),
  });
}

export function toEmployeeCreationRequest(command: EmployeeCreationCommand) {
  return Object.freeze({
    ...command,
    documents: command.documents.map(({ filename, ...document }) => {
      void filename;
      return document;
    }),
  });
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function optionalUuid(value: unknown): string | null {
  if (value === null) return null;
  if (
    typeof value !== "string" ||
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
      value,
    )
  )
    throw new Error("Invalid orchestration resource ID");
  return value;
}

function enumValue<const T extends readonly string[]>(
  value: unknown,
  values: T,
): T[number] {
  if (
    typeof value !== "string" ||
    !(values as readonly string[]).includes(value)
  )
    throw new Error("Invalid orchestration enum");
  return value;
}
