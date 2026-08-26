export interface ConfirmationRequest {
  readonly title: string;
  readonly consequence: string;
  readonly scope?: string;
  readonly confirmLabel?: string;
  readonly cancelLabel?: string;
  readonly reason?: {
    readonly label?: string;
    readonly required: boolean;
    readonly minimumLength?: number;
    readonly initialValue?: string;
  };
  readonly execute?: (reason: string) => Promise<void>;
}

export interface TextInputRequest {
  readonly title: string;
  readonly consequence: string;
  readonly label: string;
  readonly scope?: string;
  readonly initialValue?: string;
  readonly required?: boolean;
}

function activeScopeLabel(): string {
  const label = document
    .querySelector<HTMLElement>("[data-active-scope-label]")
    ?.textContent.trim();
  return label === undefined || label.length === 0
    ? "Current authorized scope"
    : label;
}

function showDialog(dialog: HTMLDialogElement): void {
  document.body.append(dialog);
  if (typeof dialog.showModal === "function") dialog.showModal();
  else dialog.setAttribute("open", "");
}

function button(label: string, type: "button" | "submit"): HTMLButtonElement {
  const element = document.createElement("button");
  element.type = type;
  element.textContent = label;
  return element;
}

/**
 * Accessible, promise-based replacement for window.confirm.
 * If execute is provided, the dialog owns validation and submission state and
 * remains open when the operation fails.
 */
export function requestConfirmation(
  request: ConfirmationRequest | string,
): Promise<boolean> {
  const options: ConfirmationRequest =
    typeof request === "string"
      ? { title: "Confirm action", consequence: request }
      : request;
  return new Promise<boolean>((resolve) => {
    const returnFocus = document.activeElement as HTMLElement | null;
    const dialog = document.createElement("dialog");
    const form = document.createElement("form");
    form.method = "dialog";
    form.noValidate = true;
    const title = document.createElement("h2");
    title.textContent = options.title;
    title.id = `confirmation-${crypto.randomUUID()}`;
    dialog.setAttribute("aria-labelledby", title.id);
    const scope = document.createElement("p");
    scope.textContent = `Scope: ${options.scope ?? activeScopeLabel()}`;
    scope.dataset["confirmationScope"] = "true";
    const consequence = document.createElement("p");
    consequence.textContent = options.consequence;
    const validation = document.createElement("p");
    validation.setAttribute("role", "alert");
    const status = document.createElement("p");
    status.setAttribute("role", "status");
    let reason: HTMLTextAreaElement | null = null;
    if (options.reason !== undefined) {
      const label = document.createElement("label");
      label.textContent = options.reason.label ?? "Reason";
      reason = document.createElement("textarea");
      reason.name = "reason";
      reason.required = options.reason.required;
      reason.minLength = options.reason.minimumLength ?? 1;
      reason.value = options.reason.initialValue ?? "";
      label.append(reason);
      form.append(title, scope, consequence, label, validation, status);
    } else {
      form.append(title, scope, consequence, validation, status);
    }
    const actions = document.createElement("div");
    const cancel = button(options.cancelLabel ?? "Cancel", "button");
    const confirm = button(options.confirmLabel ?? "Confirm", "submit");
    actions.append(cancel, confirm);
    form.append(actions);
    dialog.append(form);
    let settled = false;
    const finish = (result: boolean) => {
      if (settled) return;
      settled = true;
      if (typeof dialog.close === "function") dialog.close();
      else dialog.removeAttribute("open");
      dialog.remove();
      returnFocus?.focus();
      resolve(result);
    };
    cancel.addEventListener("click", () => {
      finish(false);
    });
    dialog.addEventListener("cancel", (event) => {
      event.preventDefault();
      finish(false);
    });
    form.addEventListener("submit", (event) => {
      event.preventDefault();
      const reasonValue = reason?.value.trim() ?? "";
      const minimum = options.reason?.minimumLength ?? 1;
      if (options.reason?.required === true && reasonValue.length < minimum) {
        validation.textContent = `Reason must contain at least ${String(minimum)} character${minimum === 1 ? "" : "s"}.`;
        reason?.focus();
        return;
      }
      validation.textContent = "";
      cancel.disabled = true;
      confirm.disabled = true;
      confirm.setAttribute("aria-busy", "true");
      status.textContent = "Submitting…";
      void (options.execute?.(reasonValue) ?? Promise.resolve()).then(
        () => {
          finish(true);
        },
        () => {
          status.textContent = "";
          validation.textContent =
            "The action could not be completed. Review the latest data and try again.";
          cancel.disabled = false;
          confirm.disabled = false;
          confirm.removeAttribute("aria-busy");
        },
      );
    });
    showDialog(dialog);
    (reason ?? confirm).focus();
  });
}

/** Accessible replacement for window.prompt used by legacy edit actions. */
export function requestTextInput(
  request: TextInputRequest | string,
  initialValue = "",
): Promise<string | null> {
  const options: TextInputRequest =
    typeof request === "string"
      ? {
          title: "Provide information",
          consequence: request,
          label: request,
          initialValue,
          required: true,
        }
      : request;
  return new Promise<string | null>((resolve) => {
    const returnFocus = document.activeElement as HTMLElement | null;
    const dialog = document.createElement("dialog");
    const form = document.createElement("form");
    form.noValidate = true;
    const title = document.createElement("h2");
    title.textContent = options.title;
    title.id = `input-${crypto.randomUUID()}`;
    dialog.setAttribute("aria-labelledby", title.id);
    const scope = document.createElement("p");
    scope.textContent = `Scope: ${options.scope ?? activeScopeLabel()}`;
    const consequence = document.createElement("p");
    consequence.textContent = options.consequence;
    const label = document.createElement("label");
    label.textContent = options.label;
    const input = document.createElement("textarea");
    input.required = options.required ?? true;
    input.value = options.initialValue ?? initialValue;
    label.append(input);
    const validation = document.createElement("p");
    validation.setAttribute("role", "alert");
    const actions = document.createElement("div");
    const cancel = button("Cancel", "button");
    const submit = button("Continue", "submit");
    actions.append(cancel, submit);
    form.append(title, scope, consequence, label, validation, actions);
    dialog.append(form);
    let settled = false;
    const finish = (value: string | null) => {
      if (settled) return;
      settled = true;
      if (typeof dialog.close === "function") dialog.close();
      else dialog.removeAttribute("open");
      dialog.remove();
      returnFocus?.focus();
      resolve(value);
    };
    cancel.addEventListener("click", () => {
      finish(null);
    });
    dialog.addEventListener("cancel", (event) => {
      event.preventDefault();
      finish(null);
    });
    form.addEventListener("submit", (event) => {
      event.preventDefault();
      const value = input.value.trim();
      if ((options.required ?? true) && value.length === 0) {
        validation.textContent = "A value is required.";
        input.focus();
        return;
      }
      finish(value);
    });
    showDialog(dialog);
    input.focus();
  });
}
