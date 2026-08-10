export { ComplaintsPage as default, ComplaintsPage } from "./ComplaintsPage";
export * from "./model";
export { ComplaintsClient } from "./api";
export {
  ComplaintMutationGuard,
  complaintHistoryContract,
  invalidateAfterComplaintMutation,
  requireComplaintClosureConfirmation,
} from "./mutation-safety";
