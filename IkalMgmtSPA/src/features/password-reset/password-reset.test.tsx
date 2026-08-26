import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, it, vi } from "vitest";
import { MemoryRouter } from "react-router-dom";

import { HttpTransportError } from "@shared/api/client/transport-state";
import { PasswordResetPage } from "./PasswordResetPage";
import {
  adaptPasswordResetConfirmed,
  adaptPasswordResetRequested,
} from "./model";

it("adapts operation results without exposing backend entities", () => {
  expect(adaptPasswordResetRequested(true)).toEqual({
    stage: "receipt",
    neutralMessage: true,
  });
  expect(adaptPasswordResetConfirmed(true)).toEqual({
    stage: "completed",
    neutralMessage: true,
  });
});

it("requests and confirms reset without putting the token in a URL", async () => {
  const user = userEvent.setup();
  const requestReset = vi.fn().mockResolvedValue(true);
  const confirmReset = vi.fn().mockResolvedValue(true);
  const onCompleted = vi.fn();
  render(
    <MemoryRouter>
      <PasswordResetPage
        confirmReset={confirmReset}
        locale="en"
        onCompleted={onCompleted}
        requestReset={requestReset}
      />
    </MemoryRouter>,
  );
  await user.type(
    screen.getByLabelText("Email address"),
    "reset@example.invalid",
  );
  await user.click(
    screen.getByRole("button", { name: "Send recovery instructions" }),
  );
  expect(requestReset).toHaveBeenCalledWith("reset@example.invalid");
  await user.type(screen.getByLabelText("Recovery token"), "TEST_TOKEN");
  await user.click(screen.getByRole("button", { name: "Continue" }));
  await user.type(screen.getByLabelText("New password"), "TEST_PASSWORD");
  await user.type(screen.getByLabelText("Confirm password"), "TEST_PASSWORD");
  await user.click(screen.getByRole("button", { name: "Update password" }));
  expect(confirmReset).toHaveBeenCalledWith(
    "reset@example.invalid",
    "TEST_TOKEN",
    "TEST_PASSWORD",
  );
  expect(onCompleted).toHaveBeenCalledOnce();
  expect(screen.getByRole("status")).toHaveTextContent("Password updated");
}, 15_000);

it("renders Arabic RTL-compatible labels", () => {
  render(
    <PasswordResetPage
      confirmReset={vi.fn()}
      locale="ar"
      requestReset={vi.fn()}
    />,
  );
  expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent(
    "إعادة تعيين كلمة المرور",
  );
});

it("validates locally without calling the public action", async () => {
  const user = userEvent.setup();
  const requestReset = vi.fn();
  render(
    <PasswordResetPage
      confirmReset={vi.fn()}
      locale="en"
      requestReset={requestReset}
    />,
  );
  await user.click(
    screen.getByRole("button", { name: "Send recovery instructions" }),
  );
  expect(screen.getByRole("alert")).toHaveTextContent(
    "Check the required fields",
  );
  expect(requestReset).not.toHaveBeenCalled();
});

it.each([
  ["permission-denied", "Recovery is unavailable"],
  ["rate-limited", "Too many attempts"],
  ["offline", "No connection"],
  ["server-error", "recovery service is currently unavailable"],
] as const)("maps %s to stable safe copy", async (kind, expected) => {
  const user = userEvent.setup();
  render(
    <PasswordResetPage
      confirmReset={vi.fn()}
      locale="en"
      requestReset={vi.fn().mockRejectedValue(
        new HttpTransportError({
          kind,
          status: null,
          retryAt: null,
          apiError: null,
          meta: null,
          supportIds: {},
        }),
      )}
    />,
  );
  const identifier = screen.getByLabelText("Email address");
  await user.type(identifier, "preserved@example.invalid");
  await user.click(
    screen.getByRole("button", { name: "Send recovery instructions" }),
  );
  expect(await screen.findByRole("alert")).toHaveTextContent(expected);
  expect(identifier).toHaveValue("preserved@example.invalid");
});

it("clears token and password after a recoverable confirmation failure", async () => {
  const user = userEvent.setup();
  render(
    <PasswordResetPage
      confirmReset={vi.fn().mockRejectedValue(new Error("provider detail"))}
      locale="en"
      requestReset={vi.fn().mockResolvedValue(true)}
    />,
  );
  await user.type(
    screen.getByLabelText("Email address"),
    "reset@example.invalid",
  );
  await user.click(
    screen.getByRole("button", { name: "Send recovery instructions" }),
  );
  const token = screen.getByLabelText("Recovery token");
  await user.type(token, "TEST_TOKEN");
  await user.click(screen.getByRole("button", { name: "Continue" }));
  const passwordAfterContinue = screen.getByLabelText("New password");
  const confirmation = screen.getByLabelText("Confirm password");
  await user.type(passwordAfterContinue, "TEST_PASSWORD");
  await user.type(confirmation, "TEST_PASSWORD");
  await user.click(screen.getByRole("button", { name: "Update password" }));
  expect(await screen.findByRole("alert")).not.toHaveTextContent(
    "provider detail",
  );
  expect(passwordAfterContinue).toHaveValue("");
  expect(confirmation).toHaveValue("");
  expect(window.location.search).toBe("");
});
