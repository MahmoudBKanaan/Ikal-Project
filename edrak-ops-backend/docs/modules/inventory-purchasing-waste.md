# Inventory, Purchasing, Waste Modules

## Purpose

Manage inventory master data, stock ledger movement, purchasing, receiving, supplier bills, and waste approvals.

## Main Entities

- InventoryItem
- StorageLocation
- StockMovement
- StockBalance
- PurchaseOrder
- GoodsReceipt
- SupplierBill
- WasteEvent

## Access Policy

Inventory actions require legal entity, brand, outlet, or kitchen scope depending on the location and item.

## Rules

Inventory quantity must be changed only through stock movements.
