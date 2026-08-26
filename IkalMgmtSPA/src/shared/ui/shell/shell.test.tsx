import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";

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
      <MemoryRouter initialEntries={["/dashboard"]}>
        <AuthenticatedShell
          locale="en"
          navigationExpanded
          onToggleLocale={vi.fn()}
          onToggleNavigation={vi.fn()}
          scope={emptyScope}
        >
          <h1>Content</h1>
        </AuthenticatedShell>
      </MemoryRouter>,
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
    expect(screen.getByRole("status")).toHaveTextContent("Backend");
    expect(
      screen.getByRole("button", { name: "Alerts unavailable" }),
    ).toBeDisabled();
    expect(document.querySelector(".management-shell")).toHaveAttribute(
      "dir",
      "ltr",
    );
    expect(document.querySelectorAll("main")).toHaveLength(1);
    expect(document.querySelectorAll("h1")).toHaveLength(1);
    expect(document.getElementById("main-content")).toHaveFocus();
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

  it("hides the sidebar immediately and exposes a restore control", () => {
    const onToggleNavigation = vi.fn();
    const { rerender } = render(
      <MemoryRouter initialEntries={["/dashboard"]}>
        <AuthenticatedShell
          locale="en"
          navigationExpanded
          onToggleLocale={vi.fn()}
          onToggleNavigation={onToggleNavigation}
          scope={emptyScope}
        >
          <p>Content</p>
        </AuthenticatedShell>
      </MemoryRouter>,
    );

    fireEvent.click(screen.getByRole("button", { name: "Hide sidebar" }));
    expect(onToggleNavigation).toHaveBeenCalledOnce();
    expect(document.querySelector(".viewport-nuclear-blast")).toBeNull();

    rerender(
      <MemoryRouter initialEntries={["/dashboard"]}>
        <AuthenticatedShell
          locale="en"
          navigationExpanded={false}
          onToggleLocale={vi.fn()}
          onToggleNavigation={onToggleNavigation}
          scope={emptyScope}
        >
          <p>Content</p>
        </AuthenticatedShell>
      </MemoryRouter>,
    );

    expect(document.querySelector(".management-shell")).toHaveAttribute(
      "data-navigation",
      "collapsed",
    );
    expect(
      screen.getByRole("button", { name: "Show sidebar" }),
    ).toHaveAttribute("aria-expanded", "false");
    expect(document.querySelector(".desktop-sidebar")).not.toBeVisible();
    expect(
      screen.queryByRole("navigation", { name: "Desktop navigation" }),
    ).not.toBeInTheDocument();
  });

  it("shows a return link to the registered parent on embedded pages", () => {
    render(
      <MemoryRouter
        initialEntries={["/orders/00000000-0000-4000-8000-000000000001"]}
      >
        <AuthenticatedShell
          locale="en"
          navigationExpanded
          onToggleLocale={vi.fn()}
          onToggleNavigation={vi.fn()}
          scope={emptyScope}
        >
          <h1>Order detail</h1>
        </AuthenticatedShell>
      </MemoryRouter>,
    );

    expect(
      screen.getByRole("link", { name: "Return to parent page" }),
    ).toHaveAttribute("href", "/orders");
  });
});
