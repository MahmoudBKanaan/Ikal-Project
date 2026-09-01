import { useState } from "react";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { ManagementFormDialog } from "@shared/ui/management-workspace";
import { textValue } from "@shared/ui/management-workspace-utils";
import {
  createBrandDestination,
  deleteBrandDestination,
  loadBrandDestinations,
  updateBrandDestination,
  type BrandDestinationWriteRequest,
} from "./api";
import {
  isAllowedBrandDestinationUrl,
  type ManagedBrandDestination,
} from "./model";

export function BrandDestinationsManager({
  brandId,
  canManage,
  locale,
}: {
  readonly brandId: string;
  readonly canManage: boolean;
  readonly locale: "ar" | "en";
}) {
  const [generation, setGeneration] = useState(0);
  const [editor, setEditor] = useState<
    ManagedBrandDestination | "create" | null
  >(null);
  const [error, setError] = useState<string | null>(null);
  const result = useBackendResource(
    JSON.stringify([locale, brandId, generation]),
    (signal) => loadBrandDestinations(locale, brandId, signal),
  );
  const ar = locale === "ar";
  const mutate = async (work: () => Promise<unknown>) => {
    setError(null);
    try {
      await work();
      setGeneration((value) => value + 1);
    } catch {
      setError(ar ? "تعذر حفظ الوجهة." : "The destination could not be saved.");
    }
  };
  return (
    <section aria-label={ar ? "وجهات العلامة" : "Brand destinations"}>
      <h3>{ar ? "الوجهات" : "Destinations"}</h3>
      {error ? <p role="alert">{error}</p> : null}
      {result.kind === "success" ? (
        <ul>
          {result.value.map((destination) => (
            <li key={destination.id}>
              <a href={destination.url} rel="noreferrer" target="_blank">
                {ar ? destination.labelAr : destination.labelEn}
              </a>{" "}
              · {destination.destinationType} · {destination.status}
              {canManage ? (
                <>
                  <button
                    onClick={() => {
                      setEditor(destination);
                    }}
                    type="button"
                  >
                    {ar ? "تعديل" : "Edit"}
                  </button>
                  <button
                    onClick={() =>
                      void mutate(() =>
                        deleteBrandDestination(locale, brandId, destination.id),
                      )
                    }
                    type="button"
                  >
                    {ar ? "حذف" : "Delete"}
                  </button>
                </>
              ) : null}
            </li>
          ))}
        </ul>
      ) : null}
      {canManage ? (
        <button
          onClick={() => {
            setEditor("create");
          }}
          type="button"
        >
          {ar ? "إضافة وجهة" : "Add destination"}
        </button>
      ) : null}
      {editor === null ? null : (
        <ManagementFormDialog
          locale={locale}
          onCancel={() => {
            setEditor(null);
          }}
          onSubmit={(data) => {
            const destinationType = (textValue(data, "destinationType") ||
              "WEBSITE") as BrandDestinationWriteRequest["destinationType"];
            const request: BrandDestinationWriteRequest = {
              destinationType,
              url: textValue(data, "url"),
              labelEn: textValue(data, "labelEn"),
              labelAr: textValue(data, "labelAr"),
              sortOrder: Number(textValue(data, "sortOrder") || "0"),
              status: (textValue(data, "status") || "ACTIVE") as
                "ACTIVE" | "INACTIVE",
              ...(editor === "create" ? {} : { version: editor.version }),
            };
            if (!isAllowedBrandDestinationUrl(destinationType, request.url)) {
              setError(
                ar
                  ? "استخدم HTTPS، أو ikal: لرابط التطبيق فقط."
                  : "Use HTTPS, or ikal: for app deep links only.",
              );
              return;
            }
            void mutate(() =>
              editor === "create"
                ? createBrandDestination(locale, brandId, request)
                : updateBrandDestination(locale, brandId, editor.id, request),
            );
            setEditor(null);
          }}
          title={ar ? "وجهة العلامة" : "Brand destination"}
        >
          <label>
            {ar ? "النوع" : "Type"}
            <select
              defaultValue={
                editor === "create" ? "WEBSITE" : editor.destinationType
              }
              name="destinationType"
            >
              {(
                [
                  "WEBSITE",
                  "APP_DEEP_LINK",
                  "PUBLIC_SPA",
                  "SOCIAL",
                  "OTHER",
                ] as const
              ).map((type) => (
                <option key={type} value={type}>
                  {type}
                </option>
              ))}
            </select>
          </label>
          <label>
            URL
            <input
              defaultValue={editor === "create" ? "" : editor.url}
              name="url"
              required
            />
          </label>
          <label>
            English label
            <input
              defaultValue={editor === "create" ? "" : editor.labelEn}
              name="labelEn"
              required
            />
          </label>
          <label>
            التسمية العربية
            <input
              defaultValue={editor === "create" ? "" : editor.labelAr}
              name="labelAr"
              required
            />
          </label>
          <label>
            {ar ? "الترتيب" : "Sort order"}
            <input
              defaultValue={editor === "create" ? "0" : editor.sortOrder}
              min="0"
              name="sortOrder"
              type="number"
            />
          </label>
          <label>
            {ar ? "الحالة" : "Status"}
            <select
              defaultValue={editor === "create" ? "ACTIVE" : editor.status}
              name="status"
            >
              <option value="ACTIVE">ACTIVE</option>
              <option value="INACTIVE">INACTIVE</option>
            </select>
          </label>
        </ManagementFormDialog>
      )}
    </section>
  );
}
