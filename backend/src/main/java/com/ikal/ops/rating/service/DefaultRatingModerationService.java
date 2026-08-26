package com.ikal.ops.rating.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerRating;
import com.ikal.ops.customer.domain.RatingStatus;
import com.ikal.ops.customer.repository.CustomerRatingRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.rating.domain.*;
import com.ikal.ops.rating.dto.*;
import com.ikal.ops.rating.repository.*;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultRatingModerationService implements RatingModerationService {
    private static final String MODERATE = "rating.moderate";
    private final CustomerRatingRepository ratings; private final RatingReportRepository reports;
    private final RatingModerationHistoryRepository history; private final RatingCommandReceiptRepository receipts;
    private final CustomerRepository customers; private final OrderRepository orders;
    private final PermissionService permissions; private final AuditService audits; private final Clock clock;

    public DefaultRatingModerationService(CustomerRatingRepository ratings, RatingReportRepository reports,
            RatingModerationHistoryRepository history, RatingCommandReceiptRepository receipts,
            CustomerRepository customers, OrderRepository orders, PermissionService permissions,
            AuditService audits, Clock clock) {
        this.ratings=ratings;this.reports=reports;this.history=history;this.receipts=receipts;
        this.customers=customers;this.orders=orders;this.permissions=permissions;this.audits=audits;this.clock=clock;
    }

    @Override @Transactional(readOnly=true)
    public PageResponse<RatingSummary> search(RatingSearchQuery query, CurrentUser user) {
        requireModerator(user); Objects.requireNonNull(query);
        boolean broad=broad(user);
        var page=ratings.searchForModeration(user.ikalCompanyId(),query.customerId(),query.orderId(),query.menuItemId(),
                query.brandId(),query.outletId(),query.kitchenId(),query.status(),query.score(),query.reportedOnly(),broad,
                safe(user.allowedBrandIds()),safe(user.allowedOutletIds()),safe(user.allowedKitchenIds()),query.pagination().toPageable());
        return PageResponse.from(page, rating -> summary(rating, requireOrder(rating, user)));
    }

    @Override @Transactional(readOnly=true)
    public RatingDetail get(UUID id, CurrentUser user) { requireModerator(user); return detail(loadVisible(id,user),user); }

    @Override @Transactional
    public RatingDetail publish(UUID id,String key,CurrentUser user){return transition(id,RatingModerationAction.PUBLISH,null,key,user);}
    @Override @Transactional
    public RatingDetail hide(UUID id,RatingModerationRequest request,String key,CurrentUser user){return transition(id,RatingModerationAction.HIDE,requireReason(request),key,user);}
    @Override @Transactional
    public RatingDetail reject(UUID id,RatingModerationRequest request,String key,CurrentUser user){return transition(id,RatingModerationAction.REJECT,requireReason(request),key,user);}

    @Override @Transactional
    public RatingReportResponse report(UUID id, RatingReportRequest request, String key, CurrentUser user) {
        Objects.requireNonNull(user); String reason=requireReportReason(request); Customer reporter=customers.findByAppUserIdAndDeletedAtIsNull(user.userId()).filter(c -> c.getIkalCompanyId().equals(user.ikalCompanyId())).orElseThrow(() -> unavailable("customer"));
        CustomerRating rating=ratings.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> unavailable("rating"));
        Order order=requireOrder(rating,user);
        if(rating.getStatus()!=RatingStatus.APPROVED || rating.belongsToCustomer(reporter.getId()) || !verified(rating,order)) throw unavailable("rating");
        String fp=fingerprint("report:"+id,reason); UUID replay=replay(user,key,"report",fp);
        if(replay!=null) return RatingReportResponse.from(reports.findById(replay).orElseThrow(() -> unavailable("rating report")));
        if(reports.findByRatingIdAndReporterCustomerIdAndDeletedAtIsNull(id,reporter.getId()).isPresent()) throw new IllegalStateException("rating has already been reported by this customer");
        RatingReport report=new RatingReport(id,reporter.getId(),reason); report.markCreated(user.userId()); reports.saveAndFlush(report);
        receipt(user,key,"report",fp,report.getId()); audit("rating.reported",id,order,user);
        return RatingReportResponse.from(report);
    }

    private RatingDetail transition(UUID id, RatingModerationAction action, String reason, String key, CurrentUser user) {
        requireModerator(user); String fp=fingerprint(action.name()+":"+id,reason); UUID replay=replay(user,key,action.name(),fp);
        if(replay!=null) return detail(loadVisible(replay,user),user);
        CustomerRating rating=ratings.findForUpdateById(id).orElseThrow(() -> unavailable("rating")); Order order=requireOrder(rating,user); requireVisible(order,user);
        if(!actions(rating.getStatus()).contains(action)) throw new IllegalStateException("rating action is not allowed from "+rating.getStatus());
        RatingStatus before=rating.getStatus(); switch(action){case PUBLISH->rating.approve();case HIDE->rating.hide();case REJECT->rating.reject();}
        rating.markUpdated(user.userId()); ratings.save(rating); Instant now=clock.instant();
        history.save(new RatingModerationHistory(id,before,rating.getStatus(),action.name(),reason,user.userId(),now));
        for(RatingReport report:reports.findAllByRatingIdAndStatusAndDeletedAtIsNull(id,RatingReportStatus.OPEN)){report.review(user.userId(),now);report.markUpdated(user.userId());reports.save(report);}
        receipt(user,key,action.name(),fp,id); audit("rating."+action.name().toLowerCase(Locale.ROOT),id,order,user);
        return detail(rating,user);
    }

    private RatingDetail detail(CustomerRating rating,CurrentUser user){Order order=requireOrder(rating,user);return new RatingDetail(summary(rating,order),reports.findAllByRatingIdAndDeletedAtIsNullOrderByCreatedAtAscIdAsc(rating.getId()).stream().map(RatingReportResponse::from).toList(),history.findAllByRatingIdOrderByChangedAtAscIdAsc(rating.getId()).stream().map(RatingHistoryResponse::from).toList());}
    private RatingSummary summary(CustomerRating r,Order o){return new RatingSummary(r.getId(),r.getCustomerId(),r.getOrderId(),o.getOrderNumber(),r.getMenuItemId(),o.getBrandId(),o.getOutletId(),o.getKitchenId(),r.getRating(),r.getComment(),r.getStatus(),verified(r,o),reports.countByRatingIdAndDeletedAtIsNull(r.getId()),reports.countByRatingIdAndStatusAndDeletedAtIsNull(r.getId(),RatingReportStatus.OPEN),actions(r.getStatus()),r.getCreatedAt(),r.getUpdatedAt());}
    private static List<RatingModerationAction> actions(RatingStatus status){return switch(status){case PENDING_MODERATION->List.of(RatingModerationAction.PUBLISH,RatingModerationAction.HIDE,RatingModerationAction.REJECT);case APPROVED->List.of(RatingModerationAction.HIDE);case HIDDEN->List.of(RatingModerationAction.PUBLISH);case REJECTED->List.of();};}
    private static boolean verified(CustomerRating r,Order o){return Objects.equals(r.getCustomerId(),o.getCustomerId()) && EnumSet.of(OrderStatus.COMPLETED,OrderStatus.REFUND_REQUESTED,OrderStatus.REFUNDED).contains(o.getStatus());}
    private CustomerRating loadVisible(UUID id,CurrentUser user){CustomerRating r=ratings.findByIdAndDeletedAtIsNull(id).orElseThrow(()->unavailable("rating"));requireVisible(requireOrder(r,user),user);return r;}
    private Order requireOrder(CustomerRating r,CurrentUser user){return orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(r.getOrderId(),user.ikalCompanyId()).orElseThrow(()->unavailable("rating"));}
    private void requireVisible(Order o,CurrentUser u){if(!broad(u) && !u.allowedBrandIds().contains(o.getBrandId()) && !u.allowedOutletIds().contains(o.getOutletId()) && !u.allowedKitchenIds().contains(o.getKitchenId())) throw unavailable("rating");}
    private void requireModerator(CurrentUser u){permissions.require(u,MODERATE,RequiredScope.ikalCompany(u.ikalCompanyId()));}
    private static boolean broad(CurrentUser u){return u.isCeo() || (u.allowedBrandIds().isEmpty() && u.allowedOutletIds().isEmpty() && u.allowedKitchenIds().isEmpty());}
    private static Set<UUID> safe(Set<UUID> value){return value.isEmpty()?Set.of(new UUID(0,0)):value;}
    private UUID replay(CurrentUser u,String key,String operation,String fp){String normalized=requireKey(key);return receipts.findByCompanyIdAndKey(u.ikalCompanyId(),normalized).map(r->{if(!r.getOperation().equals(operation)||!r.getFingerprint().equals(fp))throw new IllegalStateException("Idempotency-Key was reused with a different rating command");return r.getResourceId();}).orElse(null);}
    private void receipt(CurrentUser u,String key,String operation,String fp,UUID resource){receipts.save(new RatingCommandReceipt(u.ikalCompanyId(),requireKey(key),operation,fp,resource));}
    private void audit(String action,UUID id,Order order,CurrentUser user){audits.record(AuditCommand.of(user.ikalCompanyId(),order.getLegalEntityId(),order.getBrandId(),user.userId(),action,"CUSTOMER_RATING",id));}
    private static String requireReason(RatingModerationRequest r){if(r==null)return failReason();return validReason(r.reason());}
    private static String requireReportReason(RatingReportRequest r){if(r==null)return failReason();return validReason(r.reason());}
    private static String failReason(){throw new IllegalArgumentException("reason is required");}
    private static String validReason(String v){if(v==null||v.isBlank())return failReason();String n=v.trim();if(n.length()>1000)return failReason();return n;}
    private static String requireKey(String key){if(key==null||!key.trim().matches("[A-Za-z0-9._:-]{8,128}"))throw new IllegalArgumentException("Idempotency-Key is required and must be 8-128 safe characters");return key.trim();}
    private static String fingerprint(String operation,Object request){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((operation+"|"+Objects.toString(request,"")).getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
    private static NotFoundOrAccessDeniedException unavailable(String resource){return NotFoundOrAccessDeniedException.forResource(resource);}
}
