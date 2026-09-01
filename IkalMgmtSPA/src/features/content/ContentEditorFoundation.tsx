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
      <div className="content-editor-foundation">
        <header className="content-panel-heading">
          <div>
            <span className="content-page-eyebrow">Bilingual content</span>
            <h2>Page content / محتوى الصفحة</h2>
          </div>
        </header>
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
          Formatting is sanitized by the server. Publication uses a separate
          publish permission and confirmation.
        </p>
      </div>
      <aside aria-label="Local draft summary" className="content-local-summary">
        <span className="content-page-eyebrow">Draft summary</span>
        <h2>{draft.titleEn || "Untitled draft"}</h2>
        <p className="content-local-summary__arabic">
          {draft.titleAr || "مسودة بلا عنوان"}
        </p>
        <p>
          This is a local text summary, not a public or server-authoritative
          preview.
        </p>
      </aside>
    </div>
  );
}
