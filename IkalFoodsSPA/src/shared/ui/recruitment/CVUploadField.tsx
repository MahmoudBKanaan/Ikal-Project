import { BidiText } from '@shared/i18n/BidiText';
import { Button } from '@shared/ui/Button/Button';
import { classNames } from '@shared/ui/class-names';
import { Icon } from '@shared/ui/Icon/Icon';
import { ProgressIndicator } from '@shared/ui/ProgressIndicator/ProgressIndicator';
import { useId, useRef } from 'react';

export type CvUploadPhase =
  | 'idle'
  | 'selected'
  | 'uploading'
  | 'scan-pending'
  | 'clean'
  | 'rejected'
  | 'error';

export type CVUploadFieldProps = {
  accept?: string;
  className?: string;
  disabled?: boolean;
  errorText?: string;
  helperText?: string;
  label: string;
  maxSizeLabel?: string;
  onRemove?: () => void;
  onRetry?: () => void;
  onSelectFile?: (file: File) => void;
  phase: CvUploadPhase;
  progressPercent?: number;
  removeLabel: string;
  retryLabel: string;
  selectLabel: string;
  /** Safe display filename only — never signed URLs. */
  fileName?: string | null;
  statusLabel?: string;
};

/**
 * CV upload control with select/progress/scan/rejected states (M-017).
 * Does not log or render signed URLs or completion tokens.
 */
export function CVUploadField({
  accept = '.pdf,.doc,.docx,application/pdf',
  className,
  disabled = false,
  errorText,
  fileName,
  helperText,
  label,
  maxSizeLabel,
  onRemove,
  onRetry,
  onSelectFile,
  phase,
  progressPercent,
  removeLabel,
  retryLabel,
  selectLabel,
  statusLabel,
}: CVUploadFieldProps) {
  const inputId = useId();
  const inputRef = useRef<HTMLInputElement>(null);
  const busy = phase === 'uploading' || phase === 'scan-pending';
  const canSelect = !disabled && (phase === 'idle' || phase === 'rejected' || phase === 'error');

  return (
    <div
      className={classNames('cv-upload', className)}
      data-phase={phase}
      data-disabled={disabled ? true : undefined}
    >
      <div className="cv-upload__header">
        <label className="m3-field__label" htmlFor={inputId}>
          {label}
        </label>
        {maxSizeLabel ? <p className="cv-upload__limits type-body-small">{maxSizeLabel}</p> : null}
      </div>

      <input
        accept={accept}
        className="cv-upload__input"
        disabled={!canSelect}
        id={inputId}
        onChange={(event) => {
          const file = event.target.files?.[0];
          if (file) onSelectFile?.(file);
          event.target.value = '';
        }}
        ref={inputRef}
        type="file"
      />

      <div className="cv-upload__panel m3-surface-tone m3-surface-tone--container-low">
        <Icon className="cv-upload__icon" decorative name="uploadFile" />
        <div className="cv-upload__copy">
          {fileName ? (
            <p className="cv-upload__filename type-body-medium">
              <BidiText kind="filename">{fileName}</BidiText>
            </p>
          ) : (
            <p className="cv-upload__prompt type-body-medium">{selectLabel}</p>
          )}
          {statusLabel ? (
            <p className="cv-upload__status type-label-medium">{statusLabel}</p>
          ) : null}
          {helperText && !errorText ? (
            <p className="cv-upload__helper type-body-small">{helperText}</p>
          ) : null}
          {errorText ? (
            <p className="cv-upload__error type-body-small" role="alert">
              {errorText}
            </p>
          ) : null}
        </div>
      </div>

      {phase === 'uploading' || phase === 'scan-pending' ? (
        <ProgressIndicator
          className="cv-upload__progress"
          label={statusLabel ?? label}
          value={phase === 'uploading' ? progressPercent : undefined}
          variant="linear"
        />
      ) : null}

      <div className="cv-upload__actions">
        {canSelect ? (
          <Button
            disabled={disabled}
            onClick={() => {
              inputRef.current?.click();
            }}
            type="button"
            variant="tonal"
          >
            {selectLabel}
          </Button>
        ) : null}
        {fileName && onRemove && phase !== 'uploading' ? (
          <Button disabled={busy || disabled} onClick={onRemove} type="button" variant="text">
            {removeLabel}
          </Button>
        ) : null}
        {(phase === 'rejected' || phase === 'error') && onRetry ? (
          <Button disabled={disabled} onClick={onRetry} type="button" variant="filled">
            {retryLabel}
          </Button>
        ) : null}
      </div>
    </div>
  );
}
