import type { QueryClient } from "@tanstack/react-query";
import type { CurrentScope } from "@shared/scope/current-scope";
import { complaintsQueryKey } from "./model";

export const complaintHistoryContract = Object.freeze({
  immutableStatusHistoryAvailable: true,
  replyThreadReadAvailable: true,
  rejectionAvailable: true,
  reopenAvailable: true,
});

export interface ComplaintClosureConfirmation {
  readonly complaintId: string;
  readonly reason: string;
}

export function requireComplaintClosureConfirmation(
  value: ComplaintClosureConfirmation,
  confirm: (value: ComplaintClosureConfirmation) => boolean,
): boolean {
  const reason = value.reason.trim();
  if (reason.length === 0 || codePointLength(reason) > 1000) return false;
  return confirm(Object.freeze({ complaintId: value.complaintId, reason }));
}

function codePointLength(value: string): number {
  let length = 0;
  for (const _codePoint of value) {
    void _codePoint;
    length += 1;
  }
  return length;
}

export class ComplaintMutationGuard {
  readonly #inFlight = new Set<string>();

  begin(complaintId: string): boolean {
    if (this.#inFlight.has(complaintId)) return false;
    this.#inFlight.add(complaintId);
    return true;
  }

  finish(complaintId: string): void {
    this.#inFlight.delete(complaintId);
  }
}

export async function invalidateAfterComplaintMutation(
  client: Pick<QueryClient, "invalidateQueries">,
  scope: CurrentScope,
  complaintId: string,
  customerId: string | null,
): Promise<void> {
  const dimensions = complaintsQueryKey(scope).slice(1);
  const keys: readonly (readonly unknown[])[] = [
    complaintsQueryKey(scope),
    ["complaints", "detail", complaintId, ...dimensions],
    ["dashboard", ...dimensions],
    ...(customerId === null
      ? []
      : [["customers", "detail", customerId, "complaints", ...dimensions]]),
  ];
  for (const queryKey of keys) {
    await client.invalidateQueries({ queryKey, refetchType: "active" });
  }
}
