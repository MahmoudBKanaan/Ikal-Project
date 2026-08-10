import { Button } from '@shared/ui/Button/Button';
import { classNames } from '@shared/ui/class-names';

export type TextSizeLevel = 0 | 1 | 2 | 3;

export type TextSizeControlsProps = {
  className?: string;
  decreaseLabel: string;
  increaseLabel: string;
  level: TextSizeLevel;
  maxLevel?: TextSizeLevel;
  onChange: (level: TextSizeLevel) => void;
  resetLabel: string;
};

/**
 * Legal text size controls with visible labels (M-019).
 */
export function TextSizeControls({
  className,
  decreaseLabel,
  increaseLabel,
  level,
  maxLevel = 3,
  onChange,
  resetLabel,
}: TextSizeControlsProps) {
  return (
    <div
      className={classNames('text-size-controls', className)}
      role="group"
      aria-label={resetLabel}
    >
      <Button
        disabled={level <= 0}
        onClick={() => {
          onChange(Math.max(0, level - 1) as TextSizeLevel);
        }}
        type="button"
        variant="text"
      >
        {decreaseLabel}
      </Button>
      <Button
        onClick={() => {
          onChange(0);
        }}
        type="button"
        variant="tonal"
      >
        {resetLabel}
      </Button>
      <Button
        disabled={level >= maxLevel}
        onClick={() => {
          onChange(Math.min(maxLevel, level + 1) as TextSizeLevel);
        }}
        type="button"
        variant="text"
      >
        {increaseLabel}
      </Button>
    </div>
  );
}
