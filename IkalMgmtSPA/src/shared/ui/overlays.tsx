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
    <dialog aria-labelledby={titleId} aria-modal="true" open ref={dialogRef}>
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
    <dialog aria-labelledby={titleId} aria-modal="true" open ref={dialogRef}>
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
  closeLabel = "Close",
  className,
}: {
  readonly label: string;
  readonly children: ReactNode;
  readonly onClose: () => void;
  readonly closeLabel?: string;
  readonly className?: string;
}) {
  const drawerRef = useFocusLayer<HTMLDivElement>(onClose);
  return (
    <div
      aria-label={label}
      aria-modal="true"
      className={["drawer", className].filter(Boolean).join(" ")}
      ref={drawerRef}
      role="dialog"
      tabIndex={-1}
    >
      <button onClick={onClose} type="button">
        {closeLabel}
      </button>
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
      <button onClick={onClose} type="button">
        Close
      </button>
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
  if (labels.length === 0 || labels.length !== panels.length)
    throw new TypeError("Tabs require matching non-empty labels and panels");
  const activate = (index: number) => {
    const next = (index + labels.length) % labels.length;
    setActive(next);
    queueMicrotask(() => {
      document.getElementById(`${instanceId}-tab-${String(next)}`)?.focus();
    });
  };
  return (
    <div className="tabs">
      <div aria-label="Sections" role="tablist">
        {labels.map((label, index) => (
          <button
            aria-controls={`${instanceId}-panel-${String(index)}`}
            aria-selected={active === index}
            id={`${instanceId}-tab-${String(index)}`}
            key={label}
            onClick={() => {
              setActive(index);
            }}
            onKeyDown={(event) => {
              const rtl =
                getComputedStyle(event.currentTarget).direction === "rtl";
              if (event.key === "Home") activate(0);
              else if (event.key === "End") activate(labels.length - 1);
              else if (event.key === "ArrowRight")
                activate(index + (rtl ? -1 : 1));
              else if (event.key === "ArrowLeft")
                activate(index + (rtl ? 1 : -1));
              else return;
              event.preventDefault();
            }}
            role="tab"
            tabIndex={active === index ? 0 : -1}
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
