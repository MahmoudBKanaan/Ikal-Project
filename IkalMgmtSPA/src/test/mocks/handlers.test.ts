import { emptyUsersResponse } from "./fixtures/security";

describe("OpenAPI-shaped API mocks", () => {
  it("serves a deterministic standard backend envelope", async () => {
    const response = await fetch("http://localhost:8080/api/v1/security/users");

    expect(response.status).toBe(200);
    await expect(response.json()).resolves.toEqual(emptyUsersResponse);
  });
});
