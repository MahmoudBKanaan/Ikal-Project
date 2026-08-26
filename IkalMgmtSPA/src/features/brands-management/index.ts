export {
  BrandsManagementPage as default,
  BrandsManagementPage,
} from "./BrandsManagementPage";
export * from "./model";
export { BrandsManagementClient } from "./api";
export { BrandContactManager } from "./BrandContactManager";
export {
  brandValidationPolicy,
  invalidateAfterBrandMutation,
  requireBrandLifecycleConfirmation,
} from "./mutation-safety";
