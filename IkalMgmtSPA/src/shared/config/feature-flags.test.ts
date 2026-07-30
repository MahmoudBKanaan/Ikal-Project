import { describe, expect, it } from "vitest";

import {
  branchSelectorIsEnabled,
  brandSelectorIsEnabled,
  dashboardIsEnabled,
  defaultFeatureFlags,
  legalEntitySelectorIsEnabled,
  menuListIsEnabled,
  itemEditorIsEnabled,
  priceEditorIsEnabled,
  modifierEditorIsEnabled,
  offersEditorIsEnabled,
  loyaltyIsEnabled,
  customerListIsEnabled,
  customerDetailIsEnabled,
  blacklistIsEnabled,
  ordersBoardIsEnabled,
  orderDetailIsEnabled,
} from "./feature-flags";

describe("dashboard feature gate", () => {
  it("fails closed when absent or defaulted", () => {
    expect(defaultFeatureFlags.dashboardAggregate).toBe(false);
    expect(dashboardIsEnabled({})).toBe(false);
    expect(dashboardIsEnabled({ dashboardAggregate: false })).toBe(false);
  });

  it("activates only for an explicit true value", () => {
    expect(dashboardIsEnabled({ dashboardAggregate: true })).toBe(true);
  });

  it("keeps Brand Selector disabled unless explicitly activated", () => {
    expect(defaultFeatureFlags.brandSelector).toBe(false);
    expect(brandSelectorIsEnabled({})).toBe(false);
    expect(brandSelectorIsEnabled({ brandSelector: true })).toBe(true);
  });

  it("keeps Legal Entity Selector disabled unless explicitly activated", () => {
    expect(defaultFeatureFlags.legalEntitySelector).toBe(false);
    expect(legalEntitySelectorIsEnabled({})).toBe(false);
    expect(legalEntitySelectorIsEnabled({ legalEntitySelector: true })).toBe(
      true,
    );
  });

  it("keeps Branch Selector disabled unless explicitly activated", () => {
    expect(defaultFeatureFlags.branchSelector).toBe(false);
    expect(branchSelectorIsEnabled({})).toBe(false);
    expect(branchSelectorIsEnabled({ branchSelector: true })).toBe(true);
  });

  it("keeps Menu List disabled unless explicitly activated", () => {
    expect(defaultFeatureFlags.menuList).toBe(false);
    expect(menuListIsEnabled({})).toBe(false);
    expect(menuListIsEnabled({ menuList: true })).toBe(true);
  });

  it("keeps Item Editor disabled unless explicitly activated", () => {
    expect(defaultFeatureFlags.itemEditor).toBe(false);
    expect(itemEditorIsEnabled({})).toBe(false);
    expect(itemEditorIsEnabled({ itemEditor: true })).toBe(true);
  });

  it("keeps Price Editor disabled unless explicitly activated", () => {
    expect(defaultFeatureFlags.priceEditor).toBe(false);
    expect(priceEditorIsEnabled({})).toBe(false);
    expect(priceEditorIsEnabled({ priceEditor: true })).toBe(true);
  });

  it("keeps Modifier Editor disabled unless explicitly activated", () => {
    expect(defaultFeatureFlags.modifierEditor).toBe(false);
    expect(modifierEditorIsEnabled({})).toBe(false);
    expect(modifierEditorIsEnabled({ modifierEditor: true })).toBe(true);
  });

  it("keeps Offers Editor disabled unless explicitly activated", () => {
    expect(defaultFeatureFlags.offersEditor).toBe(false);
    expect(offersEditorIsEnabled({})).toBe(false);
    expect(offersEditorIsEnabled({ offersEditor: true })).toBe(true);
  });

  it("keeps post-MVP Loyalty Settings disabled unless explicitly activated", () => {
    expect(defaultFeatureFlags.loyalty).toBe(false);
    expect(loyaltyIsEnabled({})).toBe(false);
    expect(loyaltyIsEnabled({ loyalty: true })).toBe(true);
  });

  it("keeps Customer List disabled until its contract gate is activated", () => {
    expect(defaultFeatureFlags.customerList).toBe(false);
    expect(customerListIsEnabled({})).toBe(false);
    expect(customerListIsEnabled({ customerList: true })).toBe(true);
  });

  it("keeps Customer Detail disabled until its contract is complete", () => {
    expect(defaultFeatureFlags.customerDetail).toBe(false);
    expect(customerDetailIsEnabled({})).toBe(false);
    expect(customerDetailIsEnabled({ customerDetail: true })).toBe(true);
  });

  it("keeps Blacklist disabled pending P0D-006 and HTTP contracts", () => {
    expect(defaultFeatureFlags.blacklist).toBe(false);
    expect(blacklistIsEnabled({})).toBe(false);
    expect(blacklistIsEnabled({ blacklist: true })).toBe(true);
  });

  it("keeps Orders Board disabled until exact totals and policy are approved", () => {
    expect(defaultFeatureFlags.ordersBoard).toBe(false);
    expect(ordersBoardIsEnabled({})).toBe(false);
    expect(ordersBoardIsEnabled({ ordersBoard: true })).toBe(true);
  });

  it("keeps Order Detail disabled until exact totals and actions are approved", () => {
    expect(defaultFeatureFlags.orderDetail).toBe(false);
    expect(orderDetailIsEnabled({})).toBe(false);
    expect(orderDetailIsEnabled({ orderDetail: true })).toBe(true);
  });
});
