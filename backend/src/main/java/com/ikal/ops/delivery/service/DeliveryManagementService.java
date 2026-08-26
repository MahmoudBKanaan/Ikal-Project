package com.ikal.ops.delivery.service;

import com.ikal.ops.delivery.domain.CourierAvailability;
import com.ikal.ops.delivery.domain.DeliveryStatus;
import com.ikal.ops.delivery.domain.DeliveryZoneStatus;
import com.ikal.ops.delivery.dto.AssignCourierRequest;
import com.ikal.ops.delivery.dto.CourierCreateRequest;
import com.ikal.ops.delivery.dto.CourierResponse;
import com.ikal.ops.delivery.dto.CourierUpdateRequest;
import com.ikal.ops.delivery.dto.CarrierAssignmentPolicyRequest;
import com.ikal.ops.delivery.dto.CarrierAssignmentPolicyResponse;
import com.ikal.ops.delivery.dto.DeliveryDetail;
import com.ikal.ops.delivery.dto.DeliveryFailureRequest;
import com.ikal.ops.delivery.dto.DeliveryLocationRequest;
import com.ikal.ops.delivery.dto.DeliverySummary;
import com.ikal.ops.delivery.dto.DeliveryZoneRequest;
import com.ikal.ops.delivery.dto.DeliveryZoneResponse;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface DeliveryManagementService {
    List<DeliveryZoneResponse> searchZones(UUID outletId, DeliveryZoneStatus status, CurrentUser user);
    DeliveryZoneResponse createZone(DeliveryZoneRequest request, String key, CurrentUser user);
    DeliveryZoneResponse updateZone(UUID id, DeliveryZoneRequest request, String key, CurrentUser user);
    List<CourierResponse> searchCouriers(UUID outletId, CourierAvailability availability, CurrentUser user);
    CourierResponse createCourier(CourierCreateRequest request, String key, CurrentUser user);
    CourierResponse updateCourier(UUID id, CourierUpdateRequest request, String key, CurrentUser user);
    CourierResponse deleteCourier(UUID id, long version, String key, CurrentUser user);
    CarrierAssignmentPolicyResponse getCarrierAssignmentPolicy(UUID outletId, CurrentUser user);
    CarrierAssignmentPolicyResponse updateCarrierAssignmentPolicy(
            CarrierAssignmentPolicyRequest request, String key, CurrentUser user);
    List<DeliverySummary> searchDeliveries(UUID outletId, DeliveryStatus status, CurrentUser user);
    DeliveryDetail getDelivery(UUID id, CurrentUser user);
    DeliveryDetail assign(UUID id, AssignCourierRequest request, String key, CurrentUser user);
    DeliveryDetail pickedUp(UUID id, String key, CurrentUser user);
    DeliveryDetail outForDelivery(UUID id, String key, CurrentUser user);
    DeliveryDetail delivered(UUID id, String key, CurrentUser user);
    DeliveryDetail failed(UUID id, DeliveryFailureRequest request, String key, CurrentUser user);
    DeliveryDetail updateLocation(UUID id, DeliveryLocationRequest request, String key, CurrentUser user);
}
