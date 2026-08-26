import {
  isPasswordResetNotice,
  navigateToLoginAfterPasswordReset,
} from "./auth-navigation-notice";
import { configureRouterNavigation } from "@routes/navigation";

it("hands reset success to login exactly once without URL data", () => {
  const navigate = vi.fn();
  configureRouterNavigation(navigate);
  navigateToLoginAfterPasswordReset();
  expect(navigate).toHaveBeenCalledWith("/auth/login", {
    state: { authNotice: "password-reset-complete" },
  });
  expect(isPasswordResetNotice({ authNotice: "password-reset-complete" })).toBe(
    true,
  );
  expect(isPasswordResetNotice(null)).toBe(false);
  configureRouterNavigation(null);
});
