import { recordApiDiagnostic } from '@shared/api/diagnostics';
import { useEffect } from 'react';

import type { ErrorComponentProps } from '@tanstack/react-router';

export function RouteErrorBoundary({ error, reset }: ErrorComponentProps) {
  useEffect(() => {
    recordApiDiagnostic({
      operationName: 'route.render',
      phase: 'error',
    });
  }, [error.name]);

  return (
    <main className="safe-error state-message" data-state="error" id="main-content">
      <h1 className="type-headline-large">الصفحة غير متاحة مؤقتاً</h1>
      <p className="type-body-large">يمكنك إعادة المحاولة دون الكشف عن تفاصيل الخطأ.</p>
      <button className="m3-button--filled" onClick={reset} type="button">
        إعادة المحاولة
      </button>
    </main>
  );
}
