import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import {
  adaptComplaintQueuePage,
  adaptComplaintSummary,
  type ComplaintQueueFilters,
} from "./model";

export class ComplaintsClient {
  constructor(
    private readonly transport: HttpTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  search(filters: ComplaintQueueFilters, signal?: AbortSignal) {
    const query = new URLSearchParams({
      page: String(filters.page),
      size: String(filters.size),
    });
    if (filters.brandId) query.set("brandId", filters.brandId);
    if (filters.status) query.set("status", filters.status);
    if (filters.category) query.set("category", filters.category);
    if (filters.assignedTo) query.set("assignedTo", filters.assignedTo);
    return this.transport.request({
      operationKey: "complaints.search",
      path: `/api/v1/complaints?${query.toString()}`,
      locale: this.locale(),
      parseData: adaptComplaintQueuePage,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    });
  }

  loadDetail(id: string, signal?: AbortSignal) {
    return this.transport.request({
      operationKey: "complaints.detail",
      path: `/api/v1/complaints/${encodeURIComponent(id)}`,
      locale: this.locale(),
      parseData: adaptComplaintSummary,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    });
  }

  reply(id: string, body: string, customerVisible: boolean) {
    return this.transport.request({
      operationKey: "complaints.reply",
      path: `/api/v1/complaints/${encodeURIComponent(id)}/reply`,
      locale: this.locale(),
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ body, customerVisible }),
      parseData: parseReplyReceipt,
      retryMode: "none",
    });
  }

  close(id: string, reason: string) {
    return this.transport.request({
      operationKey: "complaints.close",
      path: `/api/v1/complaints/${encodeURIComponent(id)}/close`,
      locale: this.locale(),
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ reason }),
      parseData: adaptComplaintSummary,
      retryMode: "none",
    });
  }
}

function parseReplyReceipt(value: unknown) {
  if (typeof value !== "object" || value === null) {
    throw new Error("Invalid reply receipt");
  }
  const source = value as Record<string, unknown>;
  if (
    typeof source["id"] !== "string" ||
    typeof source["complaintId"] !== "string"
  ) {
    throw new Error("Invalid reply receipt");
  }
  return Object.freeze({
    id: source["id"],
    complaintId: source["complaintId"],
  });
}

export async function loadComplaints(
  locale: ApiLocale,
  filters: ComplaintQueueFilters,
  signal?: AbortSignal,
) {
  const query = new URLSearchParams({
    page: String(filters.page),
    size: String(filters.size),
  });
  if (filters.brandId) query.set("brandId", filters.brandId);
  if (filters.status) query.set("status", filters.status);
  if (filters.category) query.set("category", filters.category);
  if (filters.assignedTo) query.set("assignedTo", filters.assignedTo);
  return (
    await apiRequest({
      operationKey: "complaints.search",
      path: `/api/v1/complaints?${query.toString()}`,
      locale,
      parseData: adaptComplaintQueuePage,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadComplaintDetail(
  locale: ApiLocale,
  complaintId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "complaints.detail",
      path: `/api/v1/complaints/${encodeURIComponent(complaintId)}`,
      locale,
      parseData: adaptComplaintSummary,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export type ComplaintMutation =
  | {
      readonly action: "reply";
      readonly body: string;
      readonly customerVisible: boolean;
    }
  | { readonly action: "assign"; readonly assigneeUserId: string }
  | { readonly action: "unassign" }
  | {
      readonly action: "resolve" | "reject" | "close";
      readonly reason: string;
    };

export async function mutateComplaint(
  locale: ApiLocale,
  complaintId: string,
  mutation: ComplaintMutation,
) {
  if (mutation.action === "reply") {
    return (
      await apiRequest({
        operationKey: "complaints.reply",
        path: `/api/v1/complaints/${encodeURIComponent(complaintId)}/reply`,
        locale,
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          body: mutation.body,
          customerVisible: mutation.customerVisible,
        }),
        parseData: parseReplyReceipt,
        retryMode: "none",
      })
    ).data;
  }
  const body =
    mutation.action === "assign"
      ? { assigneeUserId: mutation.assigneeUserId }
      : mutation.action === "unassign"
        ? undefined
        : { reason: mutation.reason };
  return (
    await apiRequest({
      operationKey: `complaints.${mutation.action}`,
      path: `/api/v1/complaints/${encodeURIComponent(complaintId)}/${mutation.action}`,
      locale,
      method: "POST",
      ...(body === undefined
        ? {}
        : {
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body),
          }),
      parseData: adaptComplaintSummary,
      retryMode: "none",
    })
  ).data;
}
