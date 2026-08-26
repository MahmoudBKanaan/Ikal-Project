import { QueryClientProvider } from "@tanstack/react-query";
import { type PropsWithChildren, useEffect } from "react";
import { useLocation } from "react-router-dom";

import { notifyRouteChange } from "@shared/api/client/request-lifecycle";
import { queryClient } from "@shared/api/server-state";

export function AppProviders({ children }: PropsWithChildren) {
  const location = useLocation();
  useEffect(() => {
    notifyRouteChange();
  }, [location.key]);

  return (
    <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>
  );
}
