import { recordApiDiagnostic } from '@shared/api/diagnostics';
import { Component } from 'react';

import type { PropsWithChildren, ReactNode } from 'react';

type State = { failed: boolean };

export class ApplicationErrorBoundary extends Component<PropsWithChildren, State> {
  public override state: State = { failed: false };

  public static getDerivedStateFromError(): State {
    return { failed: true };
  }

  public override componentDidCatch(): void {
    recordApiDiagnostic({
      operationName: 'application.render',
      phase: 'error',
    });
  }

  public override render(): ReactNode {
    if (!this.state.failed) return this.props.children;
    return (
      <main className="safe-error state-message" data-state="error" id="main-content">
        <h1 className="type-headline-large">تعذر تشغيل الصفحة</h1>
        <p className="type-body-large">حدث خطأ غير متوقع. لم يتم عرض أي تفاصيل داخلية.</p>
        <button
          className="m3-button--filled"
          onClick={() => {
            window.location.reload();
          }}
          type="button"
        >
          إعادة المحاولة
        </button>
      </main>
    );
  }
}
