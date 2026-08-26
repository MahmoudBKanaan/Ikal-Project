import { createSafeSupportReference } from "@shared/api/client/support-reference";
import type { SafeSupportIds } from "@shared/api/client/transport-state";
import { BidiValue } from "@shared/localization/BidiText";

export function SupportReferences({ ids }: { readonly ids: SafeSupportIds }) {
  const reference = createSafeSupportReference(ids);
  if (reference === null) return null;
  return (
    <dl aria-label="Support references" className="support-references">
      {reference.requestId === null ? null : (
        <div>
          <dt>Request reference</dt>
          <dd>
            <BidiValue kind="id">{reference.requestId}</BidiValue>
          </dd>
        </div>
      )}
      {reference.correlationId === null ? null : (
        <div>
          <dt>Correlation reference</dt>
          <dd>
            <BidiValue kind="id">{reference.correlationId}</BidiValue>
          </dd>
        </div>
      )}
    </dl>
  );
}
