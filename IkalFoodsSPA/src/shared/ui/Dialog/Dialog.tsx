import { Icon } from '@shared/ui/Icon/Icon';
import { useEffect, useId, useRef } from 'react';
import { createPortal } from 'react-dom';

import type { KeyboardEvent as ReactKeyboardEvent, PropsWithChildren, ReactNode } from 'react';

export type DialogProps = PropsWithChildren<{
  closeLabel: string;
  onClose: () => void;
  open: boolean;
  title: string;
  actions?: ReactNode;
}>;

const focusableSelector =
  'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';

/** Centered M3 dialog with focus trap and Escape dismiss (M-009). */
export function Dialog({ actions, children, closeLabel, onClose, open, title }: DialogProps) {
  const titleId = useId();
  const dialogRef = useRef<HTMLElement>(null);

  useEffect(() => {
    if (!open) return undefined;
    const previousFocus =
      document.activeElement instanceof HTMLElement ? document.activeElement : null;
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    dialogRef.current?.focus();

    const handleEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onClose();
    };
    document.addEventListener('keydown', handleEscape);

    return () => {
      document.removeEventListener('keydown', handleEscape);
      document.body.style.overflow = previousOverflow;
      previousFocus?.focus();
    };
  }, [onClose, open]);

  if (!open) return null;

  const trapFocus = (event: ReactKeyboardEvent<HTMLElement>) => {
    if (event.key !== 'Tab') return;
    const focusable = [...event.currentTarget.querySelectorAll<HTMLElement>(focusableSelector)];
    if (focusable.length === 0) {
      event.preventDefault();
      return;
    }
    const first = focusable.at(0);
    const last = focusable.at(-1);
    if (event.shiftKey && document.activeElement === first) {
      event.preventDefault();
      last?.focus();
    } else if (!event.shiftKey && document.activeElement === last) {
      event.preventDefault();
      first?.focus();
    }
  };

  return createPortal(
    <div
      className="m3-dialog__scrim"
      onMouseDown={(event) => {
        if (event.currentTarget === event.target) onClose();
      }}
      role="presentation"
    >
      <section
        aria-labelledby={titleId}
        aria-modal="true"
        className="m3-dialog m3-surface"
        data-surface="dialog"
        onKeyDown={trapFocus}
        ref={dialogRef}
        role="dialog"
        tabIndex={-1}
      >
        <header className="m3-dialog__header">
          <h2 className="type-title-large" id={titleId}>
            {title}
          </h2>
          <button
            aria-label={closeLabel}
            className="m3-button m3-button--text m3-state-layer"
            onClick={onClose}
            type="button"
          >
            <Icon decorative name="close" />
          </button>
        </header>
        <div className="m3-dialog__content">{children}</div>
        {actions ? <footer className="m3-dialog__actions">{actions}</footer> : null}
      </section>
    </div>,
    document.body,
  );
}
