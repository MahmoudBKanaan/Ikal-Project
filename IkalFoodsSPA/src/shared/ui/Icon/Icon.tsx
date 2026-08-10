import '@material-symbols/font-400/rounded.css';

import { iconRegistry, isDirectionalIcon } from './icon-registry';

import type { IconName } from './icon-registry';

type DecorativeIconProps = {
  decorative: true;
  label?: never;
};

type InformativeIconProps = {
  decorative?: false;
  label: string;
};

type IconProps = (DecorativeIconProps | InformativeIconProps) & {
  className?: string;
  name: IconName;
};

export function Icon({ className = '', decorative = false, label, name }: IconProps) {
  const classes = ['material-symbols-rounded', 'ikal-icon', className].filter(Boolean).join(' ');
  const directional = isDirectionalIcon(name) || undefined;

  if (decorative) {
    return (
      <span
        aria-hidden="true"
        className={classes}
        data-directional-icon={directional}
        translate="no"
      >
        {iconRegistry[name]}
      </span>
    );
  }

  return (
    <span
      aria-label={label}
      className={classes}
      data-directional-icon={directional}
      role="img"
      translate="no"
    >
      {iconRegistry[name]}
    </span>
  );
}
