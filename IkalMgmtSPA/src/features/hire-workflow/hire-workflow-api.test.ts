import { beforeEach, describe, expect, it, vi } from "vitest";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import {
  acceptOnboardingApplication,
  executeOnboardingAction,
  orchestrateOnboardingEmployee,
} from "./api";

vi.mock("@shared/api/client/request", () => ({ apiRequest: vi.fn() }));

const request = vi.mocked(apiRequest);
const id = "00000000-0000-4000-8000-000000000001";

describe("Onboarding mutation contracts", () => {
  beforeEach(() => request.mockReset());

  it("executes the exact server-returned action with caller-owned retry key", async () => {
    request.mockResolvedValue({ data: {} } as never);
    await executeOnboardingAction(
      "en",
      id,
      "VERIFY_DOCUMENTS",
      "stable-retry-key",
    );
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        path: generatedOperationPath("executeOnboardingAction", {
          path: { id, action: "VERIFY_DOCUMENTS" },
        }),
        idempotencyKey: "stable-retry-key",
        retryMode: "none",
      }),
    );
  });

  it("uses the dedicated applicant-acceptance operation", async () => {
    request.mockResolvedValue({ data: {} } as never);
    await acceptOnboardingApplication("en", id, "accept-key");
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        path: generatedOperationPath("acceptOnboardingApplication", {
          path: { id },
        }),
        method: "POST",
        retryMode: "none",
      }),
    );
  });

  it("submits employee/account/access/documents as one server orchestration", async () => {
    request.mockResolvedValue({ data: {} } as never);
    const command = {
      identity: {
        legalEntityId: id,
        brandId: null,
        employeeNumber: "EMP-34",
        fullNameEn: "Employee",
        fullNameAr: "موظف",
        phone: "+966500000034",
        email: "employee34@example.invalid",
        hireDate: "2026-08-23",
      },
      assignment: null,
      account: { email: "employee34@example.invalid" },
      roleIds: [id],
      accessScopeIds: [id],
      documents: [],
    } as const;
    await orchestrateOnboardingEmployee("en", id, command, "same-key-on-retry");
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        path: generatedOperationPath("orchestrateOnboardingEmployee", {
          path: { id },
        }),
        body: JSON.stringify(command),
        idempotencyKey: "same-key-on-retry",
        retryMode: "none",
      }),
    );
  });
});
