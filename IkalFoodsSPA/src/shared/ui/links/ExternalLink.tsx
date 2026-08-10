import { Icon } from '@shared/ui/Icon/Icon';
import { useTranslation } from 'react-i18next';

import type { AnchorHTMLAttributes, PropsWithChildren } from 'react';

type ExternalLinkProps = PropsWithChildren<
  Omit<AnchorHTMLAttributes<HTMLAnchorElement>, 'aria-label' | 'href' | 'rel' | 'target'> & {
    destinationLabel: string;
    href: string;
    openInNewTab?: boolean;
  }
>;

export function ExternalLink({
  children,
  destinationLabel,
  href,
  openInNewTab = true,
  ...anchorProps
}: ExternalLinkProps) {
  const { t } = useTranslation();
  const externalContext = t('accessibility.externalDestination');

  return (
    <a
      {...anchorProps}
      aria-label={`${destinationLabel} — ${externalContext}`}
      href={href}
      rel={openInNewTab ? 'noopener noreferrer' : undefined}
      target={openInNewTab ? '_blank' : undefined}
    >
      {children}
      <Icon decorative name="externalLink" />
    </a>
  );
}
