package com.ikal.ops.menu.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemPrice;
import com.ikal.ops.menu.domain.PriceStatus;
import com.ikal.ops.menu.dto.CreateMenuItemPriceCommand;
import com.ikal.ops.menu.dto.MenuItemPriceResponse;
import com.ikal.ops.menu.dto.MenuItemPriceContextOptionResponse;
import com.ikal.ops.menu.dto.MenuItemPriceContextResponse;
import com.ikal.ops.menu.dto.UpdateMenuItemPriceCommand;
import com.ikal.ops.menu.mapper.MenuItemPriceMapper;
import com.ikal.ops.menu.repository.MenuItemPriceRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.organization.repository.IkalCompanyRepository;
import com.ikal.ops.platformorder.domain.SalesChannelStatus;
import com.ikal.ops.platformorder.repository.SalesChannelRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import jakarta.persistence.OptimisticLockException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultMenuItemPricingService implements MenuItemPricingService {
    private static final String MENU_READ = "menu.read";
    private static final String MENU_PRICE_MANAGE = "menu.price.manage";

    private final MenuItemPriceRepository priceRepository;
    private final MenuItemRepository itemRepository;
    private final OutletRepository outletRepository;
    private final SalesChannelRepository salesChannelRepository;
    private final IkalCompanyRepository companyRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final MenuItemPriceMapper mapper;

    public DefaultMenuItemPricingService(
            MenuItemPriceRepository priceRepository,
            MenuItemRepository itemRepository,
            OutletRepository outletRepository,
            SalesChannelRepository salesChannelRepository,
            IkalCompanyRepository companyRepository,
            PermissionService permissionService,
            AuditService auditService,
            MenuItemPriceMapper mapper) {
        this.priceRepository = Objects.requireNonNull(priceRepository, "priceRepository is required");
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository is required");
        this.outletRepository = Objects.requireNonNull(outletRepository, "outletRepository is required");
        this.salesChannelRepository = Objects.requireNonNull(
                salesChannelRepository, "salesChannelRepository is required");
        this.companyRepository = Objects.requireNonNull(
                companyRepository, "companyRepository is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.mapper = Objects.requireNonNull(mapper, "mapper is required");
    }

    @Override
    @Transactional
    public MenuItemPriceResponse createPrice(CreateMenuItemPriceCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        CurrentUser requiredUser = requireUser(user);
        MenuItem item = loadItem(command.menuItemId());
        requireCompany(item, requiredUser);
        requireManage(item, requiredUser);
        validateOutlet(command.outletId(), item);
        validateSalesChannel(command.salesChannelId());
        MenuItemPrice price = new MenuItemPrice(
                item.getId(), command.outletId(), command.salesChannelId(), command.price(),
                command.currency(), command.taxIncluded(), command.validFrom(), command.validTo());
        rejectOverlap(price, null);
        MenuItemPrice saved = priceRepository.save(price);
        auditMutation(saved, item, requiredUser, "menu.price.created");
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public MenuItemPriceResponse updatePrice(
            UUID priceId, UpdateMenuItemPriceCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        CurrentUser requiredUser = requireUser(user);
        MenuItemPrice price = loadPrice(priceId);
        requireVersion(price, command.version());
        MenuItem item = loadItem(price.getMenuItemId());
        requireCompany(item, requiredUser);
        requireManage(item, requiredUser);
        BigDecimal previousPrice = price.getPrice();
        String previousCurrency = price.getCurrency();
        price.changePrice(command.price(), command.currency(), command.taxIncluded());
        price.reschedule(command.validFrom(), command.validTo());
        rejectOverlap(price, price.getId());
        MenuItemPrice saved = priceRepository.save(price);
        if (previousPrice.compareTo(saved.getPrice()) != 0) {
            auditService.recordMenuPriceChanged(
                    item.getIkalCompanyId(), item.getBrandId(), requiredUser.userId(), saved.getId(),
                    item.getId(), previousPrice, saved.getPrice(), saved.getCurrency());
        } else {
            auditMutation(saved, item, requiredUser,
                    previousCurrency.equals(saved.getCurrency())
                            ? "menu.price.schedule.updated"
                            : "menu.price.currency.updated");
        }
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public MenuItemPriceResponse deactivatePrice(
            UUID priceId, String reason, Long version, CurrentUser user) {
        CurrentUser requiredUser = requireUser(user);
        MenuItemPrice price = loadPrice(priceId);
        requireVersion(price, version);
        MenuItem item = loadItem(price.getMenuItemId());
        requireCompany(item, requiredUser);
        requireManage(item, requiredUser);
        PriceStatus before = price.getStatus();
        price.deactivate(reason);
        if (price.getStatus() == before) {
            return mapper.toResponse(price);
        }
        MenuItemPrice saved = priceRepository.save(price);
        auditMutation(saved, item, requiredUser, "menu.price.deactivated");
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true, noRollbackFor = IllegalArgumentException.class)
    public MenuItemPriceResponse getPrice(UUID priceId, CurrentUser user) {
        CurrentUser requiredUser = requireUser(user);
        MenuItemPrice price = loadPrice(priceId);
        MenuItem item = loadItem(price.getMenuItemId());
        requireCompany(item, requiredUser);
        requireRead(item, requiredUser);
        return mapper.toResponse(price);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MenuItemPriceResponse> listPrices(UUID menuItemId, CurrentUser user) {
        CurrentUser requiredUser = requireUser(user);
        MenuItem item = loadItem(menuItemId);
        requireCompany(item, requiredUser);
        requireRead(item, requiredUser);
        return mapper.toResponses(priceRepository.findAccessibleByMenuItemId(item.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MenuItemPriceResponse> listPriceHistory(UUID menuItemId, CurrentUser user) {
        return listPrices(menuItemId, user);
    }

    @Override
    @Transactional(readOnly = true)
    public MenuItemPriceContextResponse getPriceContext(UUID menuItemId, CurrentUser user) {
        CurrentUser requiredUser = requireUser(user);
        MenuItem item = loadItem(menuItemId);
        requireCompany(item, requiredUser);
        requireRead(item, requiredUser);
        var company = companyRepository.findAccessibleById(item.getIkalCompanyId())
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
        List<MenuItemPriceContextOptionResponse> outlets = outletRepository
                .findAllByBrandIdAndStatusAndDeletedAtIsNullOrderByNameEnAsc(
                        item.getBrandId(), OutletStatus.ACTIVE)
                .stream()
                .map(outlet -> new MenuItemPriceContextOptionResponse(
                        outlet.getId(), null, outlet.getNameEn(), outlet.getNameAr()))
                .toList();
        List<MenuItemPriceContextOptionResponse> channels = salesChannelRepository
                .findAllByStatusAndDeletedAtIsNullOrderByCodeAsc(SalesChannelStatus.ACTIVE)
                .stream()
                .map(channel -> new MenuItemPriceContextOptionResponse(
                        channel.getId(), channel.getCode(),
                        channel.getNameEn(), channel.getNameAr()))
                .toList();
        return new MenuItemPriceContextResponse(
                company.getDefaultCurrency(),
                LocalDate.now(ZoneId.of(company.getTimezone())),
                outlets,
                channels);
    }

    @Override
    @Transactional(readOnly = true)
    public MenuItemPriceResponse resolveEffectivePrice(
            UUID menuItemId, UUID outletId, UUID salesChannelId, LocalDate effectiveDate,
            CurrentUser user) {
        CurrentUser requiredUser = requireUser(user);
        MenuItem item = loadItem(menuItemId);
        requireCompany(item, requiredUser);
        requireEffectivePriceRead(item, requiredUser);
        Objects.requireNonNull(effectiveDate, "effectiveDate is required");
        MenuItemPrice effective = priceRepository.findEffectiveCandidates(
                        item.getId(), outletId, salesChannelId, effectiveDate).stream()
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Effective menu item price not found"));
        return mapper.toResponse(effective);
    }

    private void rejectOverlap(MenuItemPrice candidate, UUID excludedId) {
        boolean overlaps = priceRepository.findAccessibleByMenuItemId(candidate.getMenuItemId()).stream()
                .filter(existing -> existing.getStatus() == PriceStatus.ACTIVE)
                .filter(existing -> !Objects.equals(existing.getId(), excludedId))
                .filter(existing -> Objects.equals(existing.getOutletId(), candidate.getOutletId()))
                .filter(existing -> Objects.equals(
                        existing.getSalesChannelId(), candidate.getSalesChannelId()))
                .anyMatch(existing -> rangesOverlap(
                        existing.getValidFrom(), existing.getValidTo(),
                        candidate.getValidFrom(), candidate.getValidTo()));
        if (overlaps) {
            throw new OptimisticLockException("Active menu item price date range overlaps");
        }
    }

    private void validateOutlet(UUID outletId, MenuItem item) {
        if (outletId == null) {
            return;
        }
        Outlet outlet = outletRepository.findAccessibleById(outletId)
                .orElseThrow(() -> new IllegalArgumentException("Outlet not found"));
        if (!outlet.belongsToIkalCompany(item.getIkalCompanyId())
                || !outlet.belongsToBrand(item.getBrandId())) {
            throw new IllegalArgumentException("Outlet not found");
        }
    }

    private void validateSalesChannel(UUID salesChannelId) {
        if (salesChannelId == null) {
            return;
        }
        salesChannelRepository.findByIdAndDeletedAtIsNull(salesChannelId)
                .filter(channel -> channel.getStatus() == SalesChannelStatus.ACTIVE)
                .orElseThrow(() -> new IllegalArgumentException("Sales channel not found"));
    }

    private static boolean rangesOverlap(
            LocalDate firstFrom, LocalDate firstTo, LocalDate secondFrom, LocalDate secondTo) {
        return (firstTo == null || !secondFrom.isAfter(firstTo))
                && (secondTo == null || !firstFrom.isAfter(secondTo));
    }

    private MenuItemPrice loadPrice(UUID id) {
        Objects.requireNonNull(id, "priceId is required");
        return priceRepository.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Menu item price not found"));
    }

    private MenuItem loadItem(UUID id) {
        Objects.requireNonNull(id, "menuItemId is required");
        return itemRepository.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
    }

    private void requireRead(MenuItem item, CurrentUser user) {
        permissionService.require(user, MENU_PRICE_MANAGE, RequiredScope.brand(item.getBrandId()));
    }

    /**
     * Effective-price resolution is part of customer/guest order validation, not a menu-price
     * management operation. CustomerOrderPricingContextFactory grants this scoped capability to
     * the request-local pricing principal without changing the authenticated customer's roles.
     */
    private void requireEffectivePriceRead(MenuItem item, CurrentUser user) {
        permissionService.require(user, MENU_READ, RequiredScope.brand(item.getBrandId()));
    }

    private void requireManage(MenuItem item, CurrentUser user) {
        permissionService.require(user, MENU_PRICE_MANAGE, RequiredScope.brand(item.getBrandId()));
    }

    private static void requireCompany(MenuItem item, CurrentUser user) {
        if (!item.getIkalCompanyId().equals(user.ikalCompanyId()) && !user.isCeo()) {
            throw new IllegalArgumentException("Menu item not found");
        }
    }

    private static CurrentUser requireUser(CurrentUser user) {
        return Objects.requireNonNull(user, "user is required");
    }

    private static void requireVersion(MenuItemPrice price, Long expectedVersion) {
        if (expectedVersion == null || !Objects.equals(price.getVersion(), expectedVersion)) {
            throw new OptimisticLockException("Menu item price version is stale");
        }
    }

    private void auditMutation(
            MenuItemPrice price, MenuItem item, CurrentUser user, String action) {
        auditService.record(AuditCommand.of(
                item.getIkalCompanyId(), null, item.getBrandId(), user.userId(),
                action, "MENU_ITEM_PRICE", price.getId()));
    }
}
