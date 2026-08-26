import { classNames } from '@shared/ui/class-names';
import { Icon } from '@shared/ui/Icon/Icon';
import { IconButton } from '@shared/ui/IconButton/IconButton';

export type JobSearchFieldProps = {
  className?: string;
  clearLabel: string;
  label: string;
  onChange: (value: string) => void;
  onClear?: () => void;
  onSubmit?: (value: string) => void;
  placeholder?: string;
  value: string;
};

/**
 * Careers search with an accessible name and clear action (M-016).
 * Query values must stay non-PII allowlisted filters only.
 */
export function JobSearchField({
  className,
  clearLabel,
  label,
  onChange,
  onClear,
  onSubmit,
  placeholder,
  value,
}: JobSearchFieldProps) {
  return (
    <form
      className={classNames('job-search', className)}
      onSubmit={(event) => {
        event.preventDefault();
        onSubmit?.(value);
      }}
      role="search"
    >
      <div className="job-search__control m3-field__control-wrap">
        <Icon className="job-search__icon" decorative name="search" />
        <input
          aria-label={label}
          className="m3-field__control job-search__input"
          onChange={(event) => {
            onChange(event.target.value);
          }}
          placeholder={placeholder}
          type="search"
          value={value}
        />
        {value ? (
          <IconButton
            className="job-search__clear"
            label={clearLabel}
            onClick={() => {
              onClear?.();
              onChange('');
            }}
            purpose="clear"
            type="button"
            variant="standard"
          />
        ) : null}
        <span aria-hidden="true" className="m3-field__indicator" />
      </div>
    </form>
  );
}
