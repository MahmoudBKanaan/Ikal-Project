import { BidiText } from '@shared/i18n/BidiText';
import { Button } from '@shared/ui/Button/Button';
import { Card } from '@shared/ui/Card/Card';
import { classNames } from '@shared/ui/class-names';

export type ApplicationReviewField = Readonly<{
  id: string;
  label: string;
  value: string;
  /** Masked or plain display; never put secrets here. */
  kind?: 'text' | 'email' | 'phone' | 'filename';
  onEdit?: () => void;
  editLabel?: string;
}>;

export type ApplicationReviewProps = {
  className?: string;
  fields: readonly ApplicationReviewField[];
  jobTitle: string;
  title: string;
  cvStatusLabel?: string;
  cvFileName?: string | null;
};

/**
 * Review summary with edit links and CV readiness (M-017).
 * Contact values may be partially masked by the parent before passing `value`.
 */
export function ApplicationReview({
  className,
  cvFileName,
  cvStatusLabel,
  fields,
  jobTitle,
  title,
}: ApplicationReviewProps) {
  return (
    <Card className={classNames('application-review', className)} variant="tonal">
      <h2 className="application-review__title type-title-large">{title}</h2>
      <p className="application-review__job type-body-large">{jobTitle}</p>
      <dl className="application-review__list">
        {fields.map((field) => (
          <div className="application-review__row" key={field.id}>
            <dt className="type-label-large">{field.label}</dt>
            <dd
              className={classNames(
                'application-review__value',
                field.onEdit && field.editLabel && 'application-review__value--editable',
              )}
            >
              <span className="application-review__content type-body-medium">
                {field.kind === 'email' || field.kind === 'phone' || field.kind === 'filename' ? (
                  <BidiText kind={field.kind}>{field.value}</BidiText>
                ) : (
                  field.value
                )}
              </span>
              {field.onEdit && field.editLabel ? (
                <Button onClick={field.onEdit} type="button" variant="text">
                  {field.editLabel}
                </Button>
              ) : null}
            </dd>
          </div>
        ))}
        {cvStatusLabel || cvFileName ? (
          <div className="application-review__row">
            <dt className="type-label-large">CV</dt>
            <dd className="application-review__value type-body-medium">
              {cvFileName ? <BidiText kind="filename">{cvFileName}</BidiText> : null}
              {cvStatusLabel ? <span> — {cvStatusLabel}</span> : null}
            </dd>
          </div>
        ) : null}
      </dl>
    </Card>
  );
}
