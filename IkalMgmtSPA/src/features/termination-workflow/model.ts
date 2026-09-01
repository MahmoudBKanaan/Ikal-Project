import { generatedOperationDescriptor } from "@shared/api/adapters/generated-operations";
import { Permission } from "@shared/permissions/permission-catalogue";
import type { CurrentScope } from "@shared/scope/current-scope";

export const terminationWorkflowPermissions = Object.freeze({
  manage: Permission.HrEmployeeManage,
  revokeAccess: Permission.SecurityUserManage,
});
export const terminationWorkflowContract = Object.freeze({
  queue: generatedOperationDescriptor("listTerminationCases"),
  detail: generatedOperationDescriptor("getTerminationCase"),
  create: generatedOperationDescriptor("createTerminationCase"),
  approve: generatedOperationDescriptor("approveTerminationCase"),
  execute: generatedOperationDescriptor("executeTerminationCase"),
  serverFinalCalculation: true,
  serverSessionRevocation: true,
});
export const terminationWorkflowQueryKey = (
  resourceId: string | null,
  scope: CurrentScope,
) =>
  [
    "hr",
    "terminations",
    resourceId,
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
  ] as const;
export const terminationWorkflowPolicy = Object.freeze({
  serverOwnedState: true,
  makerChecker: true,
  exactDecimalProjection: true,
  immediateRevocationOnApproval: true,
  scheduledRevocationOnExecution: true,
  browserTimersAuthoritative: false,
  mutationRetries: false,
  idempotencyKeys: true,
  persistentCache: false,
});
