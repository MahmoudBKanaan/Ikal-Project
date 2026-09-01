import { useState } from "react";
import { useLocation } from "react-router-dom";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import type { CurrentScope } from "@shared/scope/current-scope";
import { deliveryIdFromPath, resolveRoute } from "@routes/route-config";
import {
  loadDeliveryBoard,
  loadDeliveryDetail,
  loadCarrierAssignmentPolicy,
  runDeliveryAction,
  deleteDeliveryCarrier,
  saveCarrierAssignmentPolicy,
  saveDeliveryCarrier,
  saveDeliveryZone,
} from "./api";
import { CarrierManagementPage } from "./CarrierManagementPage";
import { DeliveryBoardPage } from "./DeliveryBoardPage";
import { DeliveryDetailPage } from "./DeliveryDetailPage";
import { DeliveryZonesPage } from "./DeliveryZonesPage";
import type {
  DeliveryAction,
  DeliveryBoardState,
  DeliveryDetailState,
} from "./model";

export function DeliveryBoardRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const location = useLocation();
  const route = resolveRoute(location.pathname);
  const deliveryId = deliveryIdFromPath(location.pathname);
  const [generation, setGeneration] = useState(0);
  const liveGeneration = useBackendRefresh(
    15_000,
    2_880,
    JSON.stringify(["delivery", props.scope.outlet?.id, route]),
  );
  const [submitting, setSubmitting] = useState(false);
  const [mutationFailed, setMutationFailed] = useState(false);
  const [mutationError, setMutationError] = useState<unknown>(null);
  const mayRead =
    sessionHasPermission(props.session, Permission.DeliveryRead) ||
    sessionHasPermission(props.session, Permission.DeliveryManage);
  const canManage = sessionHasPermission(
    props.session,
    Permission.DeliveryManage,
  );
  const board = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope.outlet?.id,
      generation,
      liveGeneration,
      mayRead,
      route,
    ]),
    (signal) =>
      mayRead
        ? loadDeliveryBoard(props.locale, props.scope.outlet?.id, signal)
        : Promise.reject(new Error("permission-limited")),
  );
  const detail = useBackendResource(
    JSON.stringify([
      props.locale,
      deliveryId,
      generation,
      liveGeneration,
      route,
    ]),
    (signal) =>
      deliveryId !== null && route === "delivery-detail"
        ? loadDeliveryDetail(props.locale, deliveryId, signal)
        : Promise.resolve(null),
  );
  const assignmentPolicy = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope.outlet?.id,
      generation,
      liveGeneration,
      route,
      canManage,
    ]),
    (signal) =>
      route === "carrier-management" && props.scope.outlet?.id !== undefined
        ? loadCarrierAssignmentPolicy(
            props.locale,
            props.scope.outlet.id,
            signal,
          )
        : Promise.resolve(null),
  );
  const boardState: DeliveryBoardState = !mayRead
    ? { kind: "permission-limited" }
    : submitting
      ? { kind: "submitting" }
      : board.kind === "loading"
        ? { kind: "loading" }
        : board.kind === "success"
          ? board.value.deliveries.length === 0 &&
            board.value.zones.length === 0 &&
            board.value.couriers.length === 0
            ? { kind: "empty" }
            : { kind: "success", board: board.value }
          : { kind: board.kind };
  const detailState: DeliveryDetailState = !mayRead
    ? { kind: "permission-limited" }
    : submitting
      ? { kind: "submitting" }
      : detail.kind === "loading"
        ? { kind: "loading" }
        : detail.kind === "success"
          ? detail.value === null
            ? { kind: "not-found" }
            : { kind: "success", detail: detail.value }
          : { kind: detail.kind };
  const mutate = async (
    operation: () => Promise<unknown>,
    rethrowFailure = false,
  ) => {
    setSubmitting(true);
    setMutationFailed(false);
    setMutationError(null);
    try {
      await operation();
      setGeneration((value) => value + 1);
    } catch (error) {
      setMutationFailed(true);
      setMutationError(error);
      if (rethrowFailure) throw error;
    } finally {
      setSubmitting(false);
    }
  };
  const onAction = canManage
    ? (id: string, action: DeliveryAction, input?: string) =>
        mutate(() => runDeliveryAction(props.locale, id, action, input), true)
    : undefined;
  if (route === "delivery-zones") {
    return (
      <DeliveryZonesPage
        canManage={canManage}
        locale={props.locale}
        mutationFailed={mutationFailed}
        {...(canManage
          ? {
              onSave: (request: Record<string, unknown>, id?: string) =>
                mutate(() => saveDeliveryZone(props.locale, request, id)),
            }
          : {})}
        {...(props.scope.outlet?.id === undefined
          ? {}
          : { outletId: props.scope.outlet.id })}
        onRetry={() => {
          setGeneration((value) => value + 1);
        }}
        state={boardState}
      />
    );
  }
  if (route === "carrier-management") {
    return (
      <CarrierManagementPage
        canManage={canManage}
        locale={props.locale}
        mutationError={mutationError}
        mutationFailed={mutationFailed}
        policyState={assignmentPolicy}
        {...(canManage
          ? {
              onSave: (request: Record<string, unknown>, id?: string) =>
                mutate(() => saveDeliveryCarrier(props.locale, request, id)),
              onDelete: (id: string, version: number) =>
                mutate(
                  () => deleteDeliveryCarrier(props.locale, id, version),
                  true,
                ),
              onSavePolicy: (request: Record<string, unknown>) =>
                mutate(() =>
                  saveCarrierAssignmentPolicy(props.locale, request),
                ),
            }
          : {})}
        {...(props.scope.outlet?.id === undefined
          ? {}
          : { outletId: props.scope.outlet.id })}
        onRetry={() => {
          setGeneration((value) => value + 1);
        }}
        state={boardState}
      />
    );
  }
  if (route === "delivery-detail") {
    return (
      <DeliveryDetailPage
        canManage={canManage}
        locale={props.locale}
        {...(onAction === undefined ? {} : { onAction })}
        onRetry={() => {
          setGeneration((value) => value + 1);
        }}
        state={detailState}
      />
    );
  }
  return (
    <DeliveryBoardPage
      canManage={canManage}
      locale={props.locale}
      {...(onAction === undefined ? {} : { onAction })}
      onRetry={() => {
        setGeneration((value) => value + 1);
      }}
      scope={props.scope}
      state={boardState}
    />
  );
}
export default DeliveryBoardRuntimePage;
