import type { CurrentScope } from "./current-scope";
import { confirmDifferentMutationScope } from "./mutation-scope";
import { scopedQueryKey } from "./scoped-query-key";
const scope = (id: string): CurrentScope => ({
  company: { id: "c", label: "Ikal" },
  legalEntity: null,
  brand: { id, label: id },
  outlet: null,
  kitchen: null,
});
describe("cross-scope isolation", () => {
  it("separates brand caches and confirms guessed/direct/export targets", async () => {
    expect(scopedQueryKey("orders", "list", scope("a"))).not.toEqual(
      scopedQueryKey("orders", "list", scope("b")),
    );
    const confirm = vi.fn(() => false);
    expect(await confirmDifferentMutationScope("a", "guessed", confirm)).toBe(
      false,
    );
    expect(await confirmDifferentMutationScope("a", "b", confirm)).toBe(false);
    expect(confirm).toHaveBeenCalledTimes(2);
  });
});
