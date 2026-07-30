import { useState } from "react";

export function OtpCodeInput({
  label,
  disabled = false,
}: {
  readonly label: string;
  readonly disabled?: boolean;
}) {
  const [value, setValue] = useState("");
  return (
    <div className="otp-code-input">
      <label htmlFor="otp-code">{label}</label>
      <div aria-hidden="true" className="otp-code-cells">
        {Array.from({ length: 6 }, (_, index) => (
          <span className="otp-code-cell" key={index}>
            {value[index] ?? ""}
          </span>
        ))}
      </div>
      <input
        aria-describedby="otp-code-format"
        autoComplete="one-time-code"
        className="otp-code-logical-input"
        dir="ltr"
        disabled={disabled}
        id="otp-code"
        inputMode="numeric"
        maxLength={6}
        name="otp"
        onChange={(event) => {
          setValue(event.currentTarget.value.replace(/\D/gu, "").slice(0, 6));
        }}
        onPaste={(event) => {
          event.preventDefault();
          setValue(
            event.clipboardData.getData("text").replace(/\D/gu, "").slice(0, 6),
          );
        }}
        pattern="[0-9]{6}"
        value={value}
      />
      <span id="otp-code-format">6 digits</span>
    </div>
  );
}
