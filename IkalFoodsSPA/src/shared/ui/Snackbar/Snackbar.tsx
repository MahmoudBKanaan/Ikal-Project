import { useEffect } from 'react';
import { createPortal } from 'react-dom';

import type { ReactNode } from 'react';

type SnackbarProps = {
  action?: ReactNode;
  durationMs?: number;
  message: string;
  onDismiss: () => void;
  open: boolean;
  purpose: 'transient-confirmation' | 'transient-information';
};

export function Snackbar({
  action,
  durationMs = 8000,
  message,
  onDismiss,
  open,
  purpose,
}: SnackbarProps) {
  useEffect(() => {
    if (!open) return undefined;
    const timeout = window.setTimeout(onDismiss, Math.max(durationMs, 4000));
    return () => {
      window.clearTimeout(timeout);
    };
  }, [durationMs, onDismiss, open]);

  if (!open) return null;

  return createPortal(
    <div className="m3-snackbar" data-purpose={purpose} role="status">
      <span>{message}</span>
      {action}
    </div>,
    document.body,
  );
}
