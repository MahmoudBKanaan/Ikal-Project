export interface ErrorSummaryItem {
  readonly fieldId: string;
  readonly message: string;
}

export function ErrorSummary({
  title,
  errors,
}: {
  readonly title: string;
  readonly errors: readonly ErrorSummaryItem[];
}) {
  if (errors.length === 0) return null;
  return (
    <section
      aria-labelledby="error-summary-title"
      className="error-summary"
      role="alert"
    >
      <h2 id="error-summary-title">{title}</h2>
      <ul>
        {errors.map((error) => (
          <li key={error.fieldId}>
            <a href={`#${error.fieldId}`}>{error.message}</a>
          </li>
        ))}
      </ul>
    </section>
  );
}
