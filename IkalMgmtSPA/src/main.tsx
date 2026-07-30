import { StrictMode } from "react";
import { createRoot } from "react-dom/client";

import { App } from "@app/App";
import { AppErrorBoundary } from "@shared/errors/AppErrorBoundary";
import "@app/styles.css";
import "@app/responsive-tokens.css";
import "@app/design-tokens.css";

async function enableDevelopmentMocks() {
  if (import.meta.env.DEV && import.meta.env.VITE_ENABLE_API_MOCKS === "true") {
    const { worker } = await import("@test/mocks/browser");
    await worker.start({ onUnhandledRequest: "bypass" });
  }
}

async function bootstrap() {
  await enableDevelopmentMocks();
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

void bootstrap();
