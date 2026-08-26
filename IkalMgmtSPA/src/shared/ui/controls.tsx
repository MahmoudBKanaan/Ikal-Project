import type {
  ButtonHTMLAttributes,
  InputHTMLAttributes,
  PropsWithChildren,
  SelectHTMLAttributes,
  TextareaHTMLAttributes,
} from "react";
import { SpaLink } from "./SpaLink";

export function Button(props: ButtonHTMLAttributes<HTMLButtonElement>) {
  return (
    <button {...props} className={`control button ${props.className ?? ""}`} />
  );
}
export function IconButton({
  label,
  ...props
}: ButtonHTMLAttributes<HTMLButtonElement> & { readonly label: string }) {
  return (
    <button
      {...props}
      aria-label={label}
      className={`control icon-button ${props.className ?? ""}`}
    />
  );
}
export function TextInput(props: InputHTMLAttributes<HTMLInputElement>) {
  return (
    <input
      {...props}
      className={`control input ${props.className ?? ""}`}
      type={props.type ?? "text"}
    />
  );
}
export function TextArea(props: TextareaHTMLAttributes<HTMLTextAreaElement>) {
  return (
    <textarea
      {...props}
      className={`control textarea ${props.className ?? ""}`}
    />
  );
}
export function Select(props: SelectHTMLAttributes<HTMLSelectElement>) {
  return (
    <select {...props} className={`control select ${props.className ?? ""}`} />
  );
}
export function Checkbox(props: InputHTMLAttributes<HTMLInputElement>) {
  return (
    <input
      {...props}
      className={`control checkbox ${props.className ?? ""}`}
      type="checkbox"
    />
  );
}
export function Radio(props: InputHTMLAttributes<HTMLInputElement>) {
  return (
    <input
      {...props}
      className={`control radio ${props.className ?? ""}`}
      type="radio"
    />
  );
}
export function Toggle(props: InputHTMLAttributes<HTMLInputElement>) {
  return (
    <input
      {...props}
      className={`control toggle ${props.className ?? ""}`}
      role="switch"
      type="checkbox"
    />
  );
}
export function DateInput(props: InputHTMLAttributes<HTMLInputElement>) {
  return <input {...props} className="control input" type="date" />;
}
export function TimeInput(props: InputHTMLAttributes<HTMLInputElement>) {
  return <input {...props} className="control input" type="time" />;
}
export function FileInput(props: InputHTMLAttributes<HTMLInputElement>) {
  return <input {...props} className="control input" type="file" />;
}
export function ComboBox({
  options,
  ...props
}: InputHTMLAttributes<HTMLInputElement> & {
  readonly options: readonly string[];
}) {
  const listId = `${props.id ?? "combobox"}-options`;
  return (
    <>
      <input {...props} className="control input" list={listId} />
      <datalist id={listId}>
        {options.map((option) => (
          <option key={option} value={option} />
        ))}
      </datalist>
    </>
  );
}
export function Link({
  href,
  children,
}: PropsWithChildren<{ readonly href: string }>) {
  return (
    <SpaLink className="control link" href={href}>
      {children}
    </SpaLink>
  );
}
