import { useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { formatCurrencyAmount } from "@shared/api/adapters/money";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  customerLoyaltyMutations,
  loadCustomerAddresses,
  loadCustomerDetail,
  loadCustomerHistory,
  loadCustomerLoyalty,
  loadCustomerPrivacyRequest,
  loadCustomerPrivacyRequests,
  loadCustomerRatings,
  loadCustomerWallet,
  loadCustomerOutletChoices,
  assessCustomerAddressServiceability,
  moderateRating,
  resolveCustomerPrivacyRequest,
  type RatingModerationAction,
} from "./api";
import { CustomerDetailPage } from "./CustomerDetailPage";
import {
  customerDetailAccess,
  firstPermittedCustomerDetailSection,
  isOpenPrivacyRequest,
  mayLoadCustomerDetailSection,
  mayResolvePrivacyRequest,
  type CustomerDetailSection,
  type CustomerDetailState,
} from "./model";

export function CustomerDetailRuntimePage(props: {
  readonly customerId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const permissions = new Set(props.session?.effectivePermissions ?? []);
  const mayReadOutlets = permissions.has(Permission.OutletRead);
  const access = customerDetailAccess(permissions);
  const [selectedSection, setSelectedSection] = useState<CustomerDetailSection>(
    () => firstPermittedCustomerDetailSection(permissions),
  );
  const [selectedPrivacyId, setSelectedPrivacyId] = useState<string | null>(
    null,
  );
  const [ratingsRevision, setRatingsRevision] = useState(0);
  const [privacyRevision, setPrivacyRevision] = useState(0);
  const [ledgerRevision, setLedgerRevision] = useState(0);
  const [addressesRevision, setAddressesRevision] = useState(0);
  const [submitting, setSubmitting] = useState(false);

  const profile = useBackendResource(
    JSON.stringify([
      "profile",
      props.locale,
      props.scope,
      props.customerId,
      access.mayLoadBase,
    ]),
    (signal) =>
      access.mayLoadBase
        ? loadCustomerDetail(props.locale, props.customerId, signal)
        : Promise.reject(new Error("permission-limited")),
  );

  const loadAddresses = mayLoadCustomerDetailSection({
    section: "addresses",
    selectedSection,
    effectivePermissions: permissions,
  });
  const loadOrders = mayLoadCustomerDetailSection({
    section: "orders",
    selectedSection,
    effectivePermissions: permissions,
  });
  const loadComplaints = mayLoadCustomerDetailSection({
    section: "complaints",
    selectedSection,
    effectivePermissions: permissions,
  });
  const loadRatings = mayLoadCustomerDetailSection({
    section: "ratings",
    selectedSection,
    effectivePermissions: permissions,
  });
  const loadLoyalty = mayLoadCustomerDetailSection({
    section: "loyalty",
    selectedSection,
    effectivePermissions: permissions,
  });
  const loadWallet = mayLoadCustomerDetailSection({
    section: "wallet",
    selectedSection,
    effectivePermissions: permissions,
  });
  const loadPrivacy = mayLoadCustomerDetailSection({
    section: "privacy",
    selectedSection,
    effectivePermissions: permissions,
  });

  const addresses = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      props.customerId,
      loadAddresses,
      addressesRevision,
    ]),
    (signal) =>
      loadAddresses
        ? loadCustomerAddresses(props.locale, props.customerId, signal)
        : Promise.resolve(null),
  );
  const outlets = useBackendResource(
    JSON.stringify([
      "address-outlets",
      props.locale,
      props.scope,
      loadAddresses,
      mayReadOutlets,
    ]),
    (signal) =>
      loadAddresses && mayReadOutlets && props.scope.company
        ? loadCustomerOutletChoices(
            props.locale,
            props.scope.company.id,
            props.scope.brand?.id ?? null,
            signal,
          )
        : Promise.resolve([]),
  );
  const history = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      props.customerId,
      selectedSection,
      loadOrders,
      loadComplaints,
      loadRatings,
      ratingsRevision,
    ]),
    (signal) =>
      loadRatings
        ? loadCustomerRatings(props.locale, props.customerId, signal)
        : loadOrders
          ? loadCustomerHistory(
              props.locale,
              props.customerId,
              "orders",
              signal,
            )
          : loadComplaints
            ? loadCustomerHistory(
                props.locale,
                props.customerId,
                "complaints",
                signal,
              )
            : Promise.resolve([]),
  );
  const loyalty = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      props.customerId,
      loadLoyalty,
      ledgerRevision,
    ]),
    (signal) =>
      loadLoyalty
        ? loadCustomerLoyalty(props.locale, props.customerId, signal)
        : Promise.resolve(null),
  );
  const wallet = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      props.customerId,
      loadWallet,
      ledgerRevision,
    ]),
    (signal) =>
      loadWallet
        ? loadCustomerWallet(props.locale, props.customerId, signal)
        : Promise.resolve(null),
  );
  const privacy = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      props.customerId,
      loadPrivacy,
      privacyRevision,
    ]),
    (signal) =>
      loadPrivacy
        ? loadCustomerPrivacyRequests(props.locale, props.customerId, signal)
        : Promise.resolve([]),
  );
  const privacyDetail = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      props.customerId,
      selectedPrivacyId,
      loadPrivacy,
      privacyRevision,
    ]),
    (signal) =>
      loadPrivacy && selectedPrivacyId !== null
        ? loadCustomerPrivacyRequest(
            props.locale,
            props.customerId,
            selectedPrivacyId,
            signal,
          )
        : Promise.resolve(null),
  );

  if (!access.mayLoadBase) {
    return (
      <CustomerDetailPage
        customerId={props.customerId}
        locale={props.locale}
        scope={props.scope}
        state={{ kind: "permission-limited" }}
      />
    );
  }

  const sectionLoading =
    (loadAddresses && addresses.kind === "loading") ||
    ((loadOrders || loadComplaints || loadRatings) &&
      history.kind === "loading") ||
    (loadLoyalty && loyalty.kind === "loading") ||
    (loadWallet && wallet.kind === "loading") ||
    (loadPrivacy && privacy.kind === "loading") ||
    submitting;

  const state: CustomerDetailState =
    profile.kind === "success"
      ? {
          kind: "success",
          customer: profile.value,
          selectedSection,
          addresses: addresses.kind === "success" ? addresses.value : null,
          addressesState: loadAddresses ? addresses.kind : "idle",
          records: history.kind === "success" ? history.value : [],
          recordsLoading:
            (loadOrders || loadComplaints || loadRatings) &&
            history.kind === "loading",
          loyalty: loyalty.kind === "success" ? loyalty.value : null,
          wallet: wallet.kind === "success" ? wallet.value : null,
          privacyRequests: privacy.kind === "success" ? privacy.value : [],
          selectedPrivacyRequest:
            privacyDetail.kind === "success" ? privacyDetail.value : null,
          sectionLoading,
        }
      : profile.kind === "permission-limited"
        ? { kind: "permission-limited" }
        : profile;

  const confirmAdjustment = async (
    title: string,
    consequence: string,
    action: () => Promise<unknown>,
  ) => {
    if (
      await requestConfirmation({
        title,
        consequence,
        scope: props.scope.brand?.label ?? props.scope.company?.label ?? "",
        confirmLabel: "Confirm",
      })
    ) {
      setSubmitting(true);
      try {
        await action();
        setLedgerRevision((value) => value + 1);
      } finally {
        setSubmitting(false);
      }
    }
  };

  return (
    <CustomerDetailPage
      customerId={props.customerId}
      locale={props.locale}
      scope={props.scope}
      outlets={outlets.kind === "success" ? outlets.value : []}
      onAssessServiceability={(addressId, outletId) =>
        assessCustomerAddressServiceability(
          props.locale,
          props.customerId,
          addressId,
          outletId,
        )
      }
      onRetryAddresses={() => {
        setAddressesRevision((value) => value + 1);
      }}
      state={state}
      canLoadSensitive={access.mayLoadSensitive}
      canAdjustLoyalty={access.mayAdjustLoyalty}
      canAdjustWallet={access.mayAdjustWallet}
      canManagePrivacy={access.mayManagePrivacy}
      permittedSections={customerDetailSectionsFor(permissions)}
      onSelectSection={(section) => {
        setSelectedSection(section);
        if (section !== "privacy") setSelectedPrivacyId(null);
      }}
      onSelectPrivacyRequest={setSelectedPrivacyId}
      onModerateRating={async (
        id: string,
        action: RatingModerationAction,
        reason: string,
      ) => {
        await moderateRating(props.locale, id, action, reason);
        setRatingsRevision((value) => value + 1);
      }}
      onAdjustLoyalty={async (data) => {
        const amount = Number(toText(data.get("amount")).trim());
        await confirmAdjustment(
          "Confirm points adjustment",
          `${amount} points will be posted as an immutable ledger entry.`,
          () =>
            customerLoyaltyMutations.adjustPoints(
              props.locale,
              props.customerId,
              {
                points: amount,
                transactionType: "MANUAL_ADJUSTMENT",
                sourceType: toText(data.get("sourceType")).trim(),
                sourceId: toText(data.get("sourceId")).trim(),
                reason: toText(data.get("reason")).trim(),
                auditReference: toText(data.get("auditReference")).trim(),
                confirmation: "CONFIRM",
              },
            ),
        );
      }}
      onAdjustWallet={async (data) => {
        const amount = toText(data.get("amount")).trim();
        await confirmAdjustment(
          "Confirm wallet adjustment",
          `${formatCurrencyAmount(
            amount,
            "SAR",
            props.locale,
          )} will be posted as an immutable ledger entry.`,
          () =>
            customerLoyaltyMutations.adjustWallet(
              props.locale,
              props.customerId,
              {
                amount,
                transactionType: "MANUAL_ADJUSTMENT",
                sourceType: toText(data.get("sourceType")).trim(),
                sourceId: toText(data.get("sourceId")).trim(),
                reason: toText(data.get("reason")).trim(),
                auditReference: toText(data.get("auditReference")).trim(),
                confirmation: "CONFIRM",
              },
            ),
        );
      }}
      onResolvePrivacy={async (requestId, outcome, reason, notes, version) => {
        const open =
          state.kind === "success" &&
          state.selectedPrivacyRequest !== null &&
          isOpenPrivacyRequest(state.selectedPrivacyRequest.status);
        if (
          !mayResolvePrivacyRequest({
            effectivePermissions: permissions,
            outcome,
            confirmed: true,
            reason,
            auditAcknowledged: true,
            open,
          })
        ) {
          return;
        }
        const acknowledged = await requestConfirmation({
          title: "Resolve privacy request",
          consequence:
            "This records an audited outcome. Export, deletion, and anonymization remain backend-owned.",
          reason: { required: true, minimumLength: 3, initialValue: reason },
        });
        if (!acknowledged) return;
        setSubmitting(true);
        try {
          await resolveCustomerPrivacyRequest(
            props.locale,
            props.customerId,
            requestId,
            {
              outcome: outcome,
              reason,
              notes,
              auditAcknowledged: true,
              version,
            },
          );
          setPrivacyRevision((value) => value + 1);
        } finally {
          setSubmitting(false);
        }
      }}
    />
  );
}

function customerDetailSectionsFor(
  permissions: ReadonlySet<string>,
): readonly CustomerDetailSection[] {
  const sections: CustomerDetailSection[] = [
    "profile",
    "addresses",
    "orders",
    "complaints",
    "ratings",
    "loyalty",
    "wallet",
    "privacy",
  ];
  return sections.filter((section) =>
    mayLoadCustomerDetailSection({
      section,
      selectedSection: section,
      effectivePermissions: permissions,
    }),
  );
}

export default CustomerDetailRuntimePage;
import { toText } from "@shared/api/adapters/value-coercion";
