import { classNames } from '@shared/ui/class-names';
import { Icon } from '@shared/ui/Icon/Icon';
import { IconButton } from '@shared/ui/IconButton/IconButton';
import { useId } from 'react';

export type FAQSearchProps = {
  className?: string;
  clearLabel: string;
  label: string;
  onChange: (value: string) => void;
  onClear?: () => void;
  placeholder?: string;
  value: string;
};

/** Localized FAQ search with clear (M-019). */
export function FAQSearch({
  className,
  clearLabel,
  label,
  onChange,
  onClear,
  placeholder,
  value,
}: FAQSearchProps) {
  const id = useId();

  return (
    <div className={classNames('faq-search', className)} role="search">
      <label className="m3-field__label" htmlFor={id}>
        {label}
      </label>
      <div className="faq-search__control m3-field__control-wrap">
        <Icon className="faq-search__icon" decorative name="search" />
        <input
          className="m3-field__control faq-search__input"
          id={id}
          onChange={(event) => {
            onChange(event.target.value);
          }}
          placeholder={placeholder}
          type="search"
          value={value}
        />
        {value ? (
          <IconButton
            className="faq-search__clear"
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
    </div>
  );
}
