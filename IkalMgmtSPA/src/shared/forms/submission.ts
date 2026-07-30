export type IdempotencyPolicy = "none" | "required";

export class FormSubmissionController<T> {
  private active: Promise<T> | null = null;

  get isSubmitting(): boolean {
    return this.active !== null;
  }

  submit(
    policy: IdempotencyPolicy,
    operation: (idempotencyKey: string | undefined) => Promise<T>,
  ): Promise<T> {
    if (this.active !== null) return this.active;
    const key = policy === "required" ? crypto.randomUUID() : undefined;
    this.active = operation(key).finally(() => {
      this.active = null;
    });
    return this.active;
  }
}
