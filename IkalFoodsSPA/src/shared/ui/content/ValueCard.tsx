import { Card } from '@shared/ui/Card/Card';
import { classNames } from '@shared/ui/class-names';
import { Icon } from '@shared/ui/Icon/Icon';

import type { IconName } from '@shared/ui/Icon/icon-registry';

export type ValueCardProps = {
  title: string;
  description?: string;
  /** Business-oriented icon from the approved registry only. */
  icon?: IconName;
  className?: string;
};

/**
 * Concise published value with understated business icon (M-014).
 */
export function ValueCard({
  className,
  description,
  icon = 'business',
  title,
}: ValueCardProps) {
  return (
    <Card className={classNames('value-card', className)} variant="tonal">
      <div className="value-card__icon" aria-hidden="true">
        <Icon decorative name={icon} />
      </div>
      <h3 className="value-card__title type-title-medium">{title}</h3>
      {description ? (
        <p className="value-card__description type-body-medium">{description}</p>
      ) : null}
    </Card>
  );
}
