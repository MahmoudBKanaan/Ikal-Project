import { Icon } from '@shared/ui/Icon/Icon';
import { useEffect, useId, useRef } from 'react';
import { createPortal } from 'react-dom';

import type { KeyboardEvent as ReactKeyboardEvent, PropsWithChildren } from 'react';

export type BottomSheetPurpose = 'filters' | 'more-navigation' | 'consent' | 'mobile-actions';

type BottomSheetProps = PropsWithChildren<{
  closeLabel: string;
  onClose: () => void;
  open: boolean;
  purpose: BottomSheetPurpose;
  title: string;
}>;

const focusableSelector =
  'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';

export function BottomSheet({
  children,
  closeLabel,
  onClose,
  open,
  purpose,
  title,
}: BottomSheetProps) {
  const titleId = useId();
  const sheetRef = useRef<HTMLElement>(null);

  useEffect(() => {
    if (!open) return undefined;
    const previousFocus =
      document.activeElement instanceof HTMLElement ? document.activeElement : null;
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    sheetRef.current?.focus();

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
      className="m3-bottom-sheet__scrim"
      onMouseDown={(event) => {
        if (event.currentTarget === event.target) onClose();
      }}
      role="presentation"
    >
      <section
        aria-labelledby={titleId}
        aria-modal="true"
        className="m3-bottom-sheet m3-surface"
        data-purpose={purpose}
        data-surface="sheet"
        onKeyDown={trapFocus}
        ref={sheetRef}
        role="dialog"
        tabIndex={-1}
      >
        <div aria-hidden="true" className="m3-bottom-sheet__handle" />
        <header className="m3-bottom-sheet__header">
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
        <div className="m3-bottom-sheet__content">{children}</div>
      </section>
    </div>,
    document.body,
  );
}
