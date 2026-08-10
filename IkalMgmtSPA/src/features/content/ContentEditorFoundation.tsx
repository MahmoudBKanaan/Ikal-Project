import type { ChangeEventHandler } from "react";
import {
  AssetPicker,
  BilingualFieldGroup,
  RichTextEditorWrapper,
} from "@shared/ui/content-tools";
import type { BilingualContentDraft } from "./model";

export function ContentEditorFoundation({
  draft,
  onTitleEn,
  onTitleAr,
  onBodyEn,
  onBodyAr,
  onAsset,
}: {
  readonly draft: BilingualContentDraft;
  readonly onTitleEn: ChangeEventHandler<HTMLInputElement>;
  readonly onTitleAr: ChangeEventHandler<HTMLInputElement>;
  readonly onBodyEn: ChangeEventHandler<HTMLTextAreaElement>;
  readonly onBodyAr: ChangeEventHandler<HTMLTextAreaElement>;
  readonly onAsset: ChangeEventHandler<HTMLInputElement>;
}) {
  return (
    <div className="content-editor-split">
      <form className="content-editor-foundation">
        <BilingualFieldGroup
          legend="Title / العنوان"
          arabic={<input onChange={onTitleAr} value={draft.titleAr} />}
          english={<input onChange={onTitleEn} value={draft.titleEn} />}
        />
        <BilingualFieldGroup
          legend="Body / المحتوى"
          arabic={
            <RichTextEditorWrapper
              label="المحتوى"
              onChange={onBodyAr}
              value={draft.bodyAr}
            />
          }
          english={
            <RichTextEditorWrapper
              label="Body"
              onChange={onBodyEn}
              value={draft.bodyEn}
            />
          }
        />
        <AssetPicker onChange={onAsset} />
        <p role="note">
          Reorder, protected preview, version note, and publication are
          unavailable until their server contracts are approved.
        </p>
      </form>
      <aside aria-label="Local draft summary" className="content-local-summary">
        <h2>{draft.titleEn || "Untitled draft"}</h2>
        <p>{draft.titleAr || "مسودة بلا عنوان"}</p>
        <p>
          This is a local text summary, not a public or server-authoritative
          preview.
        </p>
      </aside>
    </div>
  );
}
