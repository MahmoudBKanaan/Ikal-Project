import { fireEvent, screen } from "@testing-library/react";
import { requestConfirmation, requestTextInput } from "./confirmation-flow";

describe("accessible confirmation flow", () => {
  it("shows scope, consequence, validates reason, and owns submission state", async () => {
    let finish!: () => void;
    const execute = vi.fn(
      () =>
        new Promise<void>((resolve) => {
          finish = resolve;
        }),
    );
    const result = requestConfirmation({
      title: "Disable user",
      consequence: "The user will immediately lose access.",
      scope: "Ikal / Riyadh",
      reason: { required: true, minimumLength: 3 },
      execute,
    });
    expect(screen.getByRole("dialog", { name: "Disable user" })).toBeVisible();
    expect(screen.getByText("Scope: Ikal / Riyadh")).toBeVisible();
    fireEvent.click(screen.getByRole("button", { name: "Confirm" }));
    expect(screen.getByRole("alert")).toHaveTextContent("at least 3");
    fireEvent.change(screen.getByRole("textbox", { name: "Reason" }), {
      target: { value: "Access removed" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Confirm" }));
    expect(screen.getByRole("status")).toHaveTextContent("Submitting");
    expect(screen.getByRole("button", { name: "Confirm" })).toBeDisabled();
    finish();
    await expect(result).resolves.toBe(true);
    expect(execute).toHaveBeenCalledWith("Access removed");
  });

  it("collects text without a blocking browser prompt", async () => {
    const result = requestTextInput("Deactivation reason", "Initial");
    fireEvent.change(screen.getByRole("textbox"), {
      target: { value: "Reviewed reason" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Continue" }));
    await expect(result).resolves.toBe("Reviewed reason");
  });
});
