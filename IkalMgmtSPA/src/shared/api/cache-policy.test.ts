import { queryClient } from "./server-state";
import { evictForSecurityEvent } from "./cache-security";
import {
  cachePolicyFor,
  createDomainQueryKey,
  isSensitiveDomain,
} from "./cache-policy";
import { assertOnlineMutation, runOptimisticMutation } from "./mutation-policy";

describe("cache and mutation policy", () => {
  afterEach(() => {
    queryClient.clear();
  });

  it("keys scoped queries and applies sensitivity-specific lifetimes", () => {
    expect(
      createDomainQueryKey(
        "orders",
        { brandId: "brand-1", outletId: null },
        "list",
        { page: 0 },
      ),
    ).toEqual([
      "orders",
      { brandId: "brand-1", outletId: null },
      "list",
      { page: 0 },
    ]);
    expect(cachePolicyFor("hr")).toMatchObject({
      gcTime: 0,
      retry: false,
      persistence: "forbidden",
    });
    expect(cachePolicyFor("menu")).toMatchObject({
      gcTime: 300_000,
      retry: 1,
      persistence: "forbidden",
    });
    expect(isSensitiveDomain("signed-urls")).toBe(true);
    for (const domain of [
      "pii",
      "hr",
      "payroll",
      "complaints",
      "applicants",
      "audit",
      "security",
      "signed-urls",
    ] as const) {
      expect(cachePolicyFor(domain)).toMatchObject({
        staleTime: 0,
        gcTime: 0,
        retry: false,
        persistence: "forbidden",
      });
    }
  });

  it("clears sensitive and scope-specific data on permission refresh", async () => {
    queryClient.setQueryData(["hr", {}, "employee"], { private: true });
    queryClient.setQueryData(["menu", {}, "list"], { safe: true });
    await evictForSecurityEvent("permission-refresh");
    expect(queryClient.getQueryData(["hr", {}, "employee"])).toBeUndefined();
    expect(queryClient.getQueryData(["menu", {}, "list"])).toBeUndefined();
  });

  it("clears every scope-bound cache entry on scope change", async () => {
    queryClient.setQueryData(["menu", {}, "list"], { safe: true });
    await evictForSecurityEvent("scope-change");
    expect(queryClient.getQueryCache().getAll()).toHaveLength(0);
  });

  it("clears sensitive and scope-specific entries on route exit", async () => {
    queryClient.setQueryData(["audit", {}, "detail"], { private: true });
    queryClient.setQueryData(["orders", {}, "list"], { scoped: true });
    await evictForSecurityEvent("route-exit");
    expect(queryClient.getQueryCache().getAll()).toHaveLength(0);
  });

  it.each(["route-exit", "logout", "scope-change"] as const)(
    "cancels and evicts employee detail on %s",
    async (event) => {
      const queryKey = [
        "hr",
        "employee-detail",
        "company",
        "legal-entity",
        "brand",
        "outlet",
        "kitchen",
        "employee",
        "session-permission-signature",
      ];
      queryClient.setQueryData(queryKey, { private: true });

      await evictForSecurityEvent(event);

      expect(queryClient.getQueryData(queryKey)).toBeUndefined();
      expect(queryClient.getQueryCache().getAll()).toHaveLength(0);
    },
  );

  it("blocks offline mutations and reverts only approved optimistic updates", async () => {
    expect(() => {
      assertOnlineMutation(false, "server-authoritative");
    }).toThrow("unavailable offline");
    let value = "server";
    await expect(
      runOptimisticMutation(
        "optimistic-safe-with-revert",
        () => value,
        () => {
          value = "optimistic";
        },
        (previous) => {
          value = previous;
        },
        () => Promise.reject(new Error("conflict")),
      ),
    ).rejects.toThrow("conflict");
    expect(value).toBe("server");
    let applied = false;
    await runOptimisticMutation(
      "server-authoritative",
      () => "unused",
      () => {
        applied = true;
      },
      () => {
        // No rollback is used for a server-authoritative action.
      },
      () => Promise.resolve("server-response"),
    );
    expect(applied).toBe(false);
  });
});
