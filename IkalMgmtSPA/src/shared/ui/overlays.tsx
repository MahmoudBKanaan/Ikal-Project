import { useId, useState, type ReactNode } from "react";
import { useFocusLayer } from "./use-focus-layer";

export function Modal({
  title,
  children,
  onClose,
}: {
  readonly title: string;
  readonly children: ReactNode;
  readonly onClose: () => void;
}) {
  const titleId = useId();
  const dialogRef = useFocusLayer<HTMLDialogElement>(onClose);
  return (
    <dialog aria-labelledby={titleId} open ref={dialogRef}>
      <h2 id={titleId}>{title}</h2>
      {children}
      <button onClick={onClose} type="button">
        Close
      </button>
    </dialog>
  );
}
export function ConfirmationDialog({
  title,
  message,
  onConfirm,
  onCancel,
}: {
  readonly title: string;
  readonly message: string;
  readonly onConfirm: () => void;
  readonly onCancel: () => void;
}) {
  const titleId = useId();
  const dialogRef = useFocusLayer<HTMLDialogElement>(onCancel);
  return (
    <dialog aria-labelledby={titleId} open ref={dialogRef}>
      <h2 id={titleId}>{title}</h2>
      <p>{message}</p>
      <button onClick={onCancel} type="button">
        Cancel
      </button>
      <button onClick={onConfirm} type="button">
        Confirm
      </button>
    </dialog>
  );
}
export function Drawer({
  label,
  children,
  onClose,
}: {
  readonly label: string;
  readonly children: ReactNode;
  readonly onClose: () => void;
}) {
  const drawerRef = useFocusLayer<HTMLDivElement>(onClose);
  return (
    <div
      aria-label={label}
      aria-modal="true"
      className="drawer"
      ref={drawerRef}
      role="dialog"
      tabIndex={-1}
    >
      {children}
    </div>
  );
}
export function BottomSheet({
  label,
  children,
  onClose,
}: {
  readonly label: string;
  readonly children: ReactNode;
  readonly onClose: () => void;
}) {
  const sheetRef = useFocusLayer<HTMLDivElement>(onClose);
  return (
    <div
      aria-label={label}
      aria-modal="true"
      className="bottom-sheet"
      ref={sheetRef}
      role="dialog"
      tabIndex={-1}
    >
      {children}
    </div>
  );
}
export function Popover({
  trigger,
  children,
}: {
  readonly trigger: string;
  readonly children: ReactNode;
}) {
  return (
    <details className="popover">
      <summary>{trigger}</summary>
      {children}
    </details>
  );
}
export function Tooltip({
  label,
  children,
}: {
  readonly label: string;
  readonly children: ReactNode;
}) {
  const id = useId();
  return (
    <span>
      <button aria-describedby={id} className="tooltip-trigger" type="button">
        {children}
      </button>
      <span id={id} role="tooltip">
        {label}
      </span>
    </span>
  );
}
export function Menu({
  label,
  items,
}: {
  readonly label: string;
  readonly items: readonly string[];
}) {
  return (
    <nav aria-label={label}>
      <menu>
        {items.map((item) => (
          <li key={item}>
            <button type="button">{item}</button>
          </li>
        ))}
      </menu>
    </nav>
  );
}
export function Tabs({
  labels,
  panels,
}: {
  readonly labels: readonly string[];
  readonly panels: readonly ReactNode[];
}) {
  const [active, setActive] = useState(0);
  const instanceId = useId();
  return (
    <div>
      <div role="tablist">
        {labels.map((label, index) => (
          <button
            aria-controls={`${instanceId}-panel-${String(index)}`}
            aria-selected={active === index}
            id={`${instanceId}-tab-${String(index)}`}
            key={label}
            onClick={() => {
              setActive(index);
            }}
            role="tab"
            type="button"
          >
            {label}
          </button>
        ))}
      </div>
      {panels.map((panel, index) => (
        <div
          aria-labelledby={`${instanceId}-tab-${String(index)}`}
          hidden={active !== index}
          id={`${instanceId}-panel-${String(index)}`}
          key={index}
          role="tabpanel"
        >
          {panel}
        </div>
      ))}
    </div>
  );
}
export function Accordion({
  items,
}: {
  readonly items: readonly {
    readonly title: string;
    readonly content: ReactNode;
  }[];
}) {
  return (
    <div>
      {items.map((item) => (
        <details key={item.title}>
          <summary>{item.title}</summary>
          {item.content}
        </details>
      ))}
    </div>
  );
}
export function Disclosure({
  label,
  children,
}: {
  readonly label: string;
  readonly children: ReactNode;
}) {
  return (
    <details>
      <summary>{label}</summary>
      {children}
    </details>
  );
}
