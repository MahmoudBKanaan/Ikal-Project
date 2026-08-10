import { fireEvent, render, screen } from "@testing-library/react";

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

  it("animates before hiding the sidebar and exposes a restore control", async () => {
    vi.useFakeTimers();
    const onToggleNavigation = vi.fn();
    const { rerender } = render(
      <AuthenticatedShell
        locale="en"
        navigationExpanded
        onToggleLocale={vi.fn()}
        onToggleNavigation={onToggleNavigation}
        scope={emptyScope}
      >
        <p>Content</p>
      </AuthenticatedShell>,
    );

    fireEvent.click(screen.getByRole("button", { name: "Hide sidebar" }));
    expect(document.querySelector(".desktop-sidebar")).toHaveClass(
      "desktop-sidebar--detonating",
    );
    expect(onToggleNavigation).not.toHaveBeenCalled();
    expect(
      document.querySelector(".viewport-nuclear-blast"),
    ).toBeInTheDocument();
    await vi.advanceTimersByTimeAsync(950);
    expect(onToggleNavigation).toHaveBeenCalledOnce();

    rerender(
      <AuthenticatedShell
        locale="en"
        navigationExpanded={false}
        onToggleLocale={vi.fn()}
        onToggleNavigation={onToggleNavigation}
        scope={emptyScope}
      >
        <p>Content</p>
      </AuthenticatedShell>,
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
    vi.useRealTimers();
  });
});
