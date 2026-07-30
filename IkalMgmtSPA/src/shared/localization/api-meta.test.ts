import { applyApiMetaToDocument } from "./api-meta";

describe("API metadata localization", () => {
  it("applies English LTR metadata", () => {
    applyApiMetaToDocument({
      requestId: "00000000-0000-4000-8000-000000000001",
      timestamp: "2026-01-01T00:00:00Z",
      locale: "en",
      direction: "LTR",
    });

    expect(document.documentElement).toHaveAttribute("lang", "en");
    expect(document.documentElement).toHaveAttribute("dir", "ltr");
  });
});
