import { fireEvent, screen, within } from "@testing-library/react";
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
      tone: "security",
      reason: {
        required: true,
        minimumLength: 3,
        maximumLength: 500,
        placeholder: "Describe the action taken",
        helperText: "This note is audited.",
      },
      execute,
    });
    const dialog = screen.getByRole("dialog", { name: "Disable user" });
    expect(dialog).toBeVisible();
    expect(dialog).toHaveClass("confirmation-dialog");
    expect(dialog).toHaveAttribute("data-tone", "security");
    expect(screen.getByText("Scope: Ikal / Riyadh")).toBeVisible();
    expect(screen.getByText("This note is audited.")).toBeVisible();
    const reasonInput = screen.getByRole("textbox", { name: "Reason" });
    expect(reasonInput).toHaveAttribute("maxlength", "500");
    expect(reasonInput).toHaveAttribute(
      "placeholder",
      "Describe the action taken",
    );
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Confirm" }));
    expect(screen.getByRole("alert")).toBeVisible();
    expect(screen.getByRole("alert")).toHaveTextContent("at least 3");
    fireEvent.change(reasonInput, {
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
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
    fireEvent.change(screen.getByRole("textbox"), {
      target: { value: "Reviewed reason" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Continue" }));
    await expect(result).resolves.toBe("Reviewed reason");
  });

  it("renders a polished Material 3 text form with supporting content", async () => {
    const result = requestTextInput({
      title: "Customer-visible reply",
      consequence: "The customer will see this reply.",
      label: "Reply text",
      tone: "customer",
      icon: "↗",
      kind: "multiline",
      placeholder: "Write a clear response…",
      helperText: "Visible to the customer.",
      maximumLength: 4000,
      submitLabel: "Review reply",
      cancelLabel: "Cancel",
      required: true,
    });

    const dialog = screen.getByRole("dialog", {
      name: "Customer-visible reply",
    });
    expect(dialog).toHaveClass("confirmation-dialog", "text-input-dialog");
    expect(dialog).toHaveAttribute("data-input-tone", "customer");
    expect(screen.getByText("Visible to the customer.")).toBeVisible();
    const input = screen.getByRole("textbox", { name: "Reply text" });
    expect(input).toHaveClass("text-input-dialog__control--multiline");
    expect(input).toHaveAttribute("maxlength", "4000");
    expect(input).toHaveAttribute("placeholder", "Write a clear response…");
    expect(screen.getByText("0/4000")).toBeVisible();

    fireEvent.input(input, { target: { value: "A helpful reply" } });
    expect(screen.getByText("15/4000")).toBeVisible();
    fireEvent.click(screen.getByRole("button", { name: "Review reply" }));
    await expect(result).resolves.toBe("A helpful reply");
  });

  it("uses a single-line control for assignment identifiers", () => {
    void requestTextInput({
      title: "Assign complaint",
      consequence: "Choose the responsible user.",
      label: "Assignee user ID",
      kind: "single-line",
      tone: "assignment",
      inputDirection: "ltr",
      required: true,
    });

    const dialog = screen.getByRole("dialog", { name: "Assign complaint" });
    const input = within(dialog).getByRole("textbox", {
      name: "Assignee user ID",
    });
    expect(input).toBeInstanceOf(HTMLInputElement);
    expect(input).toHaveClass("text-input-dialog__control--single-line");
    expect(input).toHaveAttribute("dir", "ltr");
    fireEvent.click(within(dialog).getByRole("button", { name: "Cancel" }));
  });
});
