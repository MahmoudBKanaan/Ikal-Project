import {
  mayUseTemporaryOpsScaffold,
  retiredOpsDomainModules,
  temporaryOpsScaffoldModules,
} from "./scaffold-policy";

describe("generic operations scaffold policy", () => {
  it("keeps dedicated KB domains out of OpsModulePage", () => {
    expect(temporaryOpsScaffoldModules).toEqual([
      "offers",
      "loyalty",
    ]);
    for (const moduleId of retiredOpsDomainModules) {
      expect(mayUseTemporaryOpsScaffold(moduleId)).toBe(false);
    }
  });
});
