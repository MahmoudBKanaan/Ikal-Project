import type { AnchorHTMLAttributes, PropsWithChildren } from "react";
import { Link } from "react-router-dom";

export function SpaLink({
  href,
  children,
  ...props
}: PropsWithChildren<
  AnchorHTMLAttributes<HTMLAnchorElement> & { readonly href: string }
>) {
  return (
    <Link {...props} to={href}>
      {children}
    </Link>
  );
}
