import type { GeneratedSchema } from "@shared/api/adapters/generated-operations";
import type { FormSchema } from "@shared/forms/schema";

export type PasswordResetRequestContract =
  GeneratedSchema<"PasswordResetRequest">;
export type PasswordResetConfirmContract =
  GeneratedSchema<"PasswordResetConfirmRequest">;

export const passwordResetRequestSchema = Object.freeze({
  email: Object.freeze({
    kind: "string",
    nullable: false,
    minimumCodePoints: 1,
    maximumCodePoints: 255,
    format: "email",
  }),
}) satisfies FormSchema<PasswordResetRequestContract>;

export const passwordResetConfirmSchema = Object.freeze({
  email: Object.freeze({
    kind: "string",
    nullable: false,
    minimumCodePoints: 1,
    maximumCodePoints: 254,
    format: "email",
  }),
  token: Object.freeze({
    kind: "string",
    nullable: false,
    minimumCodePoints: 1,
    maximumCodePoints: 512,
    normalize: false,
  }),
  newPassword: Object.freeze({
    kind: "string",
    nullable: false,
    minimumCodePoints: 8,
    maximumCodePoints: 1024,
    normalize: false,
  }),
}) satisfies FormSchema<PasswordResetConfirmContract>;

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
