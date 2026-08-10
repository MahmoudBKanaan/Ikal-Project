import { StrictMode } from "react";
import { createRoot } from "react-dom/client";

import { App } from "@app/App";
import { AppErrorBoundary } from "@shared/errors/AppErrorBoundary";
import "@app/styles.css";
import "@app/responsive-tokens.css";
import "@app/design-tokens.css";

function bootstrap() {
  const rootElement = document.querySelector<HTMLElement>("#root");

  if (rootElement === null) {
    throw new Error("IFM root element is missing");
  }

  createRoot(rootElement).render(
    <StrictMode>
      <AppErrorBoundary scope="global">
        <App />
      </AppErrorBoundary>
    </StrictMode>,
  );
}

bootstrap();
