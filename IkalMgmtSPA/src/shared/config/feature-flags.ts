export interface FeatureFlags {
  readonly dashboardAggregate: boolean;
  readonly brandSelector: boolean;
  readonly legalEntitySelector: boolean;
  readonly branchSelector: boolean;
  readonly menuList: boolean;
  readonly itemEditor: boolean;
  readonly priceEditor: boolean;
  readonly modifierEditor: boolean;
  readonly offersEditor: boolean;
  readonly loyalty: boolean;
  readonly customerList: boolean;
  readonly customerDetail: boolean;
  readonly blacklist: boolean;
  readonly ordersBoard: boolean;
  readonly orderDetail: boolean;
}

export const defaultFeatureFlags: FeatureFlags = Object.freeze({
  dashboardAggregate: false,
  brandSelector: false,
  legalEntitySelector: false,
  branchSelector: false,
  menuList: false,
  itemEditor: false,
  priceEditor: false,
  modifierEditor: false,
  offersEditor: false,
  loyalty: false,
  customerList: false,
  customerDetail: false,
  blacklist: false,
  ordersBoard: false,
  orderDetail: false,
});

export function dashboardIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["dashboardAggregate"] === true;
}

export function menuListIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["menuList"] === true;
}

export function itemEditorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["itemEditor"] === true;
}

export function priceEditorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["priceEditor"] === true;
}

export function modifierEditorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["modifierEditor"] === true;
}

export function offersEditorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["offersEditor"] === true;
}

export function loyaltyIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["loyalty"] === true;
}

export function customerListIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["customerList"] === true;
}

export function customerDetailIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["customerDetail"] === true;
}

export function blacklistIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["blacklist"] === true;
}

export function ordersBoardIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["ordersBoard"] === true;
}

export function orderDetailIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["orderDetail"] === true;
}

export function branchSelectorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["branchSelector"] === true;
}

export function legalEntitySelectorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["legalEntitySelector"] === true;
}

export function brandSelectorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["brandSelector"] === true;
}
