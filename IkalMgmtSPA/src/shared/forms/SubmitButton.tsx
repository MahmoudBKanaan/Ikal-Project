export function SubmitButton({
  isSubmitting,
  idleLabel,
  submittingLabel,
}: {
  readonly isSubmitting: boolean;
  readonly idleLabel: string;
  readonly submittingLabel: string;
}) {
  return (
    <button
      aria-disabled={isSubmitting}
      aria-live="polite"
      disabled={isSubmitting}
      type="submit"
    >
      {isSubmitting ? submittingLabel : idleLabel}
    </button>
  );
}
