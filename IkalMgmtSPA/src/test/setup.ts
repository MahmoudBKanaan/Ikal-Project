import "@testing-library/jest-dom/vitest";
import { configure } from "@testing-library/react";

configure({ asyncUtilTimeout: 5_000 });

const mswSuites = new Set([
  "src/app/App.test.tsx",
  "src/shared/api/client/request.test.ts",
  "src/shared/ui/shell/TopBarAlerts.integration.test.tsx",
  "src/test/mocks/handlers.test.ts",
]);

let resetActiveServer: (() => void) | undefined;
let closeActiveServer: (() => void) | undefined;

beforeAll(async () => {
  const testPath = expect
    .getState()
    .testPath?.replaceAll("\\", "/")
    .split("/IkalMgmtSPA/")
    .at(-1);
  if (testPath === undefined || !mswSuites.has(testPath)) return;

  const { server } = await import("./mocks/server");
  server.listen({ onUnhandledRequest: "error" });
  resetActiveServer = () => {
    server.resetHandlers();
  };
  closeActiveServer = () => {
    server.close();
  };
});
afterEach(() => {
  resetActiveServer?.();
});
afterAll(() => {
  closeActiveServer?.();
  resetActiveServer = undefined;
  closeActiveServer = undefined;
});
