import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, it, vi } from "vitest";

import { HttpTransportError } from "@shared/api/client/transport-state";
import { OtpPage } from "./OtpPage";
import { adaptOtpChallenge } from "./model";

const challenge = {
  verificationId: "00000000-0000-4000-8000-000000000001",
  expiresAt: "2030-01-01T12:00:00Z",
};

it("adapts the challenge without persistence entities", () => {
  expect(adaptOtpChallenge(challenge)).toEqual({
    ...challenge,
    maskedDestination: null,
    attemptsRemaining: null,
  });
});

it("honors Retry-After and disables repeated requests", async () => {
  const user = userEvent.setup();
  render(
    <OtpPage
      locale="en"
      requestChallenge={vi.fn().mockRejectedValue(
        new HttpTransportError({
          kind: "rate-limited",
          status: 429,
          retryAt: new Date(Date.now() + 60_000).toISOString(),
          apiError: null,
          meta: null,
          supportIds: {},
        }),
      )}
      verifyChallenge={vi.fn()}
    />,
  );
  await user.type(screen.getByLabelText("Saudi mobile"), "0551234567");
  await user.click(screen.getByRole("button", { name: "Send code" }));
  expect(await screen.findByRole("status")).toHaveTextContent("Try again in");
  expect(screen.getByRole("button", { name: "Send code" })).toBeDisabled();
});

it("uses one logical OTP field with paste and native backspace behavior", async () => {
  const user = userEvent.setup();
  render(
    <OtpPage
      locale="en"
      requestChallenge={vi.fn().mockResolvedValue({
        ...challenge,
        maskedDestination: "+966 5* *** **67",
      })}
      verifyChallenge={vi.fn()}
    />,
  );
  await user.type(screen.getByLabelText("Saudi mobile"), "0551234567");
  await user.click(screen.getByRole("button", { name: "Send code" }));
  const input = screen.getByLabelText("OTP code");
  await user.click(input);
  await user.paste("12a3456");
  expect(input).toHaveValue("123456");
  await user.keyboard("{Backspace}");
  expect(input).toHaveValue("12345");
  expect(screen.getByText("+966 5* *** **67")).toBeInTheDocument();
  expect(screen.getAllByLabelText("OTP code")).toHaveLength(1);
});

it("normalizes Saudi mobile, displays Riyadh expiry, and validates six digits", async () => {
  const user = userEvent.setup();
  const requestChallenge = vi.fn().mockResolvedValue(challenge);
  const verifyChallenge = vi.fn().mockResolvedValue(undefined);
  render(
    <OtpPage
      locale="en"
      requestChallenge={requestChallenge}
      verifyChallenge={verifyChallenge}
    />,
  );
  await user.type(screen.getByLabelText("Saudi mobile"), "055 123 4567");
  await user.click(screen.getByRole("button", { name: "Send code" }));
  expect(requestChallenge).toHaveBeenCalledWith("+966551234567");
  expect(screen.getByText(/Code expires:/u)).toBeInTheDocument();
  await user.type(screen.getByLabelText("OTP code"), "123");
  await user.click(screen.getByRole("button", { name: "Verify" }));
  expect(screen.getByRole("alert")).toHaveTextContent(
    "Check the entered value",
  );
  expect(verifyChallenge).not.toHaveBeenCalled();
});

it("renders Arabic labels", () => {
  render(
    <OtpPage
      locale="ar"
      requestChallenge={vi.fn()}
      verifyChallenge={vi.fn()}
    />,
  );
  expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent(
    "التحقق عبر واتساب",
  );
});
