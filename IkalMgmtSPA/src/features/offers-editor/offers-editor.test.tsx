import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { OffersEditorPage } from "./OffersEditorPage";
import {
  mayActivateOffersEditor,
  offersAuthorityPolicy,
  offersContractStatus,
  offersEditorQueryKey,
  type OffersEditorState,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Offers Editor quarantine", () => {
  it("keys any future read by every scope dimension", () => {
    expect(offersEditorQueryKey(scope)).toEqual([
      "offers",
      "editor",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
  });

  it("cannot activate without every backend decision and contract", () => {
    expect(offersContractStatus).toEqual({
      backendModule: "QUARANTINED_POST_MVP",
      permissionCodesDefined: false,
      managementOpenApiDefined: false,
      successProjectionDefined: false,
    });
    expect(
      mayActivateOffersEditor({
        featureFlag: true,
        backendModuleActive: false,
        permissionsDefined: false,
        openApiAvailable: false,
      }),
    ).toBe(false);
    expect(
      mayActivateOffersEditor({
        featureFlag: true,
        backendModuleActive: true,
        permissionsDefined: true,
        openApiAvailable: true,
      }),
    ).toBe(true);
  });

  it("exposes no invented permission, offer form, action, or success model", () => {
    render(<OffersEditorPage locale="en" scope={scope} />);
    expect(screen.queryByRole("form")).not.toBeInTheDocument();
    expect(screen.queryByRole("button")).not.toBeInTheDocument();
    expect(screen.queryByRole("textbox")).not.toBeInTheDocument();
    expect(
      screen.getByText(/no management contracts or permissions/u),
    ).toBeInTheDocument();
  });

  it("keeps eligibility, totals, draft preview, and impact server-authoritative", () => {
    expect(offersAuthorityPolicy).toEqual({
      browserCalculatesEligibility: false,
      browserCalculatesDiscountedTotals: false,
      draftPreviewRequiresServerValidation: true,
      impactSummaryRequiresServerValidation: true,
      permissionNamesMayBeInferred: false,
    });
  });

  it.each([
    "loading",
    "empty",
    "filtered-empty",
    "permission-limited",
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "disabled",
    "submitting",
  ] satisfies readonly OffersEditorState[])(
    "renders the %s contract-safe state in English and Arabic",
    (state) => {
      const { rerender } = render(
        <OffersEditorPage locale="en" scope={scope} state={state} />,
      );
      expect(
        screen.getByRole(state === "validation" ? "alert" : "status"),
      ).toBeInTheDocument();
      expect(screen.queryByText("brand")).not.toBeInTheDocument();
      rerender(<OffersEditorPage locale="ar" scope={scope} state={state} />);
      expect(
        screen.getByRole("heading", { name: "محرر العروض" }),
      ).toBeInTheDocument();
    },
  );
});
