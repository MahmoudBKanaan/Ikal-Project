import { render, screen } from "@testing-library/react";

import { AuthenticatedShell } from "./AuthenticatedShell";
import { AuthShell } from "./AuthShell";

const emptyScope = {
  company: null,
  legalEntity: null,
  brand: null,
  outlet: null,
  kitchen: null,
} as const;

describe("application shells", () => {
  it("provides desktop and five-destination mobile structures", () => {
    render(
      <AuthenticatedShell
        locale="en"
        navigationExpanded
        onToggleLocale={vi.fn()}
        onToggleNavigation={vi.fn()}
        scope={emptyScope}
      >
        <p>Content</p>
      </AuthenticatedShell>,
    );
    expect(
      screen.getByRole("navigation", { name: "Desktop navigation" }),
    ).toBeInTheDocument();
    expect(
      screen
        .getByRole("navigation", { name: "Mobile primary navigation" })
        .querySelectorAll("a, button"),
    ).toHaveLength(5);
    expect(screen.getByLabelText("Active scope")).toBeInTheDocument();
    expect(document.querySelector(".management-shell")).toHaveAttribute(
      "dir",
      "ltr",
    );
  });

  it("keeps unauthenticated shell free of application navigation", () => {
    render(
      <AuthShell locale="en" onToggleLocale={() => undefined}>
        <h1>Sign in</h1>
      </AuthShell>,
    );
    expect(screen.queryByRole("navigation")).not.toBeInTheDocument();
    expect(
      screen.getByRole("heading", { name: "Sign in" }),
    ).toBeInTheDocument();
  });
});
