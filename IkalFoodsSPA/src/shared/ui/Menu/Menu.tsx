import { classNames } from '@shared/ui/class-names';
import { useEffect, useId, useRef } from 'react';

import type { KeyboardEvent as ReactKeyboardEvent, ReactNode } from 'react';

export type MenuItem = Readonly<{
  id: string;
  label: ReactNode;
  disabled?: boolean;
  onSelect?: () => void;
}>;

export type MenuProps = {
  anchorLabel: string;
  items: readonly MenuItem[];
  onClose: () => void;
  open: boolean;
  /** Optional controlled trigger element; when omitted a text button is rendered. */
  trigger?: ReactNode;
  className?: string;
};

/** Compact elevated menu surface for overflow actions (M-009). */
export function Menu({
  anchorLabel,
  className,
  items,
  onClose,
  open,
  trigger,
}: MenuProps) {
  const menuId = useId();
  const menuRef = useRef<HTMLUListElement>(null);
  const rootRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return undefined;
    menuRef.current?.querySelector<HTMLElement>('[role="menuitem"]:not([aria-disabled="true"])')?.focus();

    const onPointerDown = (event: MouseEvent) => {
      if (!rootRef.current?.contains(event.target as Node)) onClose();
    };
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onClose();
    };
    document.addEventListener('mousedown', onPointerDown);
    document.addEventListener('keydown', onKeyDown);
    return () => {
      document.removeEventListener('mousedown', onPointerDown);
      document.removeEventListener('keydown', onKeyDown);
    };
  }, [onClose, open]);

  const onMenuKeyDown = (event: ReactKeyboardEvent<HTMLUListElement>) => {
    const itemsEls = [
      ...event.currentTarget.querySelectorAll<HTMLElement>(
        '[role="menuitem"]:not([aria-disabled="true"])',
      ),
    ];
    if (itemsEls.length === 0) return;
    const index = itemsEls.indexOf(document.activeElement as HTMLElement);
    if (event.key === 'ArrowDown') {
      event.preventDefault();
      itemsEls[(index + 1) % itemsEls.length]?.focus();
    } else if (event.key === 'ArrowUp') {
      event.preventDefault();
      itemsEls[(index - 1 + itemsEls.length) % itemsEls.length]?.focus();
    } else if (event.key === 'Home') {
      event.preventDefault();
      itemsEls[0]?.focus();
    } else if (event.key === 'End') {
      event.preventDefault();
      itemsEls.at(-1)?.focus();
    }
  };

  return (
    <div className={classNames('m3-menu-root', className)} ref={rootRef}>
      {trigger ?? (
        <button
          aria-controls={open ? menuId : undefined}
          aria-expanded={open}
          aria-haspopup="menu"
          className="m3-button m3-button--text m3-state-layer"
          type="button"
        >
          {anchorLabel}
        </button>
      )}
      {open ? (
        <ul
          aria-label={anchorLabel}
          className="m3-menu m3-surface"
          data-surface="menu"
          id={menuId}
          onKeyDown={onMenuKeyDown}
          ref={menuRef}
          role="menu"
        >
          {items.map((item) => (
            <li key={item.id} role="none">
              <button
                aria-disabled={item.disabled ? true : undefined}
                className="m3-menu__item m3-state-layer"
                disabled={item.disabled}
                onClick={() => {
                  if (item.disabled) return;
                  item.onSelect?.();
                  onClose();
                }}
                role="menuitem"
                tabIndex={-1}
                type="button"
              >
                {item.label}
              </button>
            </li>
          ))}
        </ul>
      ) : null}
    </div>
  );
}
