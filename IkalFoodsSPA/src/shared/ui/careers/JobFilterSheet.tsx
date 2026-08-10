import { BottomSheet } from '@shared/ui/BottomSheet/BottomSheet';
import { Button } from '@shared/ui/Button/Button';
import { Chip } from '@shared/ui/Chip/Chip';
import { classNames } from '@shared/ui/class-names';

export type JobFilterOption = Readonly<{
  label: string;
  value: string;
}>;

export type JobFilterSheetProps = {
  activeValues: readonly string[];
  closeLabel: string;
  onClose: () => void;
  onReset: () => void;
  onToggle: (value: string) => void;
  open: boolean;
  options: readonly JobFilterOption[];
  resetLabel: string;
  title: string;
  activeCountLabel?: string;
  className?: string;
};

/**
 * Allowlisted job filters in a bottom sheet with active count and reset (M-016).
 * Only options supplied by the public contract/content should be listed.
 */
export function JobFilterSheet({
  activeCountLabel,
  activeValues,
  className,
  closeLabel,
  onClose,
  onReset,
  onToggle,
  open,
  options,
  resetLabel,
  title,
}: JobFilterSheetProps) {
  const active = new Set(activeValues);

  return (
    <BottomSheet
      closeLabel={closeLabel}
      onClose={onClose}
      open={open}
      purpose="filters"
      title={title}
    >
      <div className={classNames('job-filter-sheet', className)}>
        {activeCountLabel ? (
          <p className="job-filter-sheet__count type-label-large">{activeCountLabel}</p>
        ) : null}
        <div className="job-filter-sheet__chips">
          {options.map((option) => (
            <Chip
              key={option.value}
              onClick={() => {
                onToggle(option.value);
              }}
              selected={active.has(option.value)}
              variant="filter"
            >
              {option.label}
            </Chip>
          ))}
        </div>
        <div className="job-filter-sheet__actions">
          <Button onClick={onReset} type="button" variant="text">
            {resetLabel}
          </Button>
          <Button onClick={onClose} type="button" variant="filled">
            {closeLabel}
          </Button>
        </div>
      </div>
    </BottomSheet>
  );
}
