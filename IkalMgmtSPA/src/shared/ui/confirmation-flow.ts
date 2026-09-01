export interface ConfirmationRequest {
  readonly title: string;
  readonly consequence: string;
  readonly scope?: string;
  readonly tone?: "default" | "security";
  readonly confirmLabel?: string;
  readonly cancelLabel?: string;
  readonly submittingLabel?: string;
  readonly failureMessage?: string;
  readonly reason?: {
    readonly label?: string;
    readonly placeholder?: string;
    readonly helperText?: string;
    readonly required: boolean;
    readonly minimumLength?: number;
    readonly maximumLength?: number;
    readonly initialValue?: string;
    readonly validationMessage?: string;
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
  readonly kind?: "multiline" | "single-line";
  readonly tone?: "default" | "customer" | "internal" | "assignment";
  readonly icon?: string;
  readonly placeholder?: string;
  readonly helperText?: string;
  readonly maximumLength?: number;
  readonly inputDirection?: "auto" | "ltr" | "rtl";
  readonly submitLabel?: string;
  readonly cancelLabel?: string;
  readonly validationMessage?: string;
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
    dialog.className = "confirmation-dialog";
    dialog.dataset["tone"] = options.tone ?? "default";
    const form = document.createElement("form");
    form.className = "confirmation-dialog__form";
    form.method = "dialog";
    form.noValidate = true;
    const header = document.createElement("header");
    header.className = "confirmation-dialog__header";
    const icon = document.createElement("span");
    icon.className = "confirmation-dialog__icon";
    icon.setAttribute("aria-hidden", "true");
    icon.textContent = options.tone === "security" ? "!" : "✓";
    const title = document.createElement("h2");
    title.className = "confirmation-dialog__title";
    title.textContent = options.title;
    title.id = `confirmation-${crypto.randomUUID()}`;
    header.append(icon, title);
    dialog.setAttribute("aria-labelledby", title.id);
    const scope = document.createElement("p");
    scope.className = "confirmation-dialog__scope";
    scope.textContent = `Scope: ${options.scope ?? activeScopeLabel()}`;
    scope.dataset["confirmationScope"] = "true";
    const consequence = document.createElement("p");
    consequence.className = "confirmation-dialog__consequence";
    consequence.textContent = options.consequence;
    const validation = document.createElement("p");
    validation.className = "confirmation-dialog__validation";
    validation.id = `confirmation-validation-${crypto.randomUUID()}`;
    validation.setAttribute("role", "alert");
    validation.hidden = true;
    const status = document.createElement("p");
    status.className = "confirmation-dialog__status";
    status.setAttribute("role", "status");
    let reason: HTMLTextAreaElement | null = null;
    if (options.reason !== undefined) {
      const field = document.createElement("div");
      field.className = "confirmation-dialog__field";
      const label = document.createElement("label");
      label.className = "confirmation-dialog__field-label";
      label.textContent = options.reason.label ?? "Reason";
      reason = document.createElement("textarea");
      reason.className = "confirmation-dialog__textarea";
      reason.id = `confirmation-reason-${crypto.randomUUID()}`;
      label.htmlFor = reason.id;
      reason.name = "reason";
      reason.required = options.reason.required;
      reason.minLength = options.reason.minimumLength ?? 1;
      reason.maxLength = options.reason.maximumLength ?? 500;
      reason.rows = 5;
      reason.placeholder = options.reason.placeholder ?? "";
      reason.value = options.reason.initialValue ?? "";
      const supporting = document.createElement("span");
      supporting.className = "confirmation-dialog__supporting";
      supporting.id = `confirmation-supporting-${crypto.randomUUID()}`;
      reason.setAttribute("aria-describedby", supporting.id);
      reason.setAttribute("aria-errormessage", validation.id);
      const helper = document.createElement("span");
      helper.textContent = options.reason.helperText ?? "";
      const counter = document.createElement("span");
      counter.className = "confirmation-dialog__counter";
      const updateCounter = () => {
        counter.textContent = `${String(reason?.value.length ?? 0)}/${String(reason?.maxLength ?? 500)}`;
      };
      reason.addEventListener("input", updateCounter);
      updateCounter();
      supporting.append(helper, counter);
      field.append(label, reason, supporting);
      form.append(header, scope, consequence, field, validation, status);
    } else {
      form.append(header, scope, consequence, validation, status);
    }
    const actions = document.createElement("div");
    actions.className = "confirmation-dialog__actions";
    const cancel = button(options.cancelLabel ?? "Cancel", "button");
    cancel.className =
      "confirmation-dialog__button confirmation-dialog__button--cancel";
    const confirm = button(options.confirmLabel ?? "Confirm", "submit");
    confirm.className =
      "confirmation-dialog__button confirmation-dialog__button--confirm";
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
        validation.textContent =
          options.reason.validationMessage ??
          `Reason must contain at least ${String(minimum)} character${minimum === 1 ? "" : "s"}.`;
        validation.hidden = false;
        reason?.focus();
        return;
      }
      validation.textContent = "";
      validation.hidden = true;
      cancel.disabled = true;
      confirm.disabled = true;
      confirm.setAttribute("aria-busy", "true");
      status.textContent = options.submittingLabel ?? "Submitting…";
      void (options.execute?.(reasonValue) ?? Promise.resolve()).then(
        () => {
          finish(true);
        },
        () => {
          status.textContent = "";
          validation.textContent =
            options.failureMessage ??
            "The action could not be completed. Review the latest data and try again.";
          validation.hidden = false;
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
    dialog.className = "confirmation-dialog text-input-dialog";
    dialog.dataset["inputTone"] = options.tone ?? "default";
    const form = document.createElement("form");
    form.className = "confirmation-dialog__form text-input-dialog__form";
    form.noValidate = true;
    const header = document.createElement("header");
    header.className = "confirmation-dialog__header";
    const icon = document.createElement("span");
    icon.className = "confirmation-dialog__icon text-input-dialog__icon";
    icon.setAttribute("aria-hidden", "true");
    icon.textContent = options.icon ?? "✎";
    const title = document.createElement("h2");
    title.className = "confirmation-dialog__title";
    title.textContent = options.title;
    title.id = `input-${crypto.randomUUID()}`;
    header.append(icon, title);
    dialog.setAttribute("aria-labelledby", title.id);
    const scope = document.createElement("p");
    scope.className = "confirmation-dialog__scope";
    scope.textContent = `Scope: ${options.scope ?? activeScopeLabel()}`;
    const consequence = document.createElement("p");
    consequence.className = "confirmation-dialog__consequence";
    consequence.textContent = options.consequence;
    const field = document.createElement("div");
    field.className = "confirmation-dialog__field text-input-dialog__field";
    const label = document.createElement("label");
    label.className = "confirmation-dialog__field-label";
    label.textContent = options.label;
    const input =
      options.kind === "single-line"
        ? document.createElement("input")
        : document.createElement("textarea");
    input.className = `confirmation-dialog__textarea text-input-dialog__control text-input-dialog__control--${options.kind ?? "multiline"}`;
    input.id = `text-input-${crypto.randomUUID()}`;
    input.name = "value";
    input.required = options.required ?? true;
    input.value = options.initialValue ?? initialValue;
    input.placeholder = options.placeholder ?? "";
    input.dir = options.inputDirection ?? "auto";
    if (options.maximumLength !== undefined) {
      input.maxLength = options.maximumLength;
    }
    if (input instanceof HTMLTextAreaElement) input.rows = 6;
    label.htmlFor = input.id;
    const supporting = document.createElement("span");
    supporting.className = "confirmation-dialog__supporting";
    supporting.id = `text-input-supporting-${crypto.randomUUID()}`;
    const helper = document.createElement("span");
    helper.textContent = options.helperText ?? "";
    const counter = document.createElement("span");
    counter.className = "confirmation-dialog__counter";
    const updateCounter = () => {
      counter.textContent =
        options.maximumLength === undefined
          ? ""
          : `${String(input.value.length)}/${String(options.maximumLength)}`;
    };
    input.addEventListener("input", updateCounter);
    updateCounter();
    supporting.append(helper, counter);
    input.setAttribute("aria-describedby", supporting.id);
    const validation = document.createElement("p");
    validation.className = "confirmation-dialog__validation";
    validation.id = `text-input-validation-${crypto.randomUUID()}`;
    validation.setAttribute("role", "alert");
    validation.hidden = true;
    input.setAttribute("aria-errormessage", validation.id);
    const actions = document.createElement("div");
    actions.className = "confirmation-dialog__actions";
    const cancel = button(options.cancelLabel ?? "Cancel", "button");
    cancel.className =
      "confirmation-dialog__button confirmation-dialog__button--cancel";
    const submit = button(options.submitLabel ?? "Continue", "submit");
    submit.className =
      "confirmation-dialog__button confirmation-dialog__button--confirm";
    actions.append(cancel, submit);
    field.append(label, input, supporting);
    form.append(header, scope, consequence, field, validation, actions);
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
        validation.textContent =
          options.validationMessage ?? "A value is required.";
        validation.hidden = false;
        input.focus();
        return;
      }
      finish(value);
    });
    showDialog(dialog);
    input.focus();
  });
}
