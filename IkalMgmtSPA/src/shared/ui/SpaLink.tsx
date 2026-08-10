import type {
  AnchorHTMLAttributes,
  MouseEvent,
  PropsWithChildren,
} from "react";

import { navigateTo } from "@routes/navigation";

export function SpaLink({
  href,
  onClick,
  children,
  ...props
}: PropsWithChildren<
  AnchorHTMLAttributes<HTMLAnchorElement> & { readonly href: string }
>) {
  const navigate = (event: MouseEvent<HTMLAnchorElement>) => {
    onClick?.(event);
    if (
      event.defaultPrevented ||
      event.button !== 0 ||
      event.metaKey ||
      event.ctrlKey ||
      event.shiftKey ||
      event.altKey ||
      props.target === "_blank" ||
      !href.startsWith("/")
    )
      return;
    event.preventDefault();
    navigateTo(href);
  };

  return (
    <a {...props} href={href} onClick={navigate}>
      {children}
    </a>
  );
}
