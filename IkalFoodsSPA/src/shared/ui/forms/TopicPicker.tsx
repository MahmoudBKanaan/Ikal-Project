import { classNames } from '@shared/ui/class-names';
import { useEffect, useRef, useState } from 'react';

import { FieldShell } from './FieldShell';

import type { FieldSupportProps } from './field-types';

export type TopicOption = Readonly<{
  label: string;
  value: string;
  description?: string;
}>;

export type TopicPickerProps = FieldSupportProps & {
  expandable?: boolean;
  name?: string;
  onChange?: (value: string) => void;
  options: readonly TopicOption[];
  placeholder?: string;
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
  expandable = false,
  helperText,
  id,
  label,
  name,
  onChange,
  optional,
  options,
  placeholder,
  value,
}: TopicPickerProps) {
  const [menuOpen, setMenuOpen] = useState(false);
  const menuRootRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const optionRefs = useRef<(HTMLButtonElement | null)[]>([]);
  const selectedOption = options.find((option) => option.value === value);

  useEffect(() => {
    if (!menuOpen) return undefined;

    const closeOnOutsidePointer = (event: PointerEvent) => {
      if (!menuRootRef.current?.contains(event.target as Node)) setMenuOpen(false);
    };
    document.addEventListener('pointerdown', closeOnOutsidePointer);
    return () => {
      document.removeEventListener('pointerdown', closeOnOutsidePointer);
    };
  }, [menuOpen]);

  const focusOption = (index: number) => {
    const optionCount = options.length;
    if (optionCount === 0) return;
    const wrappedIndex = (index + optionCount) % optionCount;
    optionRefs.current[wrappedIndex]?.focus();
  };

  const openAndFocus = (index: number) => {
    setMenuOpen(true);
    window.requestAnimationFrame(() => {
      focusOption(index);
    });
  };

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
      {({ controlId, describedBy, labelId }) =>
        expandable ? (
          <div className="m3-topic-picker__select-wrap" ref={menuRootRef}>
            <input disabled={disabled} name={name ?? controlId} type="hidden" value={value ?? ''} />
            <button
              aria-controls={`${controlId}-menu`}
              aria-describedby={describedBy}
              aria-expanded={menuOpen}
              aria-haspopup="listbox"
              aria-invalid={errorText ? true : undefined}
              aria-labelledby={labelId}
              className="m3-topic-picker__trigger m3-state-layer"
              disabled={disabled}
              id={controlId}
              onClick={() => {
                if (menuOpen) {
                  setMenuOpen(false);
                } else {
                  openAndFocus(
                    Math.max(
                      0,
                      options.findIndex((option) => option.value === value),
                    ),
                  );
                }
              }}
              onKeyDown={(event) => {
                if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
                  event.preventDefault();
                  const selectedIndex = options.findIndex((option) => option.value === value);
                  openAndFocus(
                    event.key === 'ArrowUp'
                      ? selectedIndex >= 0
                        ? selectedIndex
                        : options.length - 1
                      : Math.max(0, selectedIndex),
                  );
                }
              }}
              ref={triggerRef}
              role="combobox"
              type="button"
            >
              <span>{selectedOption?.label ?? placeholder ?? label}</span>
              <span aria-hidden="true" className="m3-topic-picker__expand-icon" />
            </button>
            {menuOpen ? (
              <div
                aria-labelledby={labelId}
                className="m3-topic-picker__menu"
                id={`${controlId}-menu`}
                role="listbox"
              >
                {options.map((option, index) => {
                  const selected = option.value === value;
                  return (
                    <button
                      aria-selected={selected}
                      className={classNames(
                        'm3-topic-picker__option',
                        'm3-state-layer',
                        selected && 'm3-topic-picker__option--selected',
                      )}
                      key={option.value}
                      onClick={() => {
                        onChange?.(option.value);
                        setMenuOpen(false);
                        triggerRef.current?.focus();
                      }}
                      onKeyDown={(event) => {
                        if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
                          event.preventDefault();
                          focusOption(index + (event.key === 'ArrowDown' ? 1 : -1));
                        } else if (event.key === 'Home' || event.key === 'End') {
                          event.preventDefault();
                          focusOption(event.key === 'Home' ? 0 : options.length - 1);
                        } else if (event.key === 'Escape') {
                          event.preventDefault();
                          setMenuOpen(false);
                          triggerRef.current?.focus();
                        }
                      }}
                      ref={(node) => {
                        optionRefs.current[index] = node;
                      }}
                      role="option"
                      type="button"
                    >
                      <span className="m3-topic-picker__copy">
                        <span className="m3-topic-picker__title">{option.label}</span>
                        {option.description ? (
                          <span className="m3-topic-picker__description">{option.description}</span>
                        ) : null}
                      </span>
                    </button>
                  );
                })}
              </div>
            ) : null}
          </div>
        ) : (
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
        )
      }
    </FieldShell>
  );
}
