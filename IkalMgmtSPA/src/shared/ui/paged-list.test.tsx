import { render, screen } from "@testing-library/react";
import { PagedResponsiveList } from "./paged-list";
import { createPagedListModel, maskPii } from "./paged-list-model";

interface Row {
  readonly id: string;
  readonly rank: number;
  readonly email: string;
}

const rows: readonly Row[] = [
  { id: "first", rank: 2, email: "first@example.com" },
  { id: "second", rank: 1, email: "second@example.com" },
  { id: "third", rank: 1, email: "third@example.com" },
];

describe("paged responsive lists", () => {
  it("sorts stably, filters, and clamps pages", () => {
    const model = createPagedListModel({
      items: rows,
      page: 99,
      pageSize: 2,
      filter: (row) => row.id !== "first",
      compare: (left, right) => left.rank - right.rank,
    });
    expect(model.page).toBe(0);
    expect(model.items.map((row) => row.id)).toEqual(["second", "third"]);
    expect(model.filtered).toBe(true);
  });

  it("masks PII consistently in table and responsive card views", () => {
    const model = createPagedListModel({ items: rows, page: 0, pageSize: 1 });
    render(
      <PagedResponsiveList
        caption="People"
        columns={[
          {
            key: "email",
            label: "Email",
            value: (row) => row.email,
            text: (row) => row.email,
            pii: "email",
          },
        ]}
        itemKey={(row) => row.id}
        model={model}
        onPage={() => undefined}
      />,
    );
    expect(screen.getAllByText("f***@example.com")).toHaveLength(2);
    expect(screen.queryByText("first@example.com")).not.toBeInTheDocument();
    expect(maskPii("+966 55 123 4567", "phone")).toBe("***4567");
  });

  it("distinguishes an empty collection from filtered-empty results", () => {
    const { rerender } = render(
      <PagedResponsiveList
        caption="People"
        columns={[]}
        itemKey={(row: Row) => row.id}
        model={createPagedListModel({ items: [], page: 0, pageSize: 10 })}
        onPage={() => undefined}
      />,
    );
    expect(screen.getByRole("heading", { name: "No records" })).toBeVisible();
    rerender(
      <PagedResponsiveList
        caption="People"
        columns={[]}
        itemKey={(row: Row) => row.id}
        model={createPagedListModel({
          items: rows,
          page: 0,
          pageSize: 10,
          filter: () => false,
        })}
        onPage={() => undefined}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "No matching results" }),
    ).toBeVisible();
  });
});
