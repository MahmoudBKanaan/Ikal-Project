# Delivery — IFM-19

Dedicated routes, not generic records:

| Route | Purpose |
| --- | --- |
| `/delivery` | Unassigned/active board |
| `/delivery/zones` | Zone serviceability (geometry, fee, estimate) |
| `/delivery/couriers` | Courier roster and availability |
| `/delivery/:deliveryId` | Detail, history, tracking, server-allowed actions |

Assignment and reassignment use `validActions` from the backend. Cross-outlet and
busy couriers are rejected. Lifecycle is
`UNASSIGNED → ASSIGNED → PICKED_UP → OUT_FOR_DELIVERY → DELIVERED`, with `FAILED`
from non-terminal states. Location updates are the only customer-tracking source.
