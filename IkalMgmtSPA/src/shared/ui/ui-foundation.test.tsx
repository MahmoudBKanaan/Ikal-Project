import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";

import { GlobalBanner } from "./GlobalBanner";
import { ErrorSummary } from "./ErrorSummary";
import { Icon } from "./Icon";
import { PageMeta } from "./PageMeta";
import {
  Button,
  Checkbox,
  ComboBox,
  DateInput,
  FileInput,
  IconButton,
  Link,
  Radio,
  Select,
  TextArea,
  TextInput,
  TimeInput,
  Toggle,
} from "./controls";

describe("UI foundation", () => {
  it("localizes breadcrumbs and updates the document title", () => {
    render(<PageMeta breadcrumbs={["الرئيسية", "الطلبات"]} title="الطلبات" />);
    expect(document.title).toBe("الطلبات · IFM");
    expect(
      screen.getByRole("navigation", { name: "Breadcrumb" }),
    ).toHaveTextContent("الرئيسية");
  });

  it("announces safe global states without rendering supplied markup", () => {
    render(
      <GlobalBanner kind="session-expiry" message="<script>unsafe</script>" />,
    );
    expect(screen.getByRole("alert")).toHaveTextContent(
      "<script>unsafe</script>",
    );
    expect(document.querySelector("script")).toBeNull();
  });

  it("provides native accessible control semantics", async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <form>
          <Button>Save</Button>
          <Link href="/help">Help</Link>
          <IconButton label="Close">×</IconButton>
          <TextInput aria-label="Name" />
          <TextArea aria-label="Notes" />
          <Select aria-label="Status">
            <option>Active</option>
          </Select>
          <ComboBox aria-label="Brand" options={["Luqma"]} />
          <DateInput aria-label="Date" />
          <TimeInput aria-label="Time" />
          <Toggle aria-label="Enabled" />
          <Radio aria-label="One" />
          <Checkbox aria-label="Agree" />
          <FileInput aria-label="File" />
        </form>
      </MemoryRouter>,
    );
    await user.tab();
    expect(screen.getByRole("button", { name: "Save" })).toHaveFocus();
    expect(screen.getByRole("combobox", { name: "Brand" })).toBeInTheDocument();
  });

  it("provides linked error summaries and explicit icon semantics", () => {
    render(
      <>
        <ErrorSummary
          errors={[{ fieldId: "email", message: "Email is required" }]}
          title="Correct the errors"
        />
        <input aria-label="Email" id="email" />
        <Icon>★</Icon>
        <Icon label="Warning">!</Icon>
      </>,
    );
    expect(screen.getByRole("alert")).toHaveTextContent("Correct the errors");
    expect(
      screen.getByRole("link", { name: "Email is required" }),
    ).toHaveAttribute("href", "#email");
    expect(screen.getByRole("img", { name: "Warning" })).toBeInTheDocument();
  });
});
