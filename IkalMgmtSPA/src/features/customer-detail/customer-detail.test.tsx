import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { CustomerDetailPage } from "./CustomerDetailPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  adaptCustomerAddresses,
  adaptCustomerDetail,
  adaptServiceabilityAssessment,
  adaptPrivacyRequest,
  customerDetailAccess,
  customerDetailContract,
  customerDetailPermissions,
  customerDetailPrivacyPolicy,
  customerDetailQueryKey,
  customerDetailResourceState,
  customerDetailSectionPermissions,
  customerDetailSectionQueryKey,
  firstPermittedCustomerDetailSection,
  isOpenPrivacyRequest,
  mayLoadCustomerDetailSection,
  mayResolvePrivacyRequest,
  maySubmitCustomerLifecycleAction,
  relatedCustomerResourceHref,
  type CustomerDetailState,
  type CustomerDetailStateKind,
} from "./model";

const customerId = "00000000-0000-4000-8000-000000000001";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

const profile = {
  id: customerId,
  fullName: "عميل تجريبي",
  phone: "******1234",
  email: "sara@ikal.test",
  status: "ACTIVE",
  createdAt: "2026-07-30T10:00:00Z",
};

function successState(
  overrides: Partial<Extract<CustomerDetailState, { kind: "success" }>> = {},
): Extract<CustomerDetailState, { kind: "success" }> {
  return {
    kind: "success",
    customer: adaptCustomerDetail(profile),
    selectedSection: "profile",
    addresses: null,
    addressesState: "idle",
    records: [],
    recordsLoading: false,
    loyalty: null,
    wallet: null,
    privacyRequests: [],
    selectedPrivacyRequest: null,
    sectionLoading: false,
    ...overrides,
  };
}

function renderPage(
  props: Partial<Parameters<typeof CustomerDetailPage>[0]> = {},
) {
  return render(
    <MemoryRouter>
      <CustomerDetailPage
        customerId={customerId}
        locale="en"
        scope={scope}
        {...props}
      />
    </MemoryRouter>,
  );
}

describe("IFM-15 customer detail and privacy", () => {
  it("records the eight permissioned sections", () => {
    expect(customerDetailContract).toEqual({
      summarySearchAvailable: true,
      addressesAvailable: true,
      completeProfileAvailable: true,
      orderHistoryAvailable: true,
      complaintHistoryAvailable: true,
      ratingHistoryAvailable: true,
      loyaltyAvailable: true,
      walletAvailable: true,
      privacyRequestsAvailable: true,
      statusMutationAvailable: false,
    });
    expect(customerDetailSectionPermissions.profile).toContain(
      Permission.CustomerRead,
    );
    expect(customerDetailSectionPermissions.privacy).toEqual([
      Permission.CustomerPrivacyManage,
    ]);
    expect(customerDetailSectionPermissions.loyalty).toContain(
      Permission.LoyaltyAccountRead,
    );
    expect(customerDetailSectionPermissions.wallet).toContain(
      Permission.WalletAdjust,
    );
  });

  it("uses exact read permissions without inventing status authority", () => {
    expect(customerDetailPermissions).toEqual({
      read: Permission.CustomerRead,
      sensitiveRead: Permission.CustomerSensitiveRead,
      privacyManage: Permission.CustomerPrivacyManage,
      statusAction: null,
    });
    expect(
      customerDetailAccess(
        new Set([
          Permission.CustomerRead,
          Permission.CustomerSensitiveRead,
          Permission.WalletAdjust,
        ]),
      ),
    ).toEqual({
      mayLoadBase: true,
      mayLoadSensitive: true,
      mayAdjustLoyalty: false,
      mayAdjustWallet: true,
      mayManagePrivacy: false,
      mayChangeStatus: false,
    });
  });

  it("keys each customer by all five scopes and evicts section caches with them", () => {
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
    expect(customerDetailSectionQueryKey(scope, customerId, "privacy")).toEqual(
      [...customerDetailQueryKey(scope, customerId), "privacy"],
    );
    expect(customerDetailPrivacyPolicy.clearOnLogoutOrScopeChange).toBe(true);
    expect(customerDetailPrivacyPolicy.persistentCacheAllowed).toBe(false);
    expect(customerDetailPrivacyPolicy.sensitiveReadIsAudited).toBe(true);
  });

  it("does not fetch unselected or unauthorized sections", () => {
    expect(
      mayLoadCustomerDetailSection({
        section: "privacy",
        selectedSection: "privacy",
        effectivePermissions: new Set([Permission.CustomerRead]),
      }),
    ).toBe(false);
    expect(
      mayLoadCustomerDetailSection({
        section: "orders",
        selectedSection: "profile",
        effectivePermissions: new Set([Permission.CustomerRead]),
      }),
    ).toBe(false);
    expect(
      mayLoadCustomerDetailSection({
        section: "orders",
        selectedSection: "orders",
        effectivePermissions: new Set([Permission.CustomerRead]),
      }),
    ).toBe(true);
    expect(firstPermittedCustomerDetailSection(new Set())).toBe("profile");
  });

  it("requires approved privacy outcomes, reason, and audit acknowledgement", () => {
    expect(
      mayResolvePrivacyRequest({
        effectivePermissions: new Set([Permission.CustomerPrivacyManage]),
        outcome: "COMPLETED",
        confirmed: true,
        reason: "Retention cleared",
        auditAcknowledged: true,
        open: true,
      }),
    ).toBe(true);
    expect(
      mayResolvePrivacyRequest({
        effectivePermissions: new Set([Permission.CustomerPrivacyManage]),
        outcome: "DELETE",
        confirmed: true,
        reason: "Retention cleared",
        auditAcknowledged: true,
        open: true,
      }),
    ).toBe(false);
    expect(
      mayResolvePrivacyRequest({
        effectivePermissions: new Set([Permission.CustomerPrivacyManage]),
        outcome: "REJECTED",
        confirmed: true,
        reason: "No",
        auditAcknowledged: false,
        open: true,
      }),
    ).toBe(false);
    expect(isOpenPrivacyRequest("SUBMITTED")).toBe(true);
    expect(isOpenPrivacyRequest("RESOLVED")).toBe(false);
  });

  it("requires authority, confirmation, reason, and audit acknowledgement", () => {
    expect(
      maySubmitCustomerLifecycleAction({
        actionPermission: null,
        effectivePermissions: new Set([Permission.CustomerManage]),
        confirmed: true,
        reason: "Approved reason",
        auditAcknowledged: true,
      }),
    ).toBe(false);
  });

  it("conceals inaccessible and absent customers with the same safe state", () => {
    expect(customerDetailResourceState(403)).toBe("not-found");
    expect(customerDetailResourceState(404)).toBe("not-found");
    expect(customerDetailResourceState(500)).toBe("error");
  });

  it("adapts the privacy-minimal management profile and addresses", () => {
    expect(adaptCustomerDetail(profile).phone).toBe("******1234");
    expect(
      adaptCustomerAddresses([
        {
          id: customerId,
          label: "Home",
          cityId: "city-abha",
          neighborhoodId: "neighborhood-nakheel",
          canonicalCityNameAr: "أبها",
          canonicalCityNameEn: "Abha",
          canonicalNeighborhoodNameAr: "حي النخيل",
          canonicalNeighborhoodNameEn: "Al Nakheel",
          city: "***",
          district: "***",
          locationResolutionStatus: "RESOLVED",
          addressLine: "***",
          latitude: null,
          longitude: null,
          defaultAddress: true,
        },
      ])[0],
    ).toMatchObject({
      city: "***",
      cityId: "city-abha",
      canonicalCityNameEn: "Abha",
      canonicalNeighborhoodNameEn: "Al Nakheel",
      locationResolutionStatus: "RESOLVED",
    });
  });

  it("shows an empty address state only after a successful empty response", () => {
    renderPage({
      permittedSections: ["addresses"],
      state: successState({
        selectedSection: "addresses",
        addresses: [],
        addressesState: "success",
      }),
    });

    expect(screen.getByText("No addresses")).toBeVisible();
    expect(
      screen.queryByText(/could not be loaded from the service/i),
    ).toBeNull();
  });

  it("keeps address integration failures distinct and retryable", async () => {
    const retry = vi.fn();
    const user = userEvent.setup();
    renderPage({
      onRetryAddresses: retry,
      permittedSections: ["addresses"],
      state: successState({
        selectedSection: "addresses",
        addresses: null,
        addressesState: "integration-error",
      }),
    });

    expect(
      screen.getByText(
        "Customer addresses could not be loaded from the service.",
      ),
    ).toBeVisible();
    expect(screen.queryByText("No addresses")).toBeNull();
    await user.click(screen.getByRole("button", { name: "Retry" }));
    expect(retry).toHaveBeenCalledOnce();
  });

  it("retains safe serviceability reasoning from the backend", () => {
    expect(
      adaptServiceabilityAssessment({
        deliverable: true,
        reasonCode: "MATCHED_SERVICE_AREA",
        resolutionStatus: "RESOLVED",
        cityId: "city-abha",
        neighborhoodId: "neighborhood-nakheel",
        latitude: "18.216400",
        longitude: "42.505300",
        canonicalPairActive: true,
        matchedServiceAreaId: "area-1",
        matchedServiceAreaNameEn: "Abha radius",
        matchedServiceAreaNameAr: "نطاق أبها",
        matchedAreaType: "RADIUS",
        cityMatched: true,
        neighborhoodMatched: true,
        geometryMatched: true,
        radiusKm: "5.000",
        centerLatitude: "18.216400",
        centerLongitude: "42.505300",
        polygonConfigured: false,
      }),
    ).toMatchObject({
      deliverable: true,
      matchedAreaType: "RADIUS",
      radiusKm: "5.000",
      canonicalPairActive: true,
    });
  });

  it("renders the verified profile without exposing the opaque route id", () => {
    const { container } = renderPage({
      canLoadSensitive: true,
      state: successState(),
    });
    expect(container.querySelector(".customer-detail-hero")).toBeVisible();
    expect(container.querySelector(".customer-detail-workspace")).toBeVisible();
    expect(screen.getByRole("heading", { name: "Profile" })).toBeVisible();
    expect(screen.getByText("عميل تجريبي")).toBeVisible();
    expect(screen.getByText("******1234")).toBeVisible();
    expect(screen.queryByText(customerId)).toBeNull();
  });

  it("hides sensitive contact without sensitive-read and does not render unauthorized sections", () => {
    renderPage({
      canLoadSensitive: false,
      permittedSections: ["profile", "addresses"],
      state: successState(),
    });
    expect(screen.getByText(/require sensitive-read permission/)).toBeVisible();
    expect(screen.queryByRole("tab", { name: "Privacy" })).toBeNull();
    expect(screen.queryByRole("tab", { name: "Wallet" })).toBeNull();
  });

  it("renders only server-owned rating moderation actions", () => {
    renderPage({
      onModerateRating: () => Promise.resolve(),
      permittedSections: ["ratings"],
      state: successState({
        selectedSection: "ratings",
        records: [
          {
            id: "rating-1",
            rating: 5,
            status: "PENDING_MODERATION",
            comment: "Excellent",
            verifiedPurchase: true,
            openReportCount: 2,
            validActions: ["PUBLISH", "HIDE"],
          },
        ],
      }),
    });
    expect(screen.getByRole("button", { name: "Publish" })).toBeEnabled();
    expect(screen.getByRole("button", { name: "Hide" })).toBeDisabled();
    expect(screen.queryByRole("button", { name: "Reject" })).toBeNull();
  });

  it("navigates to related order and complaint resources", () => {
    expect(relatedCustomerResourceHref("orders", "order-1")).toBe(
      "/orders/order-1",
    );
    expect(relatedCustomerResourceHref("complaints", "c-1")).toBe(
      "/complaints",
    );
    renderPage({
      permittedSections: ["orders"],
      state: successState({
        selectedSection: "orders",
        records: [{ id: "order-1", orderNumber: "LUQ-1", status: "PLACED" }],
      }),
    });
    expect(screen.getByRole("link", { name: "LUQ-1" })).toHaveAttribute(
      "href",
      "/orders/order-1",
    );
  });

  it("reuses loyalty and wallet adjustment forms only for authorized users", () => {
    const { rerender } = renderPage({
      canAdjustLoyalty: false,
      permittedSections: ["loyalty"],
      state: successState({
        selectedSection: "loyalty",
        loyalty: {
          accountId: "a",
          customerId,
          pointsBalance: 12,
          lifetimePointsEarned: 12,
          lifetimePointsRedeemed: 0,
          nextTierPoints: null,
          reconciled: true,
          ledger: [],
        },
      }),
    });
    expect(
      screen.queryByRole("button", { name: "Review and confirm" }),
    ).toBeNull();
    rerender(
      <MemoryRouter>
        <CustomerDetailPage
          canAdjustLoyalty
          customerId={customerId}
          locale="en"
          permittedSections={["loyalty"]}
          scope={scope}
          state={successState({
            selectedSection: "loyalty",
            loyalty: {
              accountId: "a",
              customerId,
              pointsBalance: 12,
              lifetimePointsEarned: 12,
              lifetimePointsRedeemed: 0,
              nextTierPoints: null,
              reconciled: true,
              ledger: [],
            },
          })}
          onAdjustLoyalty={() => Promise.resolve()}
        />
      </MemoryRouter>,
    );
    expect(
      screen.getByRole("button", { name: "Review and confirm" }),
    ).toBeVisible();
  });

  it("lists privacy requests and requires audit acknowledgement to resolve", async () => {
    const onResolvePrivacy = vi.fn().mockResolvedValue(undefined);
    const request = adaptPrivacyRequest({
      id: "11111111-1111-4111-8111-111111111111",
      customerId,
      requestType: "EXPORT",
      status: "SUBMITTED",
      outcome: null,
      notes: "Need a copy",
      resolutionNotes: null,
      submittedAt: "2026-08-20T10:00:00Z",
      resolvedAt: null,
      version: 0,
    });
    const user = userEvent.setup();
    renderPage({
      canManagePrivacy: true,
      onResolvePrivacy,
      permittedSections: ["privacy"],
      state: successState({
        selectedSection: "privacy",
        privacyRequests: [request],
        selectedPrivacyRequest: request,
      }),
    });
    expect(screen.getByRole("button", { name: /EXPORT/ })).toBeVisible();
    expect(
      screen.getByRole("heading", { name: /Request detail/ }),
    ).toBeVisible();
    expect(
      screen.getByRole("button", { name: "Confirm resolve" }),
    ).toBeDisabled();
    await user.type(
      screen.getByLabelText("Reason"),
      "Retention review complete",
    );
    await user.click(
      screen.getByLabelText("I acknowledge this action is audited"),
    );
    await user.click(screen.getByRole("button", { name: "Confirm resolve" }));
    expect(onResolvePrivacy).toHaveBeenCalledWith(
      request.id,
      "COMPLETED",
      "Retention review complete",
      "",
      0,
    );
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
  ] satisfies readonly CustomerDetailStateKind[])(
    "renders the %s state responsively in English and Arabic",
    (kind) => {
      const { rerender } = renderPage({ state: { kind } });
      expect(
        screen.getByRole("heading", { name: "Customer Detail" }),
      ).toBeVisible();
      expect(screen.queryByRole("button", { name: "Profile" })).toBeNull();
      expect(screen.queryByText(customerId)).toBeNull();
      rerender(
        <MemoryRouter>
          <CustomerDetailPage
            customerId={customerId}
            locale="ar"
            scope={scope}
            state={{ kind }}
          />
        </MemoryRouter>,
      );
      expect(
        screen.getByRole("heading", { name: "تفاصيل العميل" }),
      ).toBeVisible();
    },
  );
});
