export { ScopesClient } from "./api";
export {
  adaptAccessScopeListItem,
  scopesAccess,
  scopesContract,
  scopesDisplayPolicy,
  scopesPermissions,
  scopesPrivacyPolicy,
  scopesQueryKey,
} from "./model";
export type { AccessScopeListItem, ScopesState } from "./model";
export {
  adaptScopeAssignmentResult,
  requireScopeAssignmentConfirmation,
  scopeAssignmentPolicy,
} from "./mutation-safety";
export type {
  ScopeAssignmentConfirmation,
  ScopeAssignmentResult,
} from "./mutation-safety";
export { reconcileAfterScopeAssignment } from "./session-refresh";
export { default } from "./ScopesPage";
