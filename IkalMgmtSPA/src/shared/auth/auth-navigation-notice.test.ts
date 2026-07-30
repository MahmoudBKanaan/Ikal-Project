import {
  consumePasswordResetNotice,
  navigateToLoginAfterPasswordReset,
} from "./auth-navigation-notice";

it("hands reset success to login exactly once without URL data", () => {
  window.history.replaceState(null, "", "/auth/password-reset");
  navigateToLoginAfterPasswordReset();
  expect(window.location.pathname).toBe("/auth/login");
  expect(window.location.search).toBe("");
  expect(consumePasswordResetNotice()).toBe(true);
  expect(consumePasswordResetNotice()).toBe(false);
});
