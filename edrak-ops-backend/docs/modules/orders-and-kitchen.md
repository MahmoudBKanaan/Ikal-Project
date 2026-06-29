# Orders and Kitchen Modules

## Purpose

Manage orders, platform order payloads, order status history, kitchen tickets, stations, and cloud kitchen routing.

## Main Entities

- Order
- OrderItem
- OrderStatusHistory
- PlatformOrderPayload
- KitchenTicket
- KitchenTicketItem
- KitchenStation

## Access Policy

Order access may require legal entity, brand, outlet, and kitchen scope.

## Compatibility

Order completion can trigger inventory movements, accounting events, loyalty events, customer history, analytics, and audit events.
