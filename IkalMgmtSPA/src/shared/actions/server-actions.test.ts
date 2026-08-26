import {
  assertServerAllowsAction,
  parseServerAllowedActions,
  permittedServerActions,
} from "./server-actions";

const catalogue = ["SUBMIT", "APPROVE", "CANCEL"] as const;

describe("server lifecycle actions", () => {
  it("accepts only known server actions and preserves server order", () => {
    expect(
      parseServerAllowedActions(["APPROVE", "SUBMIT", "APPROVE"], catalogue),
    ).toEqual(["APPROVE", "SUBMIT"]);
    expect(() =>
      parseServerAllowedActions(["POST_FROM_STATUS"], catalogue),
    ).toThrow("unknown action");
  });

  it("intersects server actions with effective authorization", () => {
    expect(
      permittedServerActions(
        ["SUBMIT", "APPROVE"] as const,
        (action) => action === "SUBMIT",
      ),
    ).toEqual(["SUBMIT"]);
    expect(() => {
      assertServerAllowsAction(["SUBMIT"], "APPROVE");
    }).toThrow("server did not allow");
  });
});
