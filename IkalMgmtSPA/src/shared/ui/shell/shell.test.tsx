import { fireEvent, render, screen, within } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";

import type { NavigationItem } from "@routes/navigation-catalog";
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
    expect(document.getElementById("main-content")).not.toHaveFocus();
    const hideSidebar = screen.getByRole("button", { name: "Hide sidebar" });
    expect(
      hideSidebar.querySelector(".sidebar-toggle-icon svg"),
    ).toBeInTheDocument();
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

  it("keeps navigation sections folded by default and lets each section expand", () => {
    const navigationItems = [
      navigationItem("customers", "/customers", "Customers", "People"),
      navigationItem(
        "blacklist",
        "/customers/blacklist",
        "Blacklist",
        "People",
      ),
      navigationItem("brands", "/brands", "Brands", "Management"),
    ] satisfies readonly NavigationItem[];

    render(
      <MemoryRouter initialEntries={["/customers/blacklist"]}>
        <AuthenticatedShell
          locale="en"
          navigationExpanded
          navigationItems={navigationItems}
          onToggleLocale={vi.fn()}
          onToggleNavigation={vi.fn()}
          scope={emptyScope}
        >
          <p>Content</p>
        </AuthenticatedShell>
      </MemoryRouter>,
    );

    const sidebar = screen.getByRole("complementary", {
      name: "Application sidebar",
    });
    const peopleToggle = within(sidebar).getByRole("button", {
      name: /People, expand section/i,
    });
    const blacklistLink = within(sidebar).getByRole("link", {
      name: "Blacklist",
      hidden: true,
    });

    expect(within(sidebar).queryByText("IFM")).not.toBeInTheDocument();
    expect(sidebar.querySelectorAll(".desktop-navigation-group")).toHaveLength(
      2,
    );
    for (const toggle of within(sidebar).getAllByRole("button", {
      name: /expand section/i,
    })) {
      expect(toggle).toHaveAttribute("aria-expanded", "false");
    }
    expect(peopleToggle.querySelector("svg")).toBeInTheDocument();
    expect(peopleToggle).toHaveAttribute("aria-expanded", "false");
    expect(blacklistLink).not.toBeVisible();

    fireEvent.click(peopleToggle);
    expect(peopleToggle).toHaveAttribute("aria-expanded", "true");
    expect(blacklistLink).toBeVisible();

    fireEvent.click(peopleToggle);
    expect(peopleToggle).toHaveAttribute("aria-expanded", "false");
    expect(blacklistLink).not.toBeVisible();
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

  it.each([
    ["/customers/blacklist", "Blacklist"],
    ["/brands/legal-entities", "Legal entities"],
    ["/brands/outlets", "Outlets"],
    ["/brands/kitchens", "Kitchens"],
  ])(
    "highlights only the most specific desktop route for %s",
    (path, label) => {
      const navigationItems = [
        navigationItem("customers", "/customers", "Customers", "People"),
        navigationItem(
          "blacklist",
          "/customers/blacklist",
          "Blacklist",
          "People",
        ),
        navigationItem("brands", "/brands", "Brands", "Management"),
        navigationItem(
          "legal-entities",
          "/brands/legal-entities",
          "Legal entities",
          "Management",
        ),
        navigationItem("outlets", "/brands/outlets", "Outlets", "Management"),
        navigationItem(
          "kitchens",
          "/brands/kitchens",
          "Kitchens",
          "Management",
        ),
      ] satisfies readonly NavigationItem[];

      render(
        <MemoryRouter initialEntries={[path]}>
          <AuthenticatedShell
            locale="en"
            navigationExpanded
            navigationItems={navigationItems}
            onToggleLocale={vi.fn()}
            onToggleNavigation={vi.fn()}
            scope={emptyScope}
          >
            <p>Content</p>
          </AuthenticatedShell>
        </MemoryRouter>,
      );

      const desktopNavigation = screen.getByRole("navigation", {
        name: "Desktop navigation",
      });
      const currentLinks = within(desktopNavigation).getAllByRole("link", {
        current: "page",
        hidden: true,
      });

      expect(currentLinks).toHaveLength(1);
      expect(currentLinks[0]).toHaveTextContent(label);
    },
  );
});

function navigationItem(
  id: string,
  path: string,
  label: string,
  group: string,
): NavigationItem {
  return {
    id,
    path,
    label: { ar: label, en: label },
    group: { ar: group, en: group },
    supportedScopes: [],
    breadcrumbs: { ar: [label], en: [label] },
  };
}
