import {
  fileStateLabels,
  type FileDisplayState,
} from "@shared/files/file-state";

export function FileStateIndicator({
  state,
}: {
  readonly state: FileDisplayState;
}) {
  return (
    <span aria-live="polite" data-file-state={state} role="status">
      {fileStateLabels[state]}
    </span>
  );
}
