import { useState } from "react";

import { Toast } from "@shared/ui/data-display";

export interface HighRiskSuccessReceipt {
  readonly receiptId: string;
  readonly message: string;
  readonly completedAt: string;
}

export function HighRiskSuccessConfirmation({
  receipt,
}: {
  readonly receipt: HighRiskSuccessReceipt;
}) {
  const [showToast, setShowToast] = useState(true);
  return (
    <>
      {showToast ? (
        <div>
          <Toast message={receipt.message} />
          <button
            aria-label="Dismiss success notification"
            onClick={() => {
              setShowToast(false);
            }}
            type="button"
          >
            Dismiss
          </button>
        </div>
      ) : null}
      <section aria-label="Action confirmation">
        <h2>Action completed</h2>
        <p>{receipt.message}</p>
        <dl>
          <dt>Receipt</dt>
          <dd>{receipt.receiptId}</dd>
          <dt>Completed</dt>
          <dd>{receipt.completedAt}</dd>
        </dl>
      </section>
    </>
  );
}
