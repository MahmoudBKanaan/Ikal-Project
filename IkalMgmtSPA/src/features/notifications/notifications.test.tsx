import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { NotificationsPage, type NotificationsView } from "./NotificationsPage";
import {
  adaptAttempt,
  adaptDispatch,
  adaptTemplate,
  notificationAdapters,
} from "./model";

const template = adaptTemplate({
  id: "template-1",
  code: "ORDER_READY",
  titleEn: "Order ready",
  titleAr: "الطلب جاهز",
  bodyEn: "Hello {{name}}",
  bodyAr: "مرحباً {{name}}",
  channel: "EMAIL",
  status: "ACTIVE",
  createdAt: "2026-09-01T00:00:00Z",
  updatedAt: "2026-09-01T00:00:00Z",
});
const dispatch = adaptDispatch({
  id: "dispatch-1",
  templateId: "template-1",
  templateCode: "ORDER_READY",
  recipientUserId: "user-1",
  type: "ORDER",
  channel: "EMAIL",
  locale: "en",
  title: "Order ready",
  body: "Hello User",
  status: "FAILED",
  attemptCount: 1,
  allowedActions: ["RETRY"],
  lastError: "Provider timeout",
  sentAt: null,
  createdAt: "2026-09-01T00:00:00Z",
});
const attempt = adaptAttempt({
  id: "attempt-1",
  attemptNumber: 1,
  channel: "EMAIL",
  provider: "SMTP",
  destinationMasked: "u***@example.test",
  status: "FAILED",
  externalId: null,
  lastError: "Provider timeout",
  attemptedAt: "2026-09-01T00:01:00Z",
});

describe("IFM-47 notification workspace", () => {
  it("adapts notification transport pages and rejects invalid scalar fields", () => {
    expect(
      notificationAdapters.templates({ content: [template] })[0]?.code,
    ).toBe("ORDER_READY");
    expect(
      notificationAdapters.dispatches({ content: [dispatch] })[0]
        ?.allowedActions,
    ).toEqual(["RETRY"]);
    expect(
      notificationAdapters.attempts({ content: [attempt] })[0]
        ?.destinationMasked,
    ).toContain("***");
    expect(
      notificationAdapters.preview({
        locale: "ar",
        title: "عنوان",
        body: "نص",
      }),
    ).toEqual({ locale: "ar", title: "عنوان", body: "نص" });
    expect(() => notificationAdapters.templates([])).toThrow(
      "Expected notification object",
    );
    expect(() => adaptAttempt({ ...attempt, attemptNumber: "one" })).toThrow(
      "attemptNumber is invalid",
    );
  });

  it("renders all views and invokes save, preview, send, inspect, and retry", () => {
    const user = {
      id: "user-1",
      companyId: "company-1",
      displayName: "Test User",
      maskedEmail: "u***@example.test",
      maskedPhone: null,
      userType: "INTERNAL" as const,
      status: "ACTIVE" as const,
      mfaEnabled: true,
      lastLoginAt: null,
      accountLocked: false,
      activeSessionCount: 1,
      roleCodes: ["OPS"],
      assignedScopes: [],
      technicalRole: false,
    };
    const actions = {
      onSave: vi.fn(),
      onPreview: vi.fn(),
      onSend: vi.fn(),
      onRetry: vi.fn(),
      onInspect: vi.fn(),
    };
    const renderView = (
      view: NotificationsView,
      selected: typeof template | null = template,
      locale: "ar" | "en" = "en",
    ) =>
      render(
        <MemoryRouter>
          <NotificationsPage
            locale={locale}
            view={view}
            templates={[template]}
            selected={selected}
            history={[dispatch]}
            attempts={[attempt]}
            users={[user]}
            busy={false}
            error={view === "templates" ? "Temporary warning" : null}
            preview={{
              locale: "en",
              title: "Preview title",
              body: "Preview body",
            }}
            {...actions}
          />
        </MemoryRouter>,
      );

    let page = renderView("templates");
    expect(screen.getByRole("alert")).toHaveTextContent("Temporary warning");
    expect(
      screen.getByRole("heading", { name: "Notification templates" }),
    ).toBeInTheDocument();
    page.unmount();
    page = renderView("template");
    expect(
      screen.getByRole("heading", { name: "Order ready" }),
    ).toBeInTheDocument();
    page.unmount();
    page = renderView("template", null);
    expect(screen.getByRole("alert")).toHaveTextContent("Template unavailable");
    page.unmount();

    page = renderView("editor");
    fireEvent.change(screen.getByLabelText("English title"), {
      target: { value: "Updated title" },
    });
    fireEvent.change(screen.getByLabelText("العنوان العربي"), {
      target: { value: "عنوان محدث" },
    });
    fireEvent.change(screen.getByLabelText("English body"), {
      target: { value: "Updated body" },
    });
    fireEvent.change(screen.getByLabelText("النص العربي"), {
      target: { value: "نص محدث" },
    });
    fireEvent.change(screen.getByLabelText("Channel"), {
      target: { value: "PUSH" },
    });
    fireEvent.change(screen.getByLabelText("Status"), {
      target: { value: "INACTIVE" },
    });
    fireEvent.submit(
      screen.getByRole("button", { name: "Save" }).closest("form")!,
    );
    expect(actions.onSave).toHaveBeenCalledWith(
      expect.objectContaining({
        titleEn: "Updated title",
        channel: "PUSH",
        status: "INACTIVE",
      }),
    );
    page.unmount();

    page = renderView("preview");
    fireEvent.change(screen.getByLabelText("Preview locale"), {
      target: { value: "ar" },
    });
    fireEvent.change(screen.getByLabelText("Variables (key=value)"), {
      target: { value: "name=Customer\nflag" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Render preview" }));
    expect(actions.onPreview).toHaveBeenCalledWith("ar", {
      name: "Customer",
      flag: "",
    });
    expect(screen.getByText("Preview body")).toBeInTheDocument();
    page.unmount();

    page = renderView("send");
    fireEvent.change(screen.getByLabelText("Active template"), {
      target: { value: "template-1" },
    });
    fireEvent.change(screen.getByLabelText("Recipient"), {
      target: { value: "user-1" },
    });
    fireEvent.change(screen.getByLabelText("Type"), {
      target: { value: "SECURITY" },
    });
    fireEvent.change(screen.getByLabelText("Locale"), {
      target: { value: "ar" },
    });
    fireEvent.change(screen.getByLabelText("Variables (key=value)"), {
      target: { value: "name=Customer" },
    });
    fireEvent.submit(
      screen.getByRole("button", { name: "Review and send" }).closest("form")!,
    );
    expect(actions.onSend).toHaveBeenCalledWith(
      expect.objectContaining({
        templateId: "template-1",
        recipientUserId: "user-1",
        type: "SECURITY",
        locale: "ar",
      }),
    );
    page.unmount();

    page = renderView("history");
    fireEvent.click(screen.getByRole("button", { name: "Attempts" }));
    fireEvent.click(screen.getByRole("button", { name: "Retry" }));
    expect(actions.onInspect).toHaveBeenCalledWith(dispatch);
    expect(actions.onRetry).toHaveBeenCalledWith(dispatch);
    expect(
      screen.getByRole("heading", { name: /Delivery attempts/ }),
    ).toBeInTheDocument();
    page.unmount();

    for (const arabicView of [
      "templates",
      "template",
      "editor",
      "preview",
      "send",
      "history",
    ] as const) {
      page = renderView(arabicView, template, "ar");
      expect(
        screen.getByRole("heading", { name: "الإشعارات" }),
      ).toBeInTheDocument();
      page.unmount();
    }
  });
});
