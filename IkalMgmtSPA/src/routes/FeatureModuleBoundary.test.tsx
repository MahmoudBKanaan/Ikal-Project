import { lazy } from "react";
import { render, screen } from "@testing-library/react";
import { FeatureModuleBoundary } from "./FeatureModuleBoundary";

describe("feature module boundary", () => {
  it("contains a lazy feature failure locally", async () => {
    const consoleError = vi
      .spyOn(console, "error")
      .mockImplementation(() => undefined);
    const BrokenFeature = lazy(() =>
      Promise.resolve({
        default: () => {
          throw new Error("private feature detail");
        },
      }),
    );
    render(
      <FeatureModuleBoundary routeKey="broken">
        <BrokenFeature />
      </FeatureModuleBoundary>,
    );
    expect(
      await screen.findByRole("heading", { name: "Page unavailable" }),
    ).toBeInTheDocument();
    expect(
      screen.queryByText("private feature detail"),
    ).not.toBeInTheDocument();
    consoleError.mockRestore();
  });
});
