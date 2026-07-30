import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { CustomerDetailPage } from "./CustomerDetailPage";
import {
  customerDetailAccess,
  customerDetailContract,
  customerDetailPermissions,
  customerDetailPrivacyPolicy,
  customerDetailQueryKey,
  customerDetailResourceState,
  customerDetailSectionPermissions,
  mayLoadCustomerDetailSection,
  maySubmitCustomerLifecycleAction,
  type CustomerDetailState,
} from "./model";

const customerId = "00000000-0000-4000-8000-000000000001";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Customer Detail contract gate", () => {
  it("records verified and missing backend projections", () => {
    expect(customerDetailContract).toEqual({
      summarySearchAvailable: true,
      addressesAvailable: true,
      completeProfileAvailable: false,
      consentHistoryAvailable: false,
      orderHistoryAvailable: false,
      complaintHistoryAvailable: false,
      ratingHistoryAvailable: false,
      statusMutationAvailable: false,
    });
  });

  it("uses exact read permissions without inventing status authority", () => {
    expect(customerDetailPermissions).toEqual({
      read: "customer.read",
      sensitiveRead: "crm.customer.sensitive.read",
      statusAction: null,
    });
    expect(
      customerDetailAccess(
        new Set(["customer.read", "crm.customer.sensitive.read"]),
      ),
    ).toEqual({
      mayLoadBase: true,
      mayLoadSensitive: true,
      mayChangeStatus: false,
    });
  });

  it("keys each customer by all five scopes", () => {
    expect(customerDetailQueryKey(scope, customerId)).toEqual([
      "customers",
      "detail",
      customerId,
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
  });

  it("keeps the required opaque route ID and all payloads privacy-safe", () => {
    expect(customerDetailPrivacyPolicy).toEqual({
      opaqueRouteIdRequired: true,
      routeIdMayBeDisplayed: false,
      persistentCacheAllowed: false,
      payloadsAllowedInLogsOrAnalytics: false,
      clearOnLogoutOrScopeChange: true,
      successProjectionAvailable: false,
    });
  });

  it("loads only a selected section with an explicit backend permission", () => {
    expect(customerDetailSectionPermissions.orders).toBeNull();
    expect(
      mayLoadCustomerDetailSection({
        section: "addresses",
        selectedSection: "contact",
        effectivePermissions: new Set(["customer.read"]),
      }),
    ).toBe(false);
    expect(
      mayLoadCustomerDetailSection({
        section: "addresses",
        selectedSection: "addresses",
        effectivePermissions: new Set(["customer.read"]),
      }),
    ).toBe(true);
    expect(
      mayLoadCustomerDetailSection({
        section: "orders",
        selectedSection: "orders",
        effectivePermissions: new Set(["customer.read"]),
      }),
    ).toBe(false);
  });

  it("requires authority, confirmation, reason, and audit acknowledgement", () => {
    expect(
      maySubmitCustomerLifecycleAction({
        actionPermission: null,
        effectivePermissions: new Set(["customer.manage"]),
        confirmed: true,
        reason: "Approved reason",
        auditAcknowledged: true,
      }),
    ).toBe(false);
    expect(
      maySubmitCustomerLifecycleAction({
        actionPermission: "customer.manage",
        effectivePermissions: new Set(["customer.manage"]),
        confirmed: true,
        reason: "Approved reason",
        auditAcknowledged: true,
      }),
    ).toBe(true);
  });

  it("conceals inaccessible and absent customers with the same safe state", () => {
    expect(customerDetailResourceState(403)).toBe("not-found");
    expect(customerDetailResourceState(404)).toBe("not-found");
    expect(customerDetailResourceState(500)).toBe("error");
  });

  it.each([
    "loading",
    "empty",
    "filtered-empty",
    "permission-limited",
    "validation",
    "conflict",
    "rate-limited",
    "not-found",
    "integration-error",
    "offline",
    "disabled",
    "submitting",
  ] satisfies readonly CustomerDetailState[])(
    "renders the %s state responsively in English and Arabic",
    (state) => {
      const { rerender } = render(
        <CustomerDetailPage
          customerId={customerId}
          locale="en"
          scope={scope}
          state={state}
        />,
      );
      expect(
        screen.getByRole("heading", { name: "Customer Detail" }),
      ).toBeVisible();
      expect(screen.queryByRole("button")).toBeNull();
      expect(screen.queryByText(customerId)).toBeNull();
      rerender(
        <CustomerDetailPage
          customerId={customerId}
          locale="ar"
          scope={scope}
          state={state}
        />,
      );
      expect(
        screen.getByRole("heading", { name: "تفاصيل العميل" }),
      ).toBeVisible();
    },
  );
});
