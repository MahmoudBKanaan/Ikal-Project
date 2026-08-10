import { classNames } from '@shared/ui/class-names';
import { useId } from 'react';

import { Switch } from './Switch';

import type { ReactNode } from 'react';

export type ConsentCategoryProps = {
  checked: boolean;
  className?: string;
  description: ReactNode;
  /** Essential categories are locked on and cannot be toggled off. */
  essential?: boolean;
  label: ReactNode;
  onCheckedChange?: (checked: boolean) => void;
};

/**
 * Cookie/consent category card with locked Essential or optional switch (M-008).
 * Optional categories remain off by default unless the parent passes checked.
 */
export function ConsentCategory({
  checked,
  className,
  description,
  essential = false,
  label,
  onCheckedChange,
}: ConsentCategoryProps) {
  const id = useId();

  return (
    <section
      className={classNames(
        'm3-consent-category',
        essential && 'm3-consent-category--essential',
        className,
      )}
      data-essential={essential || undefined}
    >
      {essential ? (
        <div className="m3-consent-category__row">
          <div className="m3-consent-category__copy">
            <h3 className="m3-consent-category__title type-title-small" id={`${id}-title`}>
              {label}
            </h3>
            <p className="m3-consent-category__description" id={`${id}-description`}>
              {description}
            </p>
          </div>
          <span aria-labelledby={`${id}-title`} className="m3-consent-category__locked">
            Always on
          </span>
        </div>
      ) : (
        <Switch
          checked={checked}
          description={description}
          label={label}
          onCheckedChange={onCheckedChange}
        />
      )}
    </section>
  );
}
