import { render, screen } from "@testing-library/react";
import axe from "axe-core";

import { App } from "./App";

describe("App", () => {
  it("announces the IFM foundation with disabled unimplemented destinations", async () => {
    render(<App />);

    expect(
      await screen.findByRole("heading", {
        name: "IFM application foundation",
      }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("navigation", { name: "التنقل على سطح المكتب" }),
    ).toBeInTheDocument();
    expect(
      screen
        .getAllByRole("button", { name: "الطلبات" })
        .every((button) => button.hasAttribute("disabled")),
    ).toBe(true);
  });

  it("has no automatically detectable accessibility violations", async () => {
    const { container } = render(<App />);
    await screen.findByRole("heading", {
      name: "IFM application foundation",
    });
    const result = await axe.run(container, {
      rules: {
        // jsdom has no canvas implementation; real contrast is enforced in Playwright.
        "color-contrast": { enabled: false },
      },
    });

    expect(result.violations, JSON.stringify(result.violations)).toHaveLength(
      0,
    );
  });
});
