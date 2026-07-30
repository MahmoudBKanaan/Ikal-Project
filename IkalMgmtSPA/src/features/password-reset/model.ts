export type PasswordResetStage =
  "identify" | "receipt" | "new-password" | "completed";

export interface PasswordResetViewModel {
  readonly stage: PasswordResetStage;
  readonly neutralMessage: boolean;
}

export function adaptPasswordResetRequested(
  accepted: boolean,
): PasswordResetViewModel {
  if (!accepted) throw new TypeError("Password reset request was not accepted");
  return Object.freeze({ stage: "receipt", neutralMessage: true });
}

export function adaptPasswordResetConfirmed(
  confirmed: boolean,
): PasswordResetViewModel {
  if (!confirmed) throw new TypeError("Password reset was not confirmed");
  return Object.freeze({ stage: "completed", neutralMessage: true });
}
