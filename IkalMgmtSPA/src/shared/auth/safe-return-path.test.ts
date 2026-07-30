import { safeReturnPath } from "./safe-return-path";

describe("safe return path", () => {
  it.each([
    ["/orders?page=2#active", "/orders?page=2#active"],
    ["https://evil.example/path", "/"],
    ["//evil.example/path", "/"],
    ["/\\evil.example", "/"],
    [null, "/"],
  ])("maps %s to %s", (input, expected) => {
    expect(safeReturnPath(input)).toBe(expected);
  });
});
