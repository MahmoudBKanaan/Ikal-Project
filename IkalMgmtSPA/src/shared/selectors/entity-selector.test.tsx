import { act, fireEvent, render, screen } from "@testing-library/react";
import { SearchableEntitySelector } from "./SearchableEntitySelector";
import {
  createEntitySelectorAdapter,
  entitySelectorQueryKey,
  selectorEntityKinds,
  type EntitySelectorOption,
} from "./entity-selector-model";
import type { CurrentScope } from "@shared/scope/current-scope";

const emptyScope: CurrentScope = {
  company: null,
  legalEntity: null,
  brand: null,
  outlet: null,
  kitchen: null,
};

describe("typed searchable entity selectors", () => {
  it("catalogues every required selector kind and adapts reviewed fields", () => {
    expect(selectorEntityKinds).toEqual([
      "brand",
      "legal-entity",
      "outlet",
      "kitchen",
      "department",
      "channel",
      "customer",
      "employee",
      "product",
      "file",
    ]);
    const adapt = createEntitySelectorAdapter("employee", {
      id: "id",
      label: "displayName",
      secondaryLabel: "employeeNumber",
    });
    expect(
      adapt({
        content: [
          { id: "employee-1", displayName: "  سارة  ", employeeNumber: "E1" },
        ],
      }),
    ).toEqual([
      {
        kind: "employee",
        id: "employee-1",
        label: "سارة",
        secondaryLabel: "E1",
      },
    ]);
    expect(
      entitySelectorQueryKey("employee", emptyScope, "  سارة  ", "ar", 20),
    ).toEqual([
      "entity-selector",
      "employee",
      null,
      null,
      null,
      null,
      null,
      "ar",
      "سارة",
      20,
    ]);
  });

  it("debounces searches and returns typed options", async () => {
    vi.useFakeTimers();
    const option: EntitySelectorOption<"brand"> = {
      kind: "brand",
      id: "brand-1",
      label: "Ikal",
      secondaryLabel: null,
    };
    const load = vi.fn(() => Promise.resolve([option]));
    const select = vi.fn();
    render(
      <SearchableEntitySelector
        kind="brand"
        label="Brand"
        load={load}
        onSelect={select}
      />,
    );
    fireEvent.change(screen.getByRole("combobox", { name: "Brand" }), {
      target: { value: "  Ikal " },
    });
    expect(load).not.toHaveBeenCalled();
    await act(async () => {
      await vi.advanceTimersByTimeAsync(250);
    });
    expect(load).toHaveBeenCalledWith("Ikal", expect.any(AbortSignal));
    fireEvent.click(screen.getByRole("option", { name: "Ikal" }));
    expect(select).toHaveBeenLastCalledWith(option);
    vi.useRealTimers();
  });

  it("cancels a stale selector read when the query changes", async () => {
    vi.useFakeTimers();
    let firstSignal: AbortSignal | null = null;
    const load = vi.fn((query: string, signal: AbortSignal) => {
      if (query === "Ikal") firstSignal = signal;
      return new Promise<readonly EntitySelectorOption<"brand">[]>(
        () => undefined,
      );
    });
    render(
      <SearchableEntitySelector
        kind="brand"
        label="Brand"
        load={load}
        onSelect={() => undefined}
      />,
    );
    const input = screen.getByRole("combobox", { name: "Brand" });
    fireEvent.change(input, { target: { value: "Ikal" } });
    await act(async () => {
      await vi.advanceTimersByTimeAsync(250);
    });
    fireEvent.change(input, { target: { value: "Other" } });
    expect(firstSignal).not.toBeNull();
    expect((firstSignal as unknown as AbortSignal).aborted).toBe(true);
    vi.useRealTimers();
  });
});
