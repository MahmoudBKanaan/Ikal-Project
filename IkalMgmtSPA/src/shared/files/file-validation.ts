import { safeDisplayFilename } from "@shared/localization/unicode-text";

export interface FileUsabilityConstraints {
  readonly allowedExtensions: readonly string[];
  readonly allowedMimeTypes: readonly string[];
  readonly maximumSizeBytes: number;
}

export interface FileCandidate {
  readonly name: string;
  readonly type: string;
  readonly size: number;
}

export function validateFileUsability(
  file: FileCandidate,
  constraints: FileUsabilityConstraints,
): readonly string[] {
  const errors: string[] = [];
  let displayName: string;
  try {
    displayName = safeDisplayFilename(file.name).value;
  } catch {
    errors.push("Filename contains unsupported characters.");
    return Object.freeze(errors);
  }
  const extensionIndex = displayName.lastIndexOf(".");
  const extension =
    extensionIndex < 0 ? "" : displayName.slice(extensionIndex).toLowerCase();
  if (
    !constraints.allowedExtensions
      .map((value) => value.toLowerCase())
      .includes(extension)
  ) {
    errors.push("File extension is not allowed.");
  }
  if (!constraints.allowedMimeTypes.includes(file.type)) {
    errors.push("Declared file type is not allowed.");
  }
  if (file.size > constraints.maximumSizeBytes) {
    errors.push("File exceeds the allowed size.");
  }
  return Object.freeze(errors);
}
