import { render, screen } from "@testing-library/react";

import { ErrorSummary } from "@shared/ui/ErrorSummary";

import {
  compareConflictVersions,
  createOptimisticConflict,
  prepareConflictReapplication,
  reapplyConflictChanges,
} from "./conflict";
import { recoverFormValues } from "./recovery";
import { validateForm, type FormSchema } from "./schema";
import { mapServerFormErrors } from "./server-errors";
import { SchemaFormWorkflow } from "./form-workflow";
import { FormSubmissionController } from "./submission";
import { SubmitButton } from "./SubmitButton";
import { shouldAllowNavigation } from "./unsaved-changes";

interface ExampleForm extends Record<string, string | boolean | null> {
  nameAr: string;
  status: string | null;
  active: boolean;
}

const schema: FormSchema<ExampleForm> = {
  nameAr: { kind: "string", nullable: false, maximumCodePoints: 10 },
  status: {
    kind: "enum",
    nullable: true,
    values: ["SERVER_ACTIVE", "SERVER_INACTIVE"],
  },
  active: { kind: "boolean", nullable: false },
};

describe("form foundation", () => {
  it("normalizes Unicode and validates nullable, enum, and backend field names", () => {
    expect(
      validateForm(schema, {
        nameAr: "  اسم   عربي ",
        status: "SERVER_ACTIVE",
        active: true,
      }),
    ).toEqual({
      success: true,
      values: {
        nameAr: "اسم عربي",
        status: "SERVER_ACTIVE",
        active: true,
      },
      errors: {},
    });
    expect(
      validateForm(schema, {
        nameAr: "اسم",
        status: "HARDCODED_OPTION",
        active: true,
      }).errors["status"],
    ).toContain("server contract");
    expect(
      validateForm(schema, {
        nameAr: " \u2003 ",
        status: null,
        active: true,
      }).errors["nameAr"],
    ).toBe("This field is required.");
  });

  it("drives summaries, server binding, and recoverable drafts from one schema", () => {
    const workflow = new SchemaFormWorkflow({
      schema,
      fieldIds: { nameAr: "name-ar", status: "status", active: "active" },
      recovery: { nameAr: "safe", status: "safe", active: "safe" },
    });
    const invalid = workflow.validate({
      nameAr: "",
      status: "INVALID",
      active: true,
    });
    expect(invalid.success).toBe(false);
    if (invalid.success) throw new Error("Expected validation failure");
    expect(invalid.presentation.summary).toEqual([
      { fieldId: "name-ar", message: "This field is required." },
      {
        fieldId: "status",
        message: "Select a value supplied by the server contract.",
      },
    ]);
    expect(
      workflow.bindServerErrors(
        {
          code: "validation.failed",
          message: "Check fields",
          messageAr: "تحقق من الحقول",
          details: [],
          fieldErrors: [
            {
              field: "nameAr",
              code: "required",
              message: "Required",
              rejectedValue: null,
            },
          ],
        },
        "en",
      ).summary,
    ).toEqual([{ fieldId: "name-ar", message: "This value is required." }]);
    expect(
      workflow.preserveDraft({ nameAr: "مسودة", status: null, active: true }),
    ).toEqual({ nameAr: "مسودة", status: null, active: true });
    workflow.clearDraft();
    expect(workflow.recoverDraft()).toEqual({});
  });

  it("maps known 422 fields to controls and an accessible summary", () => {
    const mapped = mapServerFormErrors(
      {
        code: "validation.failed",
        message: "Check fields",
        messageAr: "تحقق من الحقول",
        details: [],
        fieldErrors: [
          {
            field: "nameAr",
            code: "required",
            message: "Arabic name is required",
            rejectedValue: null,
          },
        ],
      },
      "en",
      { nameAr: "name-ar" },
    );
    render(<ErrorSummary errors={mapped.summary} title="Fix errors" />);
    expect(screen.getByRole("alert")).toBeInTheDocument();
    expect(screen.getByRole("link")).toHaveAttribute("href", "#name-ar");
    expect(mapped.fields["nameAr"]).toBe("This value is required.");
  });

  it("keeps safe values while clearing passwords and one-time tokens", () => {
    expect(
      recoverFormValues(
        { name: "Safe text", password: "secret", otp: "123456" },
        { name: "safe", password: "secret", otp: "one-time-token" },
      ),
    ).toEqual({ name: "Safe text" });
  });

  it("deduplicates submissions and generates keys only when required", async () => {
    const controller = new FormSubmissionController<string>();
    let resolve!: (value: string) => void;
    const receivedKeys: (string | undefined)[] = [];
    const operation = vi.fn(
      (key: string | undefined) =>
        new Promise<string>((done) => {
          receivedKeys.push(key);
          resolve = done;
        }),
    );
    const first = controller.submit("required", operation);
    const duplicate = controller.submit("required", operation);
    expect(first).toBe(duplicate);
    expect(controller.isSubmitting).toBe(true);
    expect(operation).toHaveBeenCalledTimes(1);
    expect(operation.mock.calls[0]?.[0]).toMatch(
      /^[0-9a-f]{8}-[0-9a-f-]{27}$/u,
    );
    expect(receivedKeys).toHaveLength(1);
    resolve("saved");
    await expect(first).resolves.toBe("saved");
    expect(controller.isSubmitting).toBe(false);
  });

  it("announces submission and stops duplicate button activation", () => {
    render(
      <SubmitButton idleLabel="Save" isSubmitting submittingLabel="Saving…" />,
    );
    expect(screen.getByRole("button", { name: "Saving…" })).toBeDisabled();
  });

  it("releases dirty navigation guards after successful save", () => {
    const confirmDiscard = vi.fn(() => false);
    expect(shouldAllowNavigation(true, confirmDiscard)).toBe(false);
    expect(shouldAllowNavigation(false, confirmDiscard)).toBe(true);
    expect(confirmDiscard).toHaveBeenCalledTimes(1);
  });

  it("compares stale data and reapplies only explicitly selected fields", () => {
    const attempted = { name: "Mine", status: "DRAFT", version: 4 };
    const latest = { name: "Server", status: "ACTIVE", version: 5 };
    expect(
      compareConflictVersions(attempted, latest, ["name", "status"]),
    ).toHaveLength(2);
    expect(reapplyConflictChanges(latest, attempted, ["name"])).toEqual({
      name: "Mine",
      status: "ACTIVE",
      version: 5,
    });
    const conflict = createOptimisticConflict(attempted, latest, [
      "name",
      "status",
    ]);
    expect(conflict.draft).toEqual(attempted);
    expect(() => prepareConflictReapplication(conflict, [])).toThrow(
      "explicitly selected",
    );
    expect(prepareConflictReapplication(conflict, ["name"])).toMatchObject({
      status: "ready-for-explicit-submit",
      draft: { name: "Mine", status: "ACTIVE", version: 5 },
    });
  });
});
