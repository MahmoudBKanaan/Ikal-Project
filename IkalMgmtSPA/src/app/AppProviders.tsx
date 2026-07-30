import { QueryClientProvider } from "@tanstack/react-query";
import { type PropsWithChildren, useEffect } from "react";

import { notifyRouteChange } from "@shared/api/client/request-lifecycle";
import { queryClient } from "@shared/api/server-state";

export function AppProviders({ children }: PropsWithChildren) {
  useEffect(() => {
    window.addEventListener("popstate", notifyRouteChange);
    return () => {
      window.removeEventListener("popstate", notifyRouteChange);
    };
  }, []);

  return (
    <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>
  );
}
