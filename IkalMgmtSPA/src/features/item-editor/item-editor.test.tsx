import { describe, expect, it } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import { ItemEditorPage } from "./ItemEditorPage";
import { replaceMenuItemImage } from "./image-workflow";
import {
  allowItemEditorNavigation,
  compareItemEditorConflict,
  reapplySelectedItemChanges,
} from "./draft-conflict";
import {
  adaptItemEditor,
  adaptItemPreview,
  itemEditorAccess,
  itemEditorQueryKey,
} from "./model";
import { Permission } from "@shared/permissions/permission-catalogue";
import { adaptSelectableProductCollection } from "./api";
import {
  describeImageUploadFailure,
  MenuImageValidationError,
  validateMenuImage,
} from "./image-upload-error";
import {
  PrivateUploadError,
  UploadRejectedError,
} from "@shared/files/upload-flow";
import { adaptPrice } from "../price-editor/model";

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
  productVariantId: null,
  displayNameEn: "Burger",
  displayNameAr: "برجر",
  descriptionEn: "Fresh",
  descriptionAr: "طازج",
  imageFileId: null,
  caloriesKcal: 650,
  estimatedPrepMinutes: 10,
  preparationStation: "HOT_KITCHEN",
  status: "ACTIVE",
  version: 4,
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
      caloriesKcal: 650,
      estimatedPrepMinutes: 10,
    });
  });

  it("accepts the canonical paged product collection used by the backend", () => {
    expect(
      adaptSelectableProductCollection({
        content: [
          {
            id: "product-a",
            nameEn: "Tea",
            nameAr: "شاي",
            status: "ACTIVE",
          },
        ],
        page: 0,
        size: 20,
        totalElements: 1,
      }),
    ).toEqual([
      {
        id: "product-a",
        name: { en: "Tea", ar: "شاي" },
        status: "ACTIVE",
      },
    ]);
  });

  it("adapts only the server-owned public projection for preview", () => {
    expect(
      adaptItemPreview({
        item: {
          displayName: "برجر",
          displayDescription: "طازج",
          imageFileId: "/catalog/v1/burger.webp",
          internalPublicationFlag: true,
        },
        prices: [{ amount: "25.00" }],
        modifierGroups: [{ id: "group" }],
        specifications: [],
        availability: [{ outletId: "outlet" }],
      }),
    ).toEqual({
      name: "برجر",
      description: "طازج",
      imageUrl: "/catalog/v1/burger.webp",
      priceCount: 1,
      modifierGroupCount: 1,
      specificationCount: 0,
      availabilityCount: 1,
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
    expect(itemEditorAccess(new Set([Permission.MenuRead]))).toEqual({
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
        onRemoveImage={vi.fn()}
        onUploadImage={vi.fn()}
      />,
    );
    expect(screen.getByLabelText("English name")).toHaveValue("Burger");
    expect(screen.getByLabelText("الاسم بالعربية")).toHaveValue("برجر");
    expect(
      screen.getByRole("heading", { name: "Bilingual content" }),
    ).toHaveClass("bilingual-field-heading");
    expect(
      screen
        .getByRole("heading", { name: "Bilingual content" })
        .closest("fieldset"),
    ).not.toBeNull();
    expect(
      screen.getByRole("button", { name: "Save changes" }),
    ).toBeInTheDocument();
    expect(
      screen.getByLabelText("Upload or replace private image"),
    ).toHaveAttribute("type", "file");
    expect(
      screen.getByRole("heading", { name: "Item image" }).closest("section"),
    ).toHaveClass("item-image-section");
    expect(screen.getByRole("combobox", { name: "Category" })).toBeEnabled();
    expect(
      screen.queryByLabelText(/Linked catalogue product/u),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByLabelText(/SKU \/ product variant/u),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("heading", { name: "Allergens" }),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("heading", { name: "Options configuration" }),
    ).not.toBeInTheDocument();
    expect(
      screen.getByLabelText(/Preparation workflow station \(optional\)/u),
    ).toBeEnabled();
    expect(
      screen.getByRole("button", { name: "Preview server projection" }),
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

  it("allows brand-scoped item editing without an outlet or kitchen", () => {
    const onSave = vi.fn();
    render(
      <ItemEditorPage
        locale="en"
        onSave={onSave}
        scope={{ ...scope, outlet: null, kitchen: null }}
        state={{
          kind: "success",
          item: adaptItemEditor(dto),
          canSave: true,
          canManageFiles: false,
        }}
      />,
    );

    expect(screen.getByLabelText("English name")).toHaveValue("Burger");
    expect(
      screen.queryByText(/Select a kitchen from the branch scope/u),
    ).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Save changes" })).toBeEnabled();
  });

  it("preserves an item's inactive current category so an unrelated edit can be saved", () => {
    const onSave = vi.fn();
    render(
      <ItemEditorPage
        categories={[
          {
            id: "category",
            menuId: "menu",
            parentCategoryId: null,
            name: { en: "Main dishes", ar: "الأطباق الرئيسية" },
            status: "INACTIVE",
          },
          {
            id: "active-category",
            menuId: "menu",
            parentCategoryId: null,
            name: { en: "Available category", ar: "فئة متاحة" },
            status: "ACTIVE",
          },
        ]}
        locale="en"
        onSave={onSave}
        scope={scope}
        state={{
          kind: "success",
          item: adaptItemEditor({ ...dto, caloriesKcal: null }),
          canSave: true,
          canManageFiles: false,
        }}
      />,
    );

    expect(screen.getByRole("combobox", { name: "Category" })).toHaveValue(
      "category",
    );
    expect(
      screen.getByRole("option", {
        name: "Main dishes (current category is inactive)",
      }),
    ).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Calories (kcal)"), {
      target: { value: "321" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Save changes" }));

    expect(onSave).toHaveBeenCalledWith(
      expect.objectContaining({
        menuCategoryId: "category",
        caloriesKcal: "321",
      }),
      "item",
    );
  });

  it("keeps the editor visible and announces save progress and success", () => {
    const item = adaptItemEditor(dto);
    const { rerender } = render(
      <ItemEditorPage
        locale="en"
        onSave={vi.fn()}
        saving
        scope={scope}
        state={{
          kind: "success",
          item,
          canSave: true,
          canManageFiles: false,
        }}
      />,
    );

    expect(screen.getByLabelText("English name")).toHaveValue("Burger");
    expect(screen.getByRole("button", { name: "Saving…" })).toBeDisabled();

    rerender(
      <ItemEditorPage
        locale="en"
        onSave={vi.fn()}
        saveFeedback={{
          kind: "success",
          message: "Item changes were saved successfully.",
        }}
        scope={scope}
        state={{
          kind: "success",
          item,
          canSave: true,
          canManageFiles: false,
        }}
      />,
    );

    expect(
      screen.getByText("Item changes were saved successfully."),
    ).toHaveAttribute("role", "status");
    expect(screen.getByRole("button", { name: "Save changes" })).toBeEnabled();
  });

  it("lists every brand outlet and edits availability independently", () => {
    const onSetOutletAvailability = vi.fn();
    render(
      <ItemEditorPage
        canManageAvailability
        locale="en"
        onSetOutletAvailability={onSetOutletAvailability}
        outletAvailability={[
          {
            outletId: "outlet-a",
            kitchenId: "kitchen-a",
            available: true,
            unavailableReasonEn: null,
            unavailableReasonAr: null,
          },
        ]}
        kitchens={[
          {
            id: "kitchen-a",
            outletId: "outlet-a",
            name: { en: "Abha Kitchen", ar: "مطبخ أبها" },
            routingKey: "GENERAL",
            status: "ACTIVE",
          },
          {
            id: "kitchen-b",
            outletId: "outlet-b",
            name: { en: "Airport Kitchen", ar: "مطبخ المطار" },
            routingKey: "CAFE",
            status: "ACTIVE",
          },
        ]}
        outlets={[
          {
            id: "outlet-a",
            name: { en: "Abha Main", ar: "أبها الرئيسي" },
            status: "ACTIVE",
          },
          {
            id: "outlet-b",
            name: { en: "Airport", ar: "المطار" },
            status: "ACTIVE",
          },
        ]}
        scope={scope}
        state={{
          kind: "success",
          item: adaptItemEditor(dto),
          canSave: true,
          canManageFiles: false,
          related: {
            imageState: null,
            modifierCount: null,
            specificationCount: null,
            outletAvailabilityCount: 1,
          },
        }}
      />,
    );

    expect(screen.getByText("1 / 2 outlets available")).toBeInTheDocument();
    expect(screen.getByText("Abha Main")).toBeInTheDocument();
    expect(screen.getByText("Airport")).toBeInTheDocument();
    fireEvent.click(
      screen.getByRole("button", { name: "Remove availability" }),
    );
    const secondKitchen = screen
      .getAllByRole("combobox", { name: "Kitchen" })
      .at(1);
    if (secondKitchen === undefined)
      throw new Error("Second kitchen is missing");
    fireEvent.change(secondKitchen, {
      target: { value: "kitchen-b" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Add availability" }));
    expect(onSetOutletAvailability).toHaveBeenNthCalledWith(
      1,
      "outlet-a",
      false,
      null,
    );
    expect(onSetOutletAvailability).toHaveBeenNthCalledWith(
      2,
      "outlet-b",
      true,
      "kitchen-b",
    );
  });

  it("adds a first item price and keeps options above the final save actions", () => {
    const onSavePrice = vi.fn();
    render(
      <ItemEditorPage
        canManagePrices
        locale="en"
        onSavePrice={onSavePrice}
        onSave={vi.fn()}
        optionsEditor={
          <section data-testid="menu-item-options">Menu item options</section>
        }
        scope={scope}
        priceDefaults={{ businessDate: "2026-08-25", currency: "SAR" }}
        state={{
          kind: "success",
          item: adaptItemEditor(dto),
          canSave: true,
          canManageFiles: false,
        }}
      />,
    );

    fireEvent.change(screen.getByLabelText("Price"), {
      target: { value: "29.50" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Add price" }));
    expect(onSavePrice).toHaveBeenCalledWith(
      expect.objectContaining({
        amount: "29.50",
        currency: "SAR",
        taxIncluded: false,
        validFrom: "2026-08-25",
      }),
    );

    const options = screen.getByTestId("menu-item-options");
    const save = screen.getByRole("button", { name: "Save changes" });
    expect(
      options.compareDocumentPosition(save) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
  });

  it("prefills and updates the existing active price instead of presenting another create", () => {
    const onSavePrice = vi.fn();
    render(
      <ItemEditorPage
        canManagePrices
        currentPrice={adaptPrice({
          id: "price-1",
          menuItemId: "item",
          outletId: "outlet",
          salesChannelId: "channel",
          price: "26.0000",
          currency: "SAR",
          taxIncluded: true,
          validFrom: "2026-01-01",
          validTo: null,
          status: "ACTIVE",
          version: 3,
        })}
        locale="en"
        onSavePrice={onSavePrice}
        scope={scope}
        state={{
          kind: "success",
          item: adaptItemEditor(dto),
          canSave: true,
          canManageFiles: false,
        }}
      />,
    );

    expect(screen.getByRole("heading", { name: "Edit price" })).toBeVisible();
    expect(screen.getByLabelText("Price")).toHaveValue(26);
    fireEvent.change(screen.getByLabelText("Price"), {
      target: { value: "28.75" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Update price" }));
    expect(onSavePrice).toHaveBeenCalledWith({
      amount: "28.75",
      currency: "SAR",
      taxIncluded: false,
      validFrom: "2026-01-01",
    });
  });

  it("creates with authoritative selectors and preserves Unicode fields", () => {
    const onSave = vi.fn();
    render(
      <ItemEditorPage
        canManageAvailability
        canManagePrices
        creating
        locale="en"
        scope={scope}
        menus={[{ id: "menu-a", name: { ar: "قائمة", en: "Menu" } }]}
        categories={[
          {
            id: "category-a",
            menuId: "menu-a",
            parentCategoryId: null,
            name: { ar: "رئيسية", en: "Mains" },
            status: "ACTIVE",
          },
        ]}
        outlets={[
          {
            id: "outlet-a",
            name: { en: "Abha Main", ar: "أبها الرئيسي" },
            status: "ACTIVE",
          },
        ]}
        kitchens={[
          {
            id: "kitchen-a",
            outletId: "outlet-a",
            name: { en: "Abha Kitchen", ar: "مطبخ أبها" },
            routingKey: "GENERAL",
            status: "ACTIVE",
          },
        ]}
        onSave={onSave}
        state={{
          kind: "success",
          item: {
            ...adaptItemEditor(dto),
            id: "new",
            menuId: "",
            menuCategoryId: "",
            productId: null,
            productVariantId: null,
          },
          canSave: true,
          canManageFiles: false,
        }}
      />,
    );

    fireEvent.change(screen.getByLabelText("English name"), {
      target: { value: "Za’atar Crème 🍽️" },
    });
    fireEvent.change(screen.getByLabelText("الاسم بالعربية"), {
      target: { value: "زَعْتَر وكريمة 🍽️" },
    });
    fireEvent.change(screen.getByLabelText("English description"), {
      target: { value: "Fresh café plate" },
    });
    fireEvent.change(screen.getByLabelText("الوصف بالعربية"), {
      target: { value: "طبق طازج" },
    });
    fireEvent.change(screen.getByLabelText("Category"), {
      target: { value: "category-a" },
    });
    fireEvent.change(screen.getByRole("combobox", { name: "Kitchen" }), {
      target: { value: "kitchen-a" },
    });
    fireEvent.change(screen.getByLabelText("Calories (kcal)"), {
      target: { value: "420" },
    });
    fireEvent.click(
      screen.getByRole("button", { name: "Create item and edit prices" }),
    );

    expect(onSave).toHaveBeenCalledWith(
      expect.objectContaining({
        displayNameEn: "Za’atar Crème 🍽️",
        displayNameAr: "زَعْتَر وكريمة 🍽️",
        menuId: "menu-a",
        menuCategoryId: "category-a",
        caloriesKcal: "420",
        "outletKitchen:outlet-a": "kitchen-a",
      }),
      "prices",
    );
    expect(screen.queryByText("menu-a")).not.toBeInTheDocument();
  });

  it("renders the protected server projection without deriving publication state", () => {
    const onPreview = vi.fn();
    render(
      <ItemEditorPage
        locale="en"
        onPreview={onPreview}
        previewState={{
          kind: "success",
          preview: {
            name: "Customer-safe Burger",
            description: "Server-selected description",
            imageUrl: null,
            priceCount: 1,
            modifierGroupCount: 2,
            specificationCount: 3,
            availabilityCount: 4,
          },
        }}
        scope={scope}
        state={{
          kind: "success",
          item: adaptItemEditor(dto),
          canSave: true,
          canManageFiles: false,
        }}
      />,
    );

    screen.getByRole("button", { name: "Preview server projection" }).click();
    expect(onPreview).toHaveBeenCalledOnce();
    expect(screen.getByTestId("server-item-preview")).toHaveTextContent(
      "Customer-safe Burger",
    );
    expect(screen.getByTestId("server-item-preview")).toHaveTextContent(
      "Server-selected description",
    );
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
              expiresAt: "2027-07-30T00:00:00Z",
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
        readFileStatus: () =>
          Promise.resolve({
            id: "new-file",
            scanStatus: "CLEAN",
            status: "ACTIVE",
          } as const),
        now: () => Date.parse("2026-08-22T00:00:00Z"),
        sleep: () => Promise.resolve(),
        attachImage,
        deactivateFile,
        onState: (state) => {
          calls.push(state);
        },
      },
    );
    expect(receipt.id).toBe("new-file");
    expect(calls).toContain("scan-pending");
    expect(calls).toContain("clean-active");
    expect(attachImage).toHaveBeenCalledWith("new-file");
    expect(deactivateFile).toHaveBeenCalledWith("old-file");
  });

  it("never attaches or publishes an image rejected by scanning", async () => {
    const attachImage = vi.fn(() => Promise.resolve());
    const deactivateFile = vi.fn(() => Promise.resolve());
    const onState = vi.fn();

    await expect(
      replaceMenuItemImage(
        new File(["infected"], "menu.png", { type: "image/png" }),
        "old-file",
        {
          requestUpload: () =>
            Promise.resolve({
              uploadRequestId: "request",
              safeDisplayFilename: "menu.png",
              upload: {
                uploadUrl: "https://private.invalid/upload",
                expiresAt: "2027-07-30T00:00:00Z",
                requiredHeaders: {},
              },
            }),
          uploadPrivate: () => Promise.resolve(),
          completeUpload: () =>
            Promise.resolve({
              id: "infected-file",
              scanStatus: "INFECTED",
              status: "QUARANTINED",
            }),
          readFileStatus: () =>
            Promise.reject(new Error("terminal scan must not be polled")),
          now: () => Date.parse("2026-08-22T00:00:00Z"),
          attachImage,
          deactivateFile,
          onState,
        },
      ),
    ).rejects.toThrow("Uploaded file was rejected: malware-detected");
    expect(onState).toHaveBeenCalledWith("rejected");
    expect(attachImage).not.toHaveBeenCalled();
    expect(deactivateFile).not.toHaveBeenCalled();
  });

  it("displays a specific localized reason for image rejection classes", () => {
    expect(
      describeImageUploadFailure(
        new UploadRejectedError("malware-detected", {
          fileId: "file",
          scanStatus: "INFECTED",
          status: "REJECTED",
        }),
        "en",
      ),
    ).toEqual({
      state: "rejected",
      message: "Image upload failed: the security scan detected malware.",
    });
    expect(
      describeImageUploadFailure(
        new UploadRejectedError("scan-failed", {
          fileId: "file",
          scanStatus: "FAILED",
          status: "QUARANTINED",
        }),
        "ar",
      ).message,
    ).toBe("تعذر رفع الصورة: تعذر إكمال الفحص الأمني وتم عزل الملف.");
    expect(
      describeImageUploadFailure(
        new MenuImageValidationError([
          "File extension is not allowed.",
          "File exceeds the allowed size.",
        ]),
        "en",
      ).message,
    ).toContain("only PNG, JPEG, and WebP filename extensions are allowed");
    expect(
      describeImageUploadFailure(new PrivateUploadError(403), "en").message,
    ).toContain("file storage rejected the upload (HTTP 403)");
  });

  it("enforces a one-megabyte maximum for menu item images", () => {
    expect(() => {
      validateMenuImage(
        new File([new Uint8Array(1024 * 1024)], "menu.png", {
          type: "image/png",
        }),
      );
    }).not.toThrow();
    expect(() => {
      validateMenuImage(
        new File([new Uint8Array(1024 * 1024 + 1)], "menu.png", {
          type: "image/png",
        }),
      );
    }).toThrow(MenuImageValidationError);
    expect(
      describeImageUploadFailure(
        new MenuImageValidationError(["File exceeds the allowed size."]),
        "en",
      ).message,
    ).toContain("1 MB size limit");
  });

  it("renders the image rejection reason as an accessible error message", () => {
    render(
      <ItemEditorPage
        imageError="Image upload failed: the security scan detected malware."
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          item: adaptItemEditor(dto),
          canSave: true,
          canManageFiles: true,
          related: {
            imageState: "rejected",
            modifierCount: null,
            specificationCount: null,
            outletAvailabilityCount: null,
          },
        }}
      />,
    );

    expect(screen.getByText("Rejected")).toHaveAttribute(
      "data-file-state",
      "rejected",
    );
    expect(screen.getByRole("alert")).toHaveTextContent(
      "security scan detected malware",
    );
  });

  it("shows an explicit successful image outcome and the selected filename", () => {
    render(
      <ItemEditorPage
        imageFilename="new-menu-image.webp"
        imageSuccess="new-menu-image.webp uploaded successfully and passed the security scan. Save the item changes to apply it."
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          item: adaptItemEditor(dto),
          canSave: true,
          canManageFiles: true,
          related: {
            imageState: "clean-active",
            modifierCount: null,
            specificationCount: null,
            outletAvailabilityCount: null,
          },
        }}
      />,
    );

    expect(screen.getByText("new-menu-image.webp")).toBeInTheDocument();
    expect(screen.getByText(/uploaded successfully/u)).toHaveAttribute(
      "role",
      "status",
    );
    expect(
      screen.getByLabelText("Upload or replace private image"),
    ).toHaveAccessibleDescription(/up to 1 MB/u);
  });

  it("disables another image selection while an upload is unresolved", () => {
    render(
      <ItemEditorPage
        imageFilename="pending.png"
        imageUploading
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          item: adaptItemEditor(dto),
          canSave: true,
          canManageFiles: true,
          related: {
            imageState: "scan-pending",
            modifierCount: null,
            specificationCount: null,
            outletAvailabilityCount: null,
          },
        }}
        onUploadImage={vi.fn()}
      />,
    );

    expect(
      screen.getByLabelText("Upload or replace private image"),
    ).toBeDisabled();
    expect(screen.getByText("Security scan pending")).toBeInTheDocument();
  });

  it("passes the chosen image file into the upload workflow", () => {
    const onUploadImage = vi.fn();
    render(
      <ItemEditorPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          item: adaptItemEditor(dto),
          canSave: true,
          canManageFiles: true,
        }}
        onUploadImage={onUploadImage}
      />,
    );
    const image = new File(["image"], "chosen.png", { type: "image/png" });
    const input = screen.getByLabelText("Upload or replace private image");

    fireEvent.change(input, { target: { files: [image] } });

    expect(onUploadImage).toHaveBeenCalledWith(image);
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
