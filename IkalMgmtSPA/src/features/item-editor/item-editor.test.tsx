import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import { ItemEditorPage } from "./ItemEditorPage";
import { replaceMenuItemImage } from "./image-workflow";
import {
  allowItemEditorNavigation,
  compareItemEditorConflict,
  reapplySelectedItemChanges,
} from "./draft-conflict";
import { adaptItemEditor, itemEditorAccess, itemEditorQueryKey } from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;
const dto = {
  id: "item",
  ikalCompanyId: "company",
  brandId: "brand",
  menuId: "menu",
  menuCategoryId: "category",
  productId: null,
  displayNameEn: "Burger",
  displayNameAr: "برجر",
  descriptionEn: "Fresh",
  descriptionAr: "طازج",
  imageFileId: null,
  estimatedPrepMinutes: 10,
  preparationStation: "HOT_KITCHEN",
  status: "ACTIVE",
};

describe("item editor contract", () => {
  it("maps the backend response into an editor-only view model", () => {
    expect(
      adaptItemEditor({
        ...dto,
        persistenceOnlyField: "ignored",
      }),
    ).toMatchObject({
      id: "item",
      companyId: "company",
      name: { en: "Burger", ar: "برجر" },
      estimatedPrepMinutes: 10,
    });
  });

  it("keys the read by every canonical scope dimension and item id", () => {
    expect(itemEditorQueryKey(scope, "item")).toEqual([
      "menu",
      "item-editor",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      "item",
    ]);
  });

  it("does not expand actions beyond exact effective permissions", () => {
    expect(itemEditorAccess(new Set(["menu.read"]))).toEqual({
      mayLoad: true,
      maySave: false,
      mayManageFiles: false,
    });
  });

  it("renders equivalent Arabic and English fields without exposing raw ids", () => {
    const item = adaptItemEditor(dto);
    const { rerender } = render(
      <ItemEditorPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          item,
          canSave: true,
          canManageFiles: true,
        }}
      />,
    );
    expect(screen.getByLabelText("English name")).toHaveValue("Burger");
    expect(screen.getByLabelText("الاسم بالعربية")).toHaveValue("برجر");
    expect(
      screen.getByRole("button", { name: "Save changes" }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("button", {
        name: "Upload or replace private image",
      }),
    ).toBeInTheDocument();
    expect(
      screen.getByText("Assignment editor contracts are not available."),
    ).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Category" })).toBeDisabled();
    expect(
      screen.getByRole("button", { name: "Preview unavailable" }),
    ).toBeDisabled();
    expect(screen.queryByText("company")).not.toBeInTheDocument();

    rerender(
      <ItemEditorPage
        locale="ar"
        scope={scope}
        state={{
          kind: "success",
          item,
          canSave: false,
          canManageFiles: false,
        }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "تعديل عنصر القائمة" }),
    ).toBeInTheDocument();
    expect(screen.getByText("لديك صلاحية العرض فقط.")).toHaveAttribute(
      "role",
      "note",
    );
    expect(
      screen.queryByRole("button", { name: "حفظ التغييرات" }),
    ).not.toBeInTheDocument();
  });

  it.each([
    "loading",
    "empty",
    "filtered-empty",
    "permission-limited",
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "disabled",
    "submitting",
  ] as const)("renders the %s state", (kind) => {
    render(<ItemEditorPage locale="en" scope={scope} state={{ kind }} />);
    expect(
      screen.getByRole(kind === "validation" ? "alert" : "status"),
    ).toBeInTheDocument();
  });

  it("runs private upload in order and does not replace before a clean scan", async () => {
    const calls: string[] = [];
    const attachImage = vi.fn(() => Promise.resolve());
    const deactivateFile = vi.fn(() => Promise.resolve());
    const receipt = await replaceMenuItemImage(
      new File(["image"], "menu.png", { type: "image/png" }),
      "old-file",
      {
        requestUpload: (request) => {
          calls.push(`request:${request.purpose}`);
          return Promise.resolve({
            uploadRequestId: "request",
            safeDisplayFilename: "menu.png",
            upload: {
              uploadUrl: "https://private.invalid/upload",
              expiresAt: "2026-07-30T00:00:00Z",
              requiredHeaders: {},
            },
          });
        },
        uploadPrivate: () => {
          calls.push("upload");
          return Promise.resolve();
        },
        completeUpload: () => {
          calls.push("complete");
          return Promise.resolve({
            id: "new-file",
            scanStatus: "PENDING",
            status: "PENDING",
          } as const);
        },
        attachImage,
        deactivateFile,
        onState: (state) => {
          calls.push(state);
        },
      },
    );
    expect(receipt.id).toBe("new-file");
    expect(calls).toEqual([
      "uploading",
      "request:MENU_IMAGE",
      "upload",
      "completing",
      "complete",
      "scan-pending",
    ]);
    expect(attachImage).not.toHaveBeenCalled();
    expect(deactivateFile).not.toHaveBeenCalled();
  });

  it("guards dirty navigation and reapplies only selected editor fields", () => {
    const confirmDiscard = vi.fn(() => false);
    expect(allowItemEditorNavigation(true, confirmDiscard)).toBe(false);
    const attempted = {
      displayNameEn: "Mine",
      status: "INACTIVE",
      persistenceSecret: "mine",
    };
    const latest = {
      displayNameEn: "Server",
      status: "ACTIVE",
      persistenceSecret: "server",
    };
    expect(compareItemEditorConflict(attempted, latest)).toEqual([
      {
        field: "displayNameEn",
        attempted: "Mine",
        latest: "Server",
      },
    ]);
    expect(
      reapplySelectedItemChanges(latest, attempted, [
        "displayNameEn",
        "persistenceSecret",
      ]),
    ).toEqual({
      displayNameEn: "Mine",
      status: "ACTIVE",
      persistenceSecret: "server",
    });
  });

  it("offers explicit stale-data recovery actions", () => {
    const reload = vi.fn();
    const reapply = vi.fn();
    render(
      <ItemEditorPage
        locale="en"
        onReapplySelected={reapply}
        onReloadLatest={reload}
        scope={scope}
        state={{
          kind: "conflict",
          differences: [
            {
              field: "displayNameEn",
              attempted: "Mine",
              latest: "Server",
            },
          ],
        }}
      />,
    );
    screen.getByRole("button", { name: "Load latest version" }).click();
    screen.getByRole("button", { name: "Reapply selected fields" }).click();
    expect(reload).toHaveBeenCalledOnce();
    expect(reapply).toHaveBeenCalledOnce();
    expect(screen.getByText("displayNameEn")).toBeInTheDocument();
  });

  it("registers an unload guard only while a draft is dirty", () => {
    const { unmount } = render(
      <ItemEditorPage
        isDirty
        locale="en"
        scope={scope}
        state={{ kind: "disabled" }}
      />,
    );
    const event = new Event("beforeunload", { cancelable: true });
    window.dispatchEvent(event);
    expect(event.defaultPrevented).toBe(true);
    unmount();
    const cleanEvent = new Event("beforeunload", { cancelable: true });
    window.dispatchEvent(cleanEvent);
    expect(cleanEvent.defaultPrevented).toBe(false);
  });
});
