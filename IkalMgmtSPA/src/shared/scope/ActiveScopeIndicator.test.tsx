import { render, screen } from "@testing-library/react";

import { ActiveScopeIndicator } from "./ActiveScopeIndicator";

const companyId = "7b1f4c2e-3a91-4d55-9f0a-2c8b6d1e0a44";

describe("ActiveScopeIndicator", () => {
  it("shows the company name instead of the tenant UUID", () => {
    render(
      <ActiveScopeIndicator
        locale="en"
        scope={{
          company: {
            id: companyId,
            label: "Ikal",
            labels: { en: "Ikal", ar: "إيكال" },
          },
          legalEntity: null,
          brand: null,
          outlet: null,
          kitchen: null,
        }}
      />,
    );
    expect(screen.getByLabelText("Active scope")).toHaveTextContent(
      "Scope: Ikal",
    );
    expect(screen.getByLabelText("Active scope")).not.toHaveTextContent(
      companyId,
    );
  });

  it("does not render a leftover UUID company label", () => {
    render(
      <ActiveScopeIndicator
        locale="en"
        scope={{
          company: { id: companyId, label: companyId },
          legalEntity: null,
          brand: null,
          outlet: null,
          kitchen: null,
        }}
      />,
    );
    expect(screen.getByLabelText("Active scope")).toHaveTextContent(
      "Scope: Company",
    );
    expect(screen.getByLabelText("Active scope")).not.toHaveTextContent(
      companyId,
    );
  });

  it("shows the active brand instead of its parent company context", () => {
    render(
      <ActiveScopeIndicator
        locale="en"
        scope={{
          company: { id: companyId, label: "Ikal" },
          legalEntity: { id: "legal", label: "Ikal Foods" },
          brand: { id: "brand", label: "Luqma" },
          outlet: null,
          kitchen: null,
        }}
      />,
    );

    expect(screen.getByLabelText("Active scope")).toHaveTextContent(
      "Scope: Luqma",
    );
    expect(screen.getByLabelText("Active scope")).not.toHaveTextContent(
      "Ikal /",
    );
  });
});
