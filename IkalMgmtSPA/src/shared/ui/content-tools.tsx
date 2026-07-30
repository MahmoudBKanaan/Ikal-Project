import type { ChangeEventHandler, ReactNode } from "react";

export function BilingualFieldGroup({
  legend,
  arabic,
  english,
}: {
  readonly legend: string;
  readonly arabic: ReactNode;
  readonly english: ReactNode;
}) {
  return (
    <fieldset className="bilingual-field-group">
      <legend>{legend}</legend>
      <div className="bilingual-field" dir="rtl" lang="ar">
        <label>العربية{arabic}</label>
      </div>
      <div className="bilingual-field" dir="ltr" lang="en">
        <label>English{english}</label>
      </div>
    </fieldset>
  );
}
export function RtlPreview({ children }: { readonly children: ReactNode }) {
  return (
    <section aria-label="RTL preview" dir="rtl" lang="ar">
      {children}
    </section>
  );
}
export function RichTextEditorWrapper({
  label,
  value,
  onChange,
}: {
  readonly label: string;
  readonly value: string;
  readonly onChange: ChangeEventHandler<HTMLTextAreaElement>;
}) {
  return (
    <label>
      {label}
      <textarea onChange={onChange} value={value} />
      <small>
        Formatting is sanitized and validated by the server before publication.
      </small>
    </label>
  );
}
export function AssetPicker({
  onChange,
}: {
  readonly onChange: ChangeEventHandler<HTMLInputElement>;
}) {
  return (
    <label>
      Asset
      <input accept="image/*" onChange={onChange} type="file" />
    </label>
  );
}
export function UploadProgress({ value }: { readonly value: number }) {
  return (
    <label>
      Upload progress
      <progress max={100} value={value}>
        {value}%
      </progress>
    </label>
  );
}
export type ScanState = "pending" | "clean" | "rejected";
export function ScanStateIndicator({ state }: { readonly state: ScanState }) {
  const labels: Record<ScanState, string> = {
    pending: "Security scan pending",
    clean: "Security scan passed",
    rejected: "File rejected",
  };
  return (
    <span aria-live="polite" className={`scan-state scan-state-${state}`}>
      {labels[state]}
    </span>
  );
}
