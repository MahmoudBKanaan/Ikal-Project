export type FieldSupportProps = {
  /** Explicit visible label text — never placeholder-only. */
  label: string;
  helperText?: string;
  errorText?: string;
  optional?: boolean;
  disabled?: boolean;
  className?: string;
  id?: string;
};
