import { classNames } from '@shared/ui/class-names';

import { FieldShell } from './FieldShell';

import type { FieldSupportProps } from './field-types';

export type TopicOption = Readonly<{
  label: string;
  value: string;
  description?: string;
}>;

export type TopicPickerProps = FieldSupportProps & {
  name?: string;
  onChange?: (value: string) => void;
  options: readonly TopicOption[];
  value?: string;
};

/**
 * Contact topic picker as a radio group of tonal choices (M-007).
 * Values must come from approved contract/content — never invent topic codes here.
 */
export function TopicPicker({
  className,
  disabled,
  errorText,
  helperText,
  id,
  label,
  name,
  onChange,
  optional,
  options,
  value,
}: TopicPickerProps) {
  return (
    <FieldShell
      className={className}
      controlClassName="m3-field__control-wrap--topics"
      disabled={disabled}
      errorText={errorText}
      helperText={helperText}
      id={id}
      label={label}
      labelAsGroup
      optional={optional}
    >
      {({ controlId, describedBy, labelId }) => (
        <div
          aria-describedby={describedBy}
          aria-invalid={errorText ? true : undefined}
          aria-labelledby={labelId}
          className="m3-topic-picker"
          id={controlId}
          role="radiogroup"
        >
          {options.map((option) => {
            const optionId = `${controlId}-${option.value}`;
            const checked = value === option.value;
            return (
              <label
                className={classNames(
                  'm3-topic-picker__option',
                  'm3-state-layer',
                  checked && 'm3-topic-picker__option--selected',
                )}
                htmlFor={optionId}
                key={option.value}
              >
                <input
                  checked={checked}
                  className="m3-topic-picker__input"
                  disabled={disabled}
                  id={optionId}
                  name={name ?? controlId}
                  onChange={() => {
                    onChange?.(option.value);
                  }}
                  type="radio"
                  value={option.value}
                />
                <span className="m3-topic-picker__copy">
                  <span className="m3-topic-picker__title">{option.label}</span>
                  {option.description ? (
                    <span className="m3-topic-picker__description">{option.description}</span>
                  ) : null}
                </span>
              </label>
            );
          })}
        </div>
      )}
    </FieldShell>
  );
}
