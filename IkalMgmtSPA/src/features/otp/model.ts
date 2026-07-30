import { ApiContractError } from "@shared/api/contracts/api-response";

export interface OtpChallengeViewModel {
  readonly verificationId: string;
  readonly expiresAt: string;
  readonly maskedDestination: string | null;
  readonly attemptsRemaining: number | null;
}

export function adaptOtpChallenge(value: unknown): OtpChallengeViewModel {
  if (typeof value !== "object" || value === null) {
    throw new ApiContractError("OTP challenge must be an object");
  }
  const record = value as Record<string, unknown>;
  if (
    typeof record["verificationId"] !== "string" ||
    typeof record["expiresAt"] !== "string" ||
    Number.isNaN(Date.parse(record["expiresAt"]))
  ) {
    throw new ApiContractError("OTP challenge contract is invalid");
  }
  return Object.freeze({
    verificationId: record["verificationId"],
    expiresAt: record["expiresAt"],
    maskedDestination:
      typeof record["maskedDestination"] === "string"
        ? record["maskedDestination"]
        : null,
    attemptsRemaining:
      typeof record["attemptsRemaining"] === "number" &&
      Number.isSafeInteger(record["attemptsRemaining"]) &&
      record["attemptsRemaining"] >= 0
        ? record["attemptsRemaining"]
        : null,
  });
}
