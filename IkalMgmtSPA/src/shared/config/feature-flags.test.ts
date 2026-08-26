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
  deliveryOrchestrationIsEnabled,
  complaintsIsEnabled,
  publicContentEditorIsEnabled,
  brandsManagementIsEnabled,
  inventoryIsEnabled,
  usersManagementIsEnabled,
  rolesManagementIsEnabled,
  scopesManagementIsEnabled,
  hiringPostEditorIsEnabled,
  applicationsListIsEnabled,
  applicationDetailIsEnabled,
  employeeListIsEnabled,
  employeeDetailIsEnabled,
  employeeFormIsEnabled,
  payrollIsEnabled,
  hireWorkflowIsEnabled,
  terminationWorkflowIsEnabled,
  hrRequestsIsEnabled,
  auditEventsIsEnabled,
  developmentProfileFeatureFlags,
  enforceBackendBackedFeatureFlags,
} from "./feature-flags";

describe("dashboard feature gate", () => {
  it("activates only retained local-development modules", () => {
    const requested = Object.fromEntries(
      Object.keys(defaultFeatureFlags).map((key) => [key, true]),
    );
    const effective = enforceBackendBackedFeatureFlags(requested);

    expect(effective).toEqual(developmentProfileFeatureFlags);
    expect(effective).toMatchObject({
      dashboardAggregate: true,
      brandSelector: true,
      legalEntitySelector: true,
      branchSelector: true,
      menuList: true,
      complaints: true,
      applicationsList: true,
      customerList: true,
      customerDetail: true,
      ordersBoard: true,
      usersManagement: true,
      rolesManagement: true,
      employeeList: true,
      modifierEditor: true,
      settings: true,
      reports: true,
      loyalty: true,
      deliveryOrchestration: true,
    });
  });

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

  it("keeps Delivery disabled until the post-MVP backend module is activated", () => {
    expect(defaultFeatureFlags.deliveryOrchestration).toBe(false);
    expect(deliveryOrchestrationIsEnabled({})).toBe(false);
    expect(
      deliveryOrchestrationIsEnabled({ deliveryOrchestration: true }),
    ).toBe(true);
  });

  it("keeps Complaints disabled until workflow and OpenAPI approval", () => {
    expect(defaultFeatureFlags.complaints).toBe(false);
    expect(complaintsIsEnabled({})).toBe(false);
    expect(complaintsIsEnabled({ complaints: true })).toBe(true);
  });

  it("keeps Public Content disabled until publication contracts are complete", () => {
    expect(defaultFeatureFlags.publicContentEditor).toBe(false);
    expect(publicContentEditorIsEnabled({})).toBe(false);
    expect(publicContentEditorIsEnabled({ publicContentEditor: true })).toBe(
      true,
    );
  });

  it("keeps Brands Management disabled until its projection is approved", () => {
    expect(defaultFeatureFlags.brandsManagement).toBe(false);
    expect(brandsManagementIsEnabled({})).toBe(false);
    expect(brandsManagementIsEnabled({ brandsManagement: true })).toBe(true);
  });

  it("keeps Inventory disabled until formal post-MVP activation", () => {
    expect(defaultFeatureFlags.inventory).toBe(false);
    expect(inventoryIsEnabled({})).toBe(false);
    expect(inventoryIsEnabled({ inventory: true })).toBe(true);
  });

  it("keeps Users disabled until session and access integration is approved", () => {
    expect(defaultFeatureFlags.usersManagement).toBe(false);
    expect(usersManagementIsEnabled({})).toBe(false);
    expect(usersManagementIsEnabled({ usersManagement: true })).toBe(true);
  });

  it("keeps Roles disabled until its access projection is approved", () => {
    expect(defaultFeatureFlags.rolesManagement).toBe(false);
    expect(rolesManagementIsEnabled({})).toBe(false);
    expect(rolesManagementIsEnabled({ rolesManagement: true })).toBe(true);
  });

  it("keeps Permission Scopes disabled until assignment integration is approved", () => {
    expect(defaultFeatureFlags.scopesManagement).toBe(false);
    expect(scopesManagementIsEnabled({})).toBe(false);
    expect(scopesManagementIsEnabled({ scopesManagement: true })).toBe(true);
  });

  it("keeps Hiring Post Editor disabled until recruitment integration is approved", () => {
    expect(defaultFeatureFlags.hiringPostEditor).toBe(false);
    expect(hiringPostEditorIsEnabled({})).toBe(false);
    expect(hiringPostEditorIsEnabled({ hiringPostEditor: true })).toBe(true);
  });

  it("keeps Applications List disabled until applicant privacy integration is approved", () => {
    expect(defaultFeatureFlags.applicationsList).toBe(false);
    expect(applicationsListIsEnabled({})).toBe(false);
    expect(applicationsListIsEnabled({ applicationsList: true })).toBe(true);
  });

  it("keeps Application Detail disabled until sensitive detail integration is approved", () => {
    expect(defaultFeatureFlags.applicationDetail).toBe(false);
    expect(applicationDetailIsEnabled({})).toBe(false);
    expect(applicationDetailIsEnabled({ applicationDetail: true })).toBe(true);
  });

  it("keeps Employee List disabled until HR scope integration is approved", () => {
    expect(defaultFeatureFlags.employeeList).toBe(false);
    expect(employeeListIsEnabled({})).toBe(false);
    expect(employeeListIsEnabled({ employeeList: true })).toBe(true);
  });

  it("keeps Employee Detail disabled until sensitive HR integration is approved", () => {
    expect(defaultFeatureFlags.employeeDetail).toBe(false);
    expect(employeeDetailIsEnabled({})).toBe(false);
    expect(employeeDetailIsEnabled({ employeeDetail: true })).toBe(true);
  });

  it("keeps the employee form default-false", () => {
    expect(defaultFeatureFlags.employeeForm).toBe(false);
    expect(employeeFormIsEnabled({})).toBe(false);
    expect(employeeFormIsEnabled({ employeeForm: true })).toBe(true);
  });

  it("keeps quarantined payroll default-false", () => {
    expect(defaultFeatureFlags.payroll).toBe(false);
    expect(payrollIsEnabled({})).toBe(false);
    expect(payrollIsEnabled({ payroll: true })).toBe(true);
  });

  it("keeps the partial Hire Workflow default-false", () => {
    expect(defaultFeatureFlags.hireWorkflow).toBe(false);
    expect(hireWorkflowIsEnabled({})).toBe(false);
    expect(hireWorkflowIsEnabled({ hireWorkflow: true })).toBe(true);
  });

  it("keeps the partial Termination Workflow default-false", () => {
    expect(defaultFeatureFlags.terminationWorkflow).toBe(false);
    expect(terminationWorkflowIsEnabled({})).toBe(false);
    expect(terminationWorkflowIsEnabled({ terminationWorkflow: true })).toBe(
      true,
    );
  });

  it("keeps HR Requests default-false until integration approval", () => {
    expect(defaultFeatureFlags.hrRequests).toBe(false);
    expect(hrRequestsIsEnabled({})).toBe(false);
    expect(hrRequestsIsEnabled({ hrRequests: true })).toBe(true);
  });

  it("keeps Audit Events default-false until privacy integration approval", () => {
    expect(defaultFeatureFlags.auditEvents).toBe(false);
    expect(auditEventsIsEnabled({})).toBe(false);
    expect(auditEventsIsEnabled({ auditEvents: true })).toBe(true);
  });
});
