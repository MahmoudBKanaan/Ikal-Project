import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { RouterProvider } from "react-router-dom";

import { appRouter } from "@routes/router";
import { installLocalDevelopmentCryptoFallbacks } from "@shared/config/local-development-crypto";
import { environment } from "@shared/config/environment";
import { AppErrorBoundary } from "@shared/errors/AppErrorBoundary";
import "@app/styles.css";
import "@app/responsive-tokens.css";
import "@app/design-tokens.css";

function bootstrap() {
  installLocalDevelopmentCryptoFallbacks();
  const dataSource: string = environment.dataSource;
  if (dataSource !== "backend") {
    throw new Error(
      "VITE_DATA_SOURCE must be backend; runtime mocks and fallback datasets are prohibited",
    );
  }

  const rootElement = document.querySelector<HTMLElement>("#root");

  if (rootElement === null) {
    throw new Error("IFM root element is missing");
  }

  createRoot(rootElement).render(
    <StrictMode>
      <AppErrorBoundary scope="global">
        <RouterProvider router={appRouter} />
      </AppErrorBoundary>
    </StrictMode>,
  );
}

bootstrap();
