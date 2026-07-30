import { Component, type ErrorInfo, type ReactNode } from "react";

interface Props {
  readonly children: ReactNode;
  readonly scope: "global" | "route";
}

interface State {
  readonly failed: boolean;
}

export class AppErrorBoundary extends Component<Props, State> {
  override state: State = { failed: false };

  static getDerivedStateFromError(): State {
    return { failed: true };
  }

  override componentDidCatch(error: Error, info: ErrorInfo): void {
    void error;
    void info;
    // Observability integration may record a redacted event; never log raw errors here.
  }

  override render() {
    if (this.state.failed) {
      return (
        <div aria-live="assertive" className="app-shell" role="alert">
          <h1>
            {this.props.scope === "global"
              ? "Application unavailable"
              : "Page unavailable"}
          </h1>
          <p>Reload the page to try again.</p>
        </div>
      );
    }
    return this.props.children;
  }
}
