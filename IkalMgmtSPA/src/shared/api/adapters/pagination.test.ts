import { readPagination, writePagination } from "./pagination";

const policy = {
  allowedSortFields: ["createdAt", "nameAr", "nameEn", "id"],
  allowedFilters: ["query", "status"],
  defaultSort: "createdAt",
  stableTieBreaker: "id",
} as const;

describe("pagination adapter", () => {
  it("reads zero-based pagination, bounded sizes, allowlisted sorting and filters", () => {
    const state = readPagination(
      new URLSearchParams(
        "page=2&size=100&sort=nameAr,secret&direction=ASC&query=مرحبا&token=no",
      ),
      policy,
    );
    expect(state).toEqual({
      page: 2,
      size: 100,
      sort: ["nameAr", "id"],
      direction: "ASC",
      filters: { query: "مرحبا" },
    });
  });

  it("uses backend defaults for invalid or oversized values", () => {
    expect(
      readPagination(
        new URLSearchParams("page=-1&size=101&sort=private"),
        policy,
      ),
    ).toEqual({
      page: 0,
      size: 20,
      sort: ["createdAt", "id"],
      direction: "DESC",
      filters: {},
    });
  });

  it("serializes stable URL-synchronized state", () => {
    const state = readPagination(
      new URLSearchParams("status=ACTIVE&query=English"),
      policy,
    );
    expect(writePagination(state).toString()).toBe(
      "page=0&size=20&sort=createdAt%2Cid&direction=DESC&query=English&status=ACTIVE",
    );
  });
});
