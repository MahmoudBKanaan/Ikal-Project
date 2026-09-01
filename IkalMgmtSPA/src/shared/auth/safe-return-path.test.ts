import { safeReturnPath } from "./safe-return-path";

describe("safe return path", () => {
  it.each([
    ["/orders?page=2#active", "/orders?page=2#active"],
    ["https://evil.example/path", "/"],
    ["//evil.example/path", "/"],
    ["/\\evil.example", "/"],
    ["/auth/login", "/"],
    ["/auth/in-progress", "/"],
    ["/auth/callback?code=opaque&state=opaque", "/"],
    ["/authentication-help", "/authentication-help"],
    [null, "/"],
  ])("maps %s to %s", (input, expected) => {
    expect(safeReturnPath(input)).toBe(expected);
  });
});
