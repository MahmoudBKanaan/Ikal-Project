import { embeddedParentPath } from "./route-hierarchy";

const firstId = "00000000-0000-4000-8000-000000000001";

describe("embedded Management SPA route hierarchy", () => {
  it.each([
    [`/orders/${firstId}`, "/orders"],
    ["/content/ikal/banners", "/content/ikal"],
    ["/security/roles/new", "/security/roles"],
    [
      `/notifications/templates/${firstId}/edit`,
      `/notifications/templates/${firstId}`,
    ],
    [
      `/purchasing/purchase-orders/${firstId}/receipts/new`,
      `/purchasing/purchase-orders/${firstId}`,
    ],
    [`/menu/items/${firstId}/edit`, "/menus"],
    [`/menu/items/${firstId}/prices`, `/menu/items/${firstId}/edit`],
  ])("resolves %s to its nearest parent", (pathname, parent) => {
    expect(embeddedParentPath(pathname)).toBe(parent);
  });

  it.each(["/dashboard", "/orders", "/menus", "/settings"])(
    "does not add a return control to the top-level page %s",
    (pathname) => {
      expect(embeddedParentPath(pathname)).toBeNull();
    },
  );
});
