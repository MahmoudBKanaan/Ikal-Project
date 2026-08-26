import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useState } from "react";

import {
  AccessibleChart,
  AuditDetailViewer,
  JsonSummaryViewer,
  KpiCard,
  MetricTable,
  Timeline,
} from "./analytics";
import {
  DateRangeControl,
  ExportControl,
  FilterBar,
  Pagination,
  SavedFilterPlaceholder,
  SearchControl,
  SortControl,
} from "./collection-controls";
import {
  AssetPicker,
  BilingualFieldGroup,
  RichTextEditorWrapper,
  RtlPreview,
  ScanStateIndicator,
  UploadProgress,
} from "./content-tools";
import {
  Banner,
  EmptyState,
  InlineAlert,
  PermissionTag,
  Progress,
  ResponsiveDataView,
  ScopeChip,
  Skeleton,
  StatusBadge,
  Toast,
} from "./data-display";
import {
  Accordion,
  ConfirmationDialog,
  Disclosure,
  Menu,
  Modal,
  Popover,
  Tabs,
  Tooltip,
} from "./overlays";
import {
  AccessibleList,
  AppBar,
  Card,
  Chip,
  ProgressIndicator,
  Snackbar,
  Stepper,
} from "./material-components";
import { BidiValue } from "@shared/localization/BidiText";

describe("design-system component families", () => {
  function FocusHarness() {
    const [open, setOpen] = useState(false);
    return (
      <>
        <button
          onClick={() => {
            setOpen(true);
          }}
          type="button"
        >
          Open dialog
        </button>
        {open ? (
          <Modal
            onClose={() => {
              setOpen(false);
            }}
            title="Focused dialog"
          >
            Body
          </Modal>
        ) : null}
      </>
    );
  }

  it("renders responsive data and feedback semantics", () => {
    render(
      <>
        <ResponsiveDataView
          caption="Users"
          columns={[{ key: "name", label: "Name" }]}
          rows={[{ name: "مستخدم" }]}
        />
        <StatusBadge>Active</StatusBadge>
        <ScopeChip>Brand</ScopeChip>
        <PermissionTag>brand.read</PermissionTag>
        <InlineAlert title="Denied">No access</InlineAlert>
        <Toast message="Saved" />
        <Banner message="Offline" />
        <Progress label="Upload" value={150} />
        <Skeleton />
        <EmptyState title="Empty" description="No records" />
      </>,
    );
    expect(screen.getByRole("table", { name: "Users" })).toBeInTheDocument();
    expect(screen.getByRole("alert")).toHaveTextContent("Denied");
    expect(screen.getByRole("progressbar")).toHaveValue(100);
  });

  it("supports overlay, tabs, pagination and authorized export interactions", async () => {
    const user = userEvent.setup();
    const confirm = vi.fn();
    const page = vi.fn();
    const exportData = vi.fn();
    render(
      <>
        <Modal title="Edit" onClose={vi.fn()}>
          Body
        </Modal>
        <ConfirmationDialog
          message="Sure?"
          onCancel={vi.fn()}
          onConfirm={confirm}
          title="Confirm"
        />
        <Popover trigger="Open">Panel</Popover>
        <Tooltip label="Tip">Info</Tooltip>
        <Menu items={["View"]} label="Menu" />
        <Tabs labels={["One", "Two"]} panels={["First", "Second"]} />
        <Accordion items={[{ title: "A", content: "B" }]} />
        <Disclosure label="More">C</Disclosure>
        <Pagination onPage={page} page={0} totalPages={2} />
        <FilterBar>
          <SearchControl />
          <SortControl fields={["Name"]} />
          <DateRangeControl />
          <SavedFilterPlaceholder />
          <ExportControl authorized onExport={exportData} />
        </FilterBar>
      </>,
    );
    await user.click(screen.getByRole("button", { name: "Confirm" }));
    await user.click(screen.getByRole("tab", { name: "Two" }));
    await user.click(screen.getByRole("button", { name: "Next" }));
    await user.click(screen.getByRole("button", { name: "Export" }));
    expect(confirm).toHaveBeenCalledOnce();
    expect(page).toHaveBeenCalledWith(1);
    expect(exportData).toHaveBeenCalledOnce();
  });

  it("dismisses with Escape and restores focus to the trigger", async () => {
    const user = userEvent.setup();
    render(<FocusHarness />);
    const trigger = screen.getByRole("button", { name: "Open dialog" });
    await user.click(trigger);
    expect(screen.getByRole("button", { name: "Close" })).toHaveFocus();
    await user.keyboard("{Escape}");
    expect(trigger).toHaveFocus();
  });

  it("provides accessible analytics, audit, bilingual and safe content tools", () => {
    render(
      <>
        <KpiCard label="Orders" value="4" />
        <AccessibleChart
          description="Description"
          title="Chart"
          visual="visual"
          table={
            <MetricTable
              caption="Metrics"
              rows={[{ label: "Open", value: "4" }]}
            />
          }
        />
        <Timeline events={[{ time: "now", label: "Changed" }]} />
        <AuditDetailViewer
          action="read"
          actor="admin"
          requestId="id"
          timestamp="now"
        />
        <JsonSummaryViewer value={{ masked: true }} />
        <BilingualFieldGroup
          arabic={<input />}
          english={<input />}
          legend="Name"
        />
        <RtlPreview>عربي</RtlPreview>
        <RichTextEditorWrapper label="Body" onChange={vi.fn()} value="" />
        <AssetPicker onChange={vi.fn()} />
        <UploadProgress value={25} />
        <ScanStateIndicator state="clean" />
      </>,
    );
    expect(screen.getByRole("table", { name: "Metrics" })).toBeInTheDocument();
    expect(screen.getByLabelText("RTL preview")).toHaveAttribute("dir", "rtl");
    expect(screen.getByRole("group", { name: "Name" })).toHaveClass(
      "bilingual-field-group",
    );
    expect(screen.getByText("Security scan passed")).toBeInTheDocument();
  });

  it("provides Material app bars, cards, chips, lists, steppers and feedback", () => {
    render(
      <>
        <AppBar actions={<button type="button">Save</button>} title="Editor" />
        <Card heading="Summary">Content</Card>
        <Chip selected>Active</Chip>
        <AccessibleList label="Records">
          <li>Record</li>
        </AccessibleList>
        <Stepper current={1} steps={["Draft", "Review", "Published"]} />
        <Snackbar message="Saved" />
        <ProgressIndicator label="Loading report" value={25} />
        <BidiValue kind="email">person@example.test</BidiValue>
      </>,
    );
    expect(screen.getByRole("banner")).toHaveTextContent("Editor");
    expect(
      screen.getByRole("list", { name: "Progress steps" }),
    ).toHaveTextContent("Review");
    expect(screen.getByText("Review").closest("li")).toHaveAttribute(
      "aria-current",
      "step",
    );
    expect(screen.getByText("person@example.test")).toHaveAttribute(
      "dir",
      "ltr",
    );
  });

  it("supports keyboard tab order without pointer interaction", async () => {
    const user = userEvent.setup();
    render(<Tabs labels={["One", "Two", "Three"]} panels={["1", "2", "3"]} />);
    const first = screen.getByRole("tab", { name: "One" });
    first.focus();
    await user.keyboard("{ArrowRight}");
    expect(screen.getByRole("tab", { name: "Two" })).toHaveFocus();
    expect(screen.getByRole("tabpanel", { name: "Two" })).toBeVisible();
  });
});
