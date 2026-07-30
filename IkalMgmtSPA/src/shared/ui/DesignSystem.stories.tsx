import type { Meta, StoryObj } from "@storybook/react-vite";

import { AccessibleChart, KpiCard, MetricTable, Timeline } from "./analytics";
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
  Disclosure,
  Menu,
  Popover,
  Tabs,
  Tooltip,
} from "./overlays";

function DesignSystemGallery() {
  const rows = [{ name: "لقمة", status: <StatusBadge>Active</StatusBadge> }];
  return (
    <div className="design-system-gallery">
      <h1>IFM neutral component foundation</h1>
      <ResponsiveDataView
        caption="Brands"
        columns={[
          { key: "name", label: "Name" },
          { key: "status", label: "Status" },
        ]}
        rows={rows}
      />
      <p>
        <ScopeChip>Luqma</ScopeChip> <PermissionTag>brand.read</PermissionTag>
      </p>
      <InlineAlert title="Permission changed">
        Refresh access before continuing.
      </InlineAlert>
      <Toast message="Saved" />
      <Banner message="Maintenance scheduled" />
      <Progress label="Upload" value={42} />
      <Skeleton />
      <EmptyState
        description="Change the approved filters."
        title="No results"
      />
      <Popover trigger="Details">Safe details</Popover>
      <Tooltip label="Additional information">Info</Tooltip>
      <Menu items={["View"]} label="Actions" />
      <Tabs labels={["Arabic", "English"]} panels={["العربية", "English"]} />
      <Accordion items={[{ title: "Section", content: "Content" }]} />
      <Disclosure label="More">Details</Disclosure>
      <FilterBar>
        <SearchControl />
        <SortControl fields={["createdAt"]} />
        <DateRangeControl />
        <SavedFilterPlaceholder />
        <ExportControl authorized={false} onExport={() => undefined} />
      </FilterBar>
      <Pagination onPage={() => undefined} page={0} totalPages={3} />
      <KpiCard label="Orders" value="Server value" />
      <AccessibleChart
        description="Table alternative is mandatory."
        table={
          <MetricTable
            caption="Orders"
            rows={[{ label: "Open", value: "4" }]}
          />
        }
        title="Orders"
        visual={<span>▇</span>}
      />
      <Timeline
        events={[{ time: "2026-07-29T12:00:00Z", label: "Published" }]}
      />
      <BilingualFieldGroup
        arabic={<input />}
        english={<input />}
        legend="Title"
      />
      <RtlPreview>معاينة</RtlPreview>
      <RichTextEditorWrapper label="Body" onChange={() => undefined} value="" />
      <AssetPicker onChange={() => undefined} />
      <UploadProgress value={50} />
      <ScanStateIndicator state="pending" />
    </div>
  );
}

const meta = {
  title: "Design System/Component Families",
  component: DesignSystemGallery,
  parameters: {
    docs: {
      description: {
        component:
          "Neutral structural components with default/loading/empty/error examples and RTL content. Restrictions: backend authorization remains final; export controls require approved policy; charts require a table alternative; JSON must be masked; rich text must be server-sanitized; files remain unusable until upload completion and malware scan success. Production visual values remain blocked by P0D-001/P0D-002.",
      },
    },
  },
} satisfies Meta<typeof DesignSystemGallery>;

export default meta;
type Story = StoryObj<typeof meta>;
export const StatesAccessibilityAndRtl: Story = {};
