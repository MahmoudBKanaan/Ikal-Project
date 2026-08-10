import type { QueryClient } from "@tanstack/react-query";
import type { CurrentScope } from "@shared/scope/current-scope";
import { employeeFormQueryKey } from "./model";

export function employeeDetailPathAfterSave(employeeId: string): string {
  if (
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
      employeeId,
    )
  )
    throw new Error("Invalid employee ID");
  return `/hr/employees/${employeeId}`;
}

export async function invalidateAfterEmployeeSave(
  client: Pick<QueryClient, "invalidateQueries">,
  scope: CurrentScope,
  employeeId: string,
): Promise<void> {
  const dimensions = employeeFormQueryKey(scope, employeeId).slice(2, 7);
  for (const queryKey of [
    ["hr", "employees", ...dimensions],
    ["hr", "employee-detail", ...dimensions, employeeId],
    employeeFormQueryKey(scope, employeeId),
  ]) {
    await client.invalidateQueries({ queryKey, refetchType: "active" });
  }
}

export const employeeAccountCreationPolicy = Object.freeze({
  selectable: false,
  atomicContract: false,
  resumableContract: false,
  partialFailureRecovery: "blocked-no-backend-contract",
});

export const employeeDocumentUploadPolicy = Object.freeze({
  enabled: false,
  requiresProductionFileAdapters: true,
  ticketFlowRequired: true,
  signedUrlsPersisted: false,
  dependency: "IFM-BE-029",
});
