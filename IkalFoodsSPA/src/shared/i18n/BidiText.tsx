import type { ReactNode } from 'react';

export type BidiTextKind = 'brand' | 'email' | 'phone' | 'url' | 'filename' | 'mixed';

type BidiTextProps = {
  children: ReactNode;
  className?: string;
  kind: BidiTextKind;
};

const ltrKinds: readonly BidiTextKind[] = ['email', 'phone', 'url'];

export function BidiText({ children, className = '', kind }: BidiTextProps) {
  const direction = ltrKinds.includes(kind) ? 'ltr' : 'auto';
  const classes = ['bidi-isolate', className].filter(Boolean).join(' ');

  return (
    <bdi className={classes} data-bidi-kind={kind} dir={direction}>
      {children}
    </bdi>
  );
}
