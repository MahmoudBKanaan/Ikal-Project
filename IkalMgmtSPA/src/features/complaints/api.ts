import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  generatedOperationPath,
  type GeneratedOperationId,
} from "@shared/api/adapters/generated-operations";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import {
  adaptComplaintQueuePage,
  adaptComplaintDetail,
  adaptComplaintSummary,
  type ComplaintQueueFilters,
  type ComplaintQueueStatus,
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
    if (filters.customerId) query.set("customerId", filters.customerId);
    appendComplaintStatusFilter(query, filters.status);
    if (filters.category) query.set("category", filters.category);
    if (filters.assignedTo) query.set("assignedTo", filters.assignedTo);
    if (filters.createdFrom) query.set("createdFrom", filters.createdFrom);
    if (filters.createdTo) query.set("createdTo", filters.createdTo);
    return this.transport.request({
      operationKey: "complaints.search",
      path: generatedOperationPath("search", { query }),
      locale: this.locale(),
      parseData: adaptComplaintQueuePage,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    });
  }

  loadDetail(id: string, signal?: AbortSignal) {
    return this.transport.request({
      operationKey: "complaints.detail",
      path: generatedOperationPath("get_6", { path: { id } }),
      locale: this.locale(),
      parseData: adaptComplaintDetail,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    });
  }

  requestAttachmentDownload(complaintId: string, attachmentId: string) {
    return this.transport.request({
      operationKey: "complaints.attachment.download",
      path: generatedOperationPath("createDownloadUrl", {
        path: { complaintId, attachmentId },
      }),
      locale: this.locale(),
      parseData: parseDownloadGrant,
      retryMode: "safe-read",
    });
  }

  reply(id: string, body: string, customerVisible: boolean) {
    return this.transport.request({
      operationKey: "complaints.reply",
      path: generatedOperationPath("reply", { path: { id } }),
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
      path: generatedOperationPath("close", { path: { id } }),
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
  if (filters.customerId) query.set("customerId", filters.customerId);
  appendComplaintStatusFilter(query, filters.status);
  if (filters.category) query.set("category", filters.category);
  if (filters.assignedTo) query.set("assignedTo", filters.assignedTo);
  if (filters.createdFrom) query.set("createdFrom", filters.createdFrom);
  if (filters.createdTo) query.set("createdTo", filters.createdTo);
  return (
    await apiRequest({
      operationKey: "complaints.search",
      path: generatedOperationPath("search", { query }),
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
      path: generatedOperationPath("get_6", { path: { id: complaintId } }),
      locale,
      parseData: adaptComplaintDetail,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

function appendComplaintStatusFilter(
  query: URLSearchParams,
  status: ComplaintQueueStatus | null,
) {
  if (status === "OPERATIONAL") {
    query.set("operationalOnly", "true");
  } else if (status !== null) {
    query.set("status", status);
  }
}

export async function requestComplaintAttachmentDownload(
  locale: ApiLocale,
  complaintId: string,
  attachmentId: string,
) {
  return (
    await apiRequest({
      operationKey: "complaints.attachment.download",
      path: generatedOperationPath("createDownloadUrl", {
        path: { complaintId, attachmentId },
      }),
      locale,
      parseData: parseDownloadGrant,
      retryMode: "safe-read",
    })
  ).data;
}

function parseDownloadGrant(value: unknown) {
  if (typeof value !== "object" || value === null) {
    throw new Error("Invalid attachment download grant");
  }
  const source = value as Record<string, unknown>;
  if (
    typeof source["downloadUrl"] !== "string" ||
    typeof source["expiresAt"] !== "string"
  ) {
    throw new Error("Invalid attachment download grant");
  }
  const url = new URL(source["downloadUrl"]);
  if (
    !["http:", "https:"].includes(url.protocol) ||
    url.username ||
    url.password
  ) {
    throw new Error("Invalid attachment download URL");
  }
  return Object.freeze({
    downloadUrl: url.toString(),
    expiresAt: source["expiresAt"],
  });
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
      readonly action: "resolve" | "reject" | "close" | "reopen";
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
        path: generatedOperationPath("reply", { path: { id: complaintId } }),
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
  if (mutation.action === "reopen") {
    return (
      await apiRequest({
        operationKey: "complaints.reopen",
        path: generatedOperationPath("reopen", {
          path: { id: complaintId },
        }),
        locale,
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ reason: mutation.reason }),
        parseData: adaptComplaintSummary,
        retryMode: "none",
      })
    ).data;
  }
  const complaintMutationOperation = {
    assign: "assign",
    close: "close",
    reject: "reject",
    resolve: "resolve",
    unassign: "unassign",
  } as const satisfies Record<
    Exclude<ComplaintMutation["action"], "reply" | "reopen">,
    GeneratedOperationId
  >;
  const body =
    mutation.action === "assign"
      ? { assigneeUserId: mutation.assigneeUserId }
      : mutation.action === "unassign"
        ? undefined
        : { reason: mutation.reason };
  return (
    await apiRequest({
      operationKey: `complaints.${mutation.action}`,
      path: generatedOperationPath(
        complaintMutationOperation[mutation.action],
        { path: { id: complaintId } },
      ),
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
