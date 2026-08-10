import { Icon } from '@shared/ui/Icon/Icon';
import { Link, useRouter } from '@tanstack/react-router';

import type { MouseEvent } from 'react';

type SafeBackLinkProps =
  | {
      className?: string;
      fallback: '/brands' | '/careers';
      jobId?: never;
      label: string;
    }
  | {
      className?: string;
      fallback: '/careers/$jobId';
      jobId: string;
      label: string;
    };

export function SafeBackLink({ className = '', fallback, jobId, label }: SafeBackLinkProps) {
  const router = useRouter();
  const handleClick = (event: MouseEvent<HTMLAnchorElement>) => {
    if (!router.history.canGoBack()) return;

    event.preventDefault();
    router.history.back();
  };

  const content = (
    <>
      <Icon decorative name="back" />
      <span>{label}</span>
    </>
  );

  if (fallback === '/careers/$jobId') {
    return (
      <Link
        aria-label={label}
        className={`safe-back-link m3-button--text ${className}`.trim()}
        onClick={handleClick}
        params={{ jobId }}
        to="/careers/$jobId"
      >
        {content}
      </Link>
    );
  }

  return (
    <Link
      aria-label={label}
      className={`safe-back-link m3-button--text ${className}`.trim()}
      onClick={handleClick}
      to={fallback}
    >
      {content}
    </Link>
  );
}
