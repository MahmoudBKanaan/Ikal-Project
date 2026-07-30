/**
 * menu module (SKB-aligned modular monolith package).
 *
 * <p>Brand menus, items, prices, modifiers, and availability (MVP).
 *
 * <p>Owns: Menu, MenuCategory, MenuItem, MenuItemPrice, ModifierGroup, Modifier, and the ordered
 * MenuItemModifierGroup association, ItemSpecification, ItemSpecificationOption, and
 * BranchAvailability (implemented).
 * Duplicate/alias/separate-SKU decisions are stored as MenuItemClarification records and never
 * merge menu items automatically.
 *
 * <p>Authority: SKB sections 6.4, 19.4-19.13.
 *
 * <p>Standard subpackages: domain, repository, service, api, dto, mapper, event
 * (SKB section 6.5). Optional policy, validation, command, query, integration where needed.
 */
package com.ikal.ops.menu;
