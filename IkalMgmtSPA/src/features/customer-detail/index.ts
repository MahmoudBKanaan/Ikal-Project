export {
  CustomerDetailPage as default,
  CustomerDetailPage,
} from "./CustomerDetailPage";
export { CustomerDetailRuntimePage } from "./CustomerDetailRuntimePage";
export {
  adaptCustomerAddresses,
  adaptCustomerDetail,
  adaptPrivacyRequest,
  adaptPrivacyRequests,
  customerAddressesQueryKey,
  customerDetailAccess,
  customerDetailContract,
  customerDetailPermissions,
  customerDetailPrivacyPolicy,
  customerDetailQueryKey,
  customerDetailResourceState,
  customerDetailSectionPermissions,
  customerDetailSectionQueryKey,
  customerDetailSections,
  firstPermittedCustomerDetailSection,
  isOpenPrivacyRequest,
  mayLoadCustomerDetailSection,
  mayResolvePrivacyRequest,
  maySubmitCustomerLifecycleAction,
  relatedCustomerResourceHref,
} from "./model";
export type {
  CustomerAddressViewModel,
  CustomerDetailSection,
  CustomerDetailState,
  CustomerDetailViewModel,
  PrivacyRequestOutcome,
  PrivacyRequestViewModel,
} from "./model";
