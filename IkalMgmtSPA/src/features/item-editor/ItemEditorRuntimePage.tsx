import { useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import type { FileDisplayState } from "@shared/files/file-state";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import {
  activateItem,
  createItem,
  deactivateItem,
  deactivateMenuImage,
  loadItemEditor,
  loadItemKitchens,
  loadItemOutletAvailability,
  loadItemOutlets,
  loadItemPreview,
  loadSelectableCategories,
  loadSelectableMenus,
  setItemAvailability,
  updateItem,
  uploadMenuImage,
} from "./api";
import { ItemEditorPage } from "./ItemEditorPage";
import { ItemGroupAssignmentListsRuntime } from "./ItemGroupAssignmentLists";
import {
  createPrice,
  loadPriceContext,
  loadPrices,
  updatePrice,
} from "../price-editor/api";
import { describeImageUploadFailure } from "./image-upload-error";
import {
  createItemDraft,
  type ItemEditorViewModel,
  type ItemEditorState,
  type ItemPreviewState,
} from "./model";

function emptyToNull(value: string | undefined): string | null {
  return value === undefined || value === "" ? null : value;
}

export function ItemEditorRuntimePage(props: {
  readonly itemId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const creating = props.itemId === "new";
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const requestedMenuId = creating ? (searchParams.get("menuId") ?? "") : "";
  const requestedCategoryId = creating
    ? (searchParams.get("categoryId") ?? "")
    : "";
  const [mutationGeneration, setMutationGeneration] = useState(0);
  const [mutationState, setMutationState] = useState<ItemEditorState | null>(
    null,
  );
  const [savedItem, setSavedItem] = useState<ItemEditorViewModel | null>(null);
  const [saveFeedback, setSaveFeedback] = useState<{
    readonly kind: "success" | "error";
    readonly message: string;
  } | null>(null);
  const [previewState, setPreviewState] = useState<ItemPreviewState>({
    kind: "idle",
  });
  const [imageFileId, setImageFileId] = useState<string | null | undefined>();
  const [imageState, setImageState] = useState<FileDisplayState | null>(null);
  const [imageFilename, setImageFilename] = useState<string | null>(null);
  const [imageError, setImageError] = useState<string | null>(null);
  const [imageSuccess, setImageSuccess] = useState<string | null>(null);
  const [priceState, setPriceState] = useState<
    | "idle"
    | "submitting"
    | "success"
    | "permission-limited"
    | "rate-limited"
    | "offline"
    | "validation"
    | "conflict"
    | "integration-error"
  >("idle");
  const [priceMutationGeneration, setPriceMutationGeneration] = useState(0);
  const mayReadKitchens = sessionHasPermission(
    props.session,
    Permission.KitchenRead,
  );
  const canManageAvailability = sessionHasPermission(
    props.session,
    Permission.MenuAvailabilityManage,
  );
  const canManagePrices = sessionHasPermission(
    props.session,
    Permission.MenuPriceManage,
  );
  const brandId = props.scope.brand?.id;
  const companyId = props.scope.company?.id;

  const result = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      props.itemId,
      requestedMenuId,
      requestedCategoryId,
      mutationGeneration,
      mayReadKitchens,
    ]),
    async (signal) => {
      if (brandId === undefined || companyId === undefined) {
        throw new Error("A company and brand scope are required");
      }
      const [item, menus, outlets, kitchens, outletAvailability] =
        await Promise.all([
          creating
            ? Promise.resolve({
                ...createItemDraft(companyId, brandId),
                menuId: requestedMenuId,
                menuCategoryId: requestedCategoryId,
              })
            : loadItemEditor(props.locale, props.itemId, signal),
          loadSelectableMenus(props.locale, brandId, signal),
          loadItemOutlets(props.locale, companyId, brandId, signal),
          mayReadKitchens
            ? loadItemKitchens(props.locale, companyId, signal)
            : Promise.resolve([]),
          creating
            ? Promise.resolve([])
            : loadItemOutletAvailability(props.locale, props.itemId, signal),
        ]);
      const categoryGroups = await Promise.all(
        menus.map((menu) =>
          loadSelectableCategories(props.locale, menu.id, signal),
        ),
      );
      return {
        item,
        menus,
        categories: categoryGroups.flat(),
        outlets,
        kitchens,
        outletAvailability,
      };
    },
  );

  const priceResult = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      props.itemId,
      creating,
      canManagePrices,
      priceMutationGeneration,
    ]),
    async (signal) => {
      if (creating || !canManagePrices) return null;
      const [prices, context] = await Promise.all([
        loadPrices(props.locale, props.itemId, signal),
        loadPriceContext(props.locale, props.itemId, signal),
      ]);
      return {
        activePrices: prices.filter((price) => price.status === "ACTIVE"),
        context,
      };
    },
  );
  const activePrices =
    priceResult.kind === "success" && priceResult.value !== null
      ? priceResult.value.activePrices
      : [];
  const currentPrice = activePrices.length === 1 ? activePrices[0] : null;
  const priceLoadState =
    priceResult.kind === "success"
      ? activePrices.length > 1
        ? ("multiple" as const)
        : ("ready" as const)
      : priceResult.kind === "loading"
        ? ("loading" as const)
        : ("error" as const);

  const canSave = sessionHasPermission(props.session, Permission.MenuManage);
  const savedItemForRoute = savedItem?.id === props.itemId ? savedItem : null;
  const loadedState: ItemEditorState =
    result.kind === "success"
      ? {
          kind: "success",
          item: savedItemForRoute ?? result.value.item,
          canSave,
          canManageFiles:
            canSave &&
            sessionHasPermission(props.session, Permission.FileManage),
          related: {
            imageState,
            modifierCount: null,
            specificationCount: null,
            outletAvailabilityCount: result.value.outletAvailability.filter(
              (entry) => entry.available,
            ).length,
          },
        }
      : { kind: result.kind === "not-found" ? "empty" : result.kind };
  const state =
    mutationState?.kind === "submitting" && loadedState.kind !== "success"
      ? mutationState
      : loadedState;

  const mutate = async (action: () => Promise<unknown>) => {
    if (mutationState?.kind === "submitting") return;
    setMutationState({ kind: "submitting" });
    try {
      await action();
      setMutationState(null);
      setSavedItem(null);
      setMutationGeneration((value) => value + 1);
    } catch {
      setMutationState(null);
    }
  };

  const catalogue =
    result.kind === "success"
      ? result.value
      : {
          menus: [],
          categories: [],
          outlets: [],
          kitchens: [],
          outletAvailability: [],
        };

  return (
    <>
      <ItemEditorPage
        key={state.kind === "success" ? state.item.id : state.kind}
        {...props}
        state={state}
        creating={creating}
        menus={catalogue.menus}
        categories={catalogue.categories}
        outlets={catalogue.outlets}
        kitchens={catalogue.kitchens}
        outletAvailability={catalogue.outletAvailability}
        canManageAvailability={canManageAvailability}
        canManagePrices={canManagePrices}
        currentPrice={currentPrice}
        priceDefaults={
          priceResult.kind === "success" && priceResult.value !== null
            ? {
                currency: priceResult.value.context.currency,
                businessDate: priceResult.value.context.businessDate,
              }
            : undefined
        }
        priceLoadState={priceLoadState}
        priceState={priceState}
        saving={mutationState?.kind === "submitting"}
        saveFeedback={saveFeedback}
        optionsEditor={
          creating ? undefined : (
            <ItemGroupAssignmentListsRuntime
              itemId={props.itemId}
              locale={props.locale}
              scope={props.scope}
              session={props.session}
            />
          )
        }
        {...(imageFileId === undefined
          ? {}
          : { pendingImageFileId: imageFileId })}
        previewState={previewState}
        imageFilename={imageFilename}
        imageError={imageError}
        imageSuccess={imageSuccess}
        imageUploading={
          imageState === "uploading" ||
          imageState === "completing" ||
          imageState === "scan-pending"
        }
        onUploadImage={(file) => {
          setImageFilename(file.name);
          setImageError(null);
          setImageSuccess(null);
          setImageState("uploading");
          void uploadMenuImage(props.locale, file)
            .then((fileId) => {
              setImageFileId(fileId);
              setImageState("clean-active");
              setImageError(null);
              setImageSuccess(
                props.locale === "ar"
                  ? `تم رفع الصورة ${file.name} بنجاح واجتازت الفحص الأمني. احفظ تغييرات العنصر لتطبيقها.`
                  : `${file.name} uploaded successfully and passed the security scan. Save the item changes to apply it.`,
              );
            })
            .catch((error: unknown) => {
              const failure = describeImageUploadFailure(error, props.locale);
              setImageState(failure.state);
              setImageSuccess(null);
              setImageError(failure.message);
            });
        }}
        onRemoveImage={() => {
          setImageFileId(null);
          setImageState(null);
          setImageFilename(null);
          setImageError(null);
          setImageSuccess(null);
        }}
        onSavePrice={(price) => {
          if (
            creating ||
            !canManagePrices ||
            priceState === "submitting" ||
            priceResult.kind !== "success" ||
            priceResult.value === null ||
            activePrices.length > 1
          )
            return;
          setPriceState("submitting");
          const mutation =
            currentPrice === null
              ? createPrice(props.locale, props.itemId, {
                  price: price.amount,
                  currency: price.currency,
                  taxIncluded: price.taxIncluded,
                  validFrom: price.validFrom,
                  ...(props.scope.outlet?.id === undefined
                    ? {}
                    : { outletId: props.scope.outlet.id }),
                  ...(props.scope.salesChannel?.id === undefined
                    ? {}
                    : { salesChannelId: props.scope.salesChannel.id }),
                })
              : updatePrice(props.locale, currentPrice.id, {
                  price: price.amount,
                  currency: price.currency,
                  taxIncluded: price.taxIncluded,
                  validFrom: price.validFrom,
                  ...(currentPrice.validTo === null
                    ? {}
                    : { validTo: currentPrice.validTo }),
                  version: currentPrice.version,
                });
          void mutation
            .then(() => {
              setPriceState("success");
              setPriceMutationGeneration((value) => value + 1);
            })
            .catch((error: unknown) => {
              const failure = runtimeFailureKind(error);
              setPriceState(
                failure === "not-found" ? "integration-error" : failure,
              );
            });
        }}
        onPreview={() => {
          if (creating || !canSave) return;
          setPreviewState({ kind: "loading" });
          void loadItemPreview(props.locale, props.itemId)
            .then((preview) => {
              setPreviewState({ kind: "success", preview });
            })
            .catch(() => {
              setPreviewState({ kind: "error" });
            });
        }}
        onSave={(values, destination) => {
          if (
            loadedState.kind !== "success" ||
            mutationState?.kind === "submitting"
          )
            return;
          const oldImage = loadedState.item.imageFileId;
          const nextImage = imageFileId === undefined ? oldImage : imageFileId;
          const productId = loadedState.item.productId;
          const productVariantId = loadedState.item.productVariantId;
          const common = {
            menuCategoryId: values["menuCategoryId"] ?? "",
            displayNameEn: values["displayNameEn"] ?? "",
            displayNameAr: values["displayNameAr"] ?? "",
            descriptionEn: values["descriptionEn"] ?? "",
            descriptionAr: values["descriptionAr"] ?? "",
            estimatedPrepMinutes: Number(values["estimatedPrepMinutes"]),
            caloriesKcal:
              emptyToNull(values["caloriesKcal"]) === null
                ? null
                : Number(values["caloriesKcal"]),
            ...(productId === null ? {} : { productId }),
            ...(productVariantId === null ? {} : { productVariantId }),
            ...(nextImage === null ? {} : { imageFileId: nextImage }),
            ...(emptyToNull(values["preparationStation"]) === null
              ? {}
              : {
                  preparationStation: emptyToNull(
                    values["preparationStation"],
                  ) as
                    | "GRILL"
                    | "FRYER"
                    | "PREP"
                    | "BEVERAGE"
                    | "DESSERT"
                    | "PACKING",
                }),
          };
          setMutationState({ kind: "submitting" });
          setSaveFeedback(null);
          void (async () => {
            let saved: ItemEditorViewModel | null = null;
            try {
              saved = creating
                ? await createItem(props.locale, {
                    brandId: loadedState.item.brandId,
                    menuId: values["menuId"] ?? "",
                    ...common,
                  })
                : await updateItem(props.locale, props.itemId, {
                    ...common,
                    clearProduct: false,
                    clearCalories: emptyToNull(values["caloriesKcal"]) === null,
                    version: loadedState.item.version,
                  });
              if (!creating) setSavedItem(saved);
              const savedItemId = saved.id;
              if (canManageAvailability) {
                const existingByOutlet = new Map(
                  catalogue.outletAvailability.map((entry) => [
                    entry.outletId,
                    entry,
                  ]),
                );
                await Promise.all(
                  catalogue.outlets.map(async (outlet) => {
                    const kitchenId = emptyToNull(
                      values[`outletKitchen:${outlet.id}`],
                    );
                    const existing = existingByOutlet.get(outlet.id);
                    const available = kitchenId !== null;
                    if (
                      existing?.available === available &&
                      existing.kitchenId === kitchenId
                    ) {
                      return;
                    }
                    if (!available && existing?.available !== true) return;
                    await setItemAvailability(props.locale, savedItemId, {
                      outletId: outlet.id,
                      kitchenId,
                      available,
                      unavailableReasonEn: available
                        ? null
                        : "Unavailable by management",
                      unavailableReasonAr: available
                        ? null
                        : "غير متاح بواسطة الإدارة",
                    });
                  }),
                );
              }
              if (oldImage !== null && oldImage !== nextImage) {
                await deactivateMenuImage(props.locale, oldImage);
              }
              setImageFileId(undefined);
              setImageState(null);
              setImageFilename(null);
              setImageError(null);
              setImageSuccess(null);
              setSaveFeedback({
                kind: "success",
                message:
                  props.locale === "ar"
                    ? "تم حفظ تغييرات العنصر بنجاح."
                    : "Item changes were saved successfully.",
              });
              if (destination === "prices") {
                await navigate(`/menu/items/${saved.id}/prices`);
              } else if (creating) {
                await navigate(`/menu/items/${saved.id}/edit`, {
                  replace: true,
                });
              }
            } catch (error: unknown) {
              const failureKind = runtimeFailureKind(error);
              let conflictRefreshed = false;
              if (saved === null && !creating && failureKind === "conflict") {
                try {
                  const latest = await loadItemEditor(
                    props.locale,
                    props.itemId,
                  );
                  if (latest.version > loadedState.item.version) {
                    setSavedItem(latest);
                    conflictRefreshed = true;
                  }
                } catch {
                  // Preserve the loaded editor and report the original failure.
                }
              }
              setSaveFeedback({
                kind: saved === null ? "error" : "success",
                message:
                  saved !== null
                    ? props.locale === "ar"
                      ? "تم حفظ تفاصيل العنصر، ولكن تعذر إكمال بعض التغييرات المرتبطة."
                      : "Item details were saved, but some related changes could not be completed."
                    : conflictRefreshed
                      ? props.locale === "ar"
                        ? "تم تحديث هذا العنصر على الخادم. تم الاحتفاظ بتعديلاتك وتحميل أحدث إصدار. راجع التعديلات ثم اضغط حفظ التغييرات مرة أخرى."
                        : "This item was updated on the server. Your edits were preserved and the latest version was loaded. Review them, then press Save Changes again."
                      : failureKind === "conflict"
                        ? props.locale === "ar"
                          ? "تم تحديث هذا العنصر على الخادم، ولكن تعذر تحميل أحدث إصدار. أعد تحميل الصفحة وطبّق تعديلاتك مرة أخرى."
                          : "This item was updated on the server, but the latest version could not be loaded. Reload the page and reapply your changes."
                        : failureKind === "validation"
                          ? props.locale === "ar"
                            ? "تحتوي بعض تفاصيل العنصر على قيم غير صالحة. راجع الحقول وحاول مرة أخرى."
                            : "Some item details are invalid. Review the fields and try again."
                          : failureKind === "permission-limited"
                            ? props.locale === "ar"
                              ? "ليست لديك صلاحية حفظ تغييرات هذا العنصر."
                              : "You do not have permission to save changes to this item."
                            : failureKind === "offline"
                              ? props.locale === "ar"
                                ? "تعذر الوصول إلى الخادم. تحقق من اتصال الشبكة وحاول مرة أخرى."
                                : "The server could not be reached. Check the network connection and try again."
                              : props.locale === "ar"
                                ? "تعذر حفظ تغييرات العنصر. حاول مرة أخرى."
                                : "Item changes could not be saved. Please try again.",
              });
            } finally {
              setMutationState(null);
            }
          })();
        }}
        onActivate={() => {
          void mutate(() => activateItem(props.locale, props.itemId));
        }}
        onDeactivate={() => {
          void mutate(() =>
            deactivateItem(
              props.locale,
              props.itemId,
              "Deactivated from item editor",
            ),
          );
        }}
        {...(creating
          ? {}
          : {
              onSetOutletAvailability: (
                outletId: string,
                available: boolean,
                kitchenId: string | null,
              ) => {
                void (async () => {
                  const confirmed = await requestConfirmation(
                    available
                      ? "Make this item available at this outlet?"
                      : "Remove this item's availability from this outlet?",
                  );
                  if (!confirmed) return;
                  await mutate(() =>
                    setItemAvailability(props.locale, props.itemId, {
                      outletId,
                      kitchenId,
                      available,
                      unavailableReasonEn: available
                        ? null
                        : "Unavailable by management",
                      unavailableReasonAr: available
                        ? null
                        : "غير متاح بواسطة الإدارة",
                    }),
                  );
                })();
              },
            })}
      />
    </>
  );
}

export default ItemEditorRuntimePage;
