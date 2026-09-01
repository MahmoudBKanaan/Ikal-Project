# Delivery — IFM-19

Dedicated routes, not generic records:

| Route                   | Purpose                                                                         |
| ----------------------- | ------------------------------------------------------------------------------- |
| `/delivery`             | Unassigned/active board                                                         |
| `/delivery/zones`       | Zone serviceability (geometry, fee, estimate)                                   |
| `/delivery/carriers`    | Carrier details, capacity, eligibility, assignment rules, and WhatsApp delivery |
| `/delivery/:deliveryId` | Detail, history, tracking, server-allowed actions                               |

Assignment and reassignment use `validActions` from the backend. Cross-outlet and
busy couriers are rejected. Lifecycle is
`UNASSIGNED → ASSIGNED → PICKED_UP → OUT_FOR_DELIVERY → DELIVERED`, with `FAILED`
from non-terminal states. Location updates are the only customer-tracking source.

Carrier active load is derived from live deliveries in `ASSIGNED`, `PICKED_UP`, or
`OUT_FOR_DELIVERY`. Terminal `DELIVERED` and `FAILED` deliveries do not consume
capacity. The visible delivery routes refresh every 15 seconds and immediately
after local mutations so board and carrier-management counts remain synchronized.
