export function UnderDevelopmentCard({
  locale,
  testId,
}: {
  readonly locale: "ar" | "en";
  readonly testId?: string;
}) {
  const ar = locale === "ar";
  return (
    <article className="md-card" data-testid={testId}>
      <h2>{ar ? "قيد التطوير" : "Under Development"}</h2>
      <p>
        {ar
          ? "هذه الصفحة قيد التطوير وستكون متاحة قريباً."
          : "This page is under development and will be available soon."}
      </p>
    </article>
  );
}

export default UnderDevelopmentCard;
