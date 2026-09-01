package com.ikal.ops.legalentity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.legalentity.domain.CertificateType;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityCertificate;
import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import com.ikal.ops.legalentity.dto.AddCertificateCommand;
import com.ikal.ops.legalentity.dto.CreateLegalEntityCommand;
import com.ikal.ops.legalentity.dto.LegalEntitySearchQuery;
import com.ikal.ops.legalentity.dto.UpdateLegalEntityCommand;
import com.ikal.ops.legalentity.mapper.LegalEntityMapper;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.legalentity.repository.LegalEntityCertificateRepository;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class DefaultLegalEntityServiceTest {

    @Mock
    private LegalEntityRepository legalEntityRepository;

    @Mock
    private LegalEntityCertificateRepository certificateRepository;

    @Mock
    private BrandRepository brandRepository;

    @Mock
    private OutletRepository outletRepository;

    @Mock
    private PermissionService permissionService;

    @Mock
    private AuditService auditService;

    private DefaultLegalEntityService service;

    @BeforeEach
    void setUp() {
        LegalEntityMapper mapper = Mappers.getMapper(LegalEntityMapper.class);
        service = new DefaultLegalEntityService(
                legalEntityRepository,
                certificateRepository,
                brandRepository,
                outletRepository,
                permissionService,
                auditService,
                mapper);
    }

    @Test
    void createsLegalEntityWithCompanyManagePermissionAndAuditsChange() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("legal_entity.manage"), Set.of());
        Brand brand = brand(companyId, brandId);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(legalEntityRepository.save(any(LegalEntity.class))).thenAnswer(invocation -> {
            LegalEntity legalEntity = invocation.getArgument(0);
            setId(legalEntity, legalEntityId);
            return legalEntity;
        });

        var response = service.createLegalEntity(
                new CreateLegalEntityCommand(
                        companyId,
                        brandId,
                        " SH Hala Trading ",
                        " SH Hala Trading AR ",
                        " CR-100 ",
                        " VAT-100 ",
                        " Riyadh 123 ",
                        " Riyadh ",
                        " ae "),
                user);

        assertThat(response.id()).isEqualTo(legalEntityId);
        assertThat(response.ikalCompanyId()).isEqualTo(companyId);
        assertThat(response.brandId()).isNull();
        assertThat(response.legalNameEn()).isEqualTo("SH Hala Trading");
        assertThat(response.vatRegistrationNumber()).isEqualTo("VAT-100");
        assertThat(response.countryCode()).isEqualTo("AE");
        verify(permissionService).require(user, "legal_entity.manage", RequiredScope.ikalCompany(companyId));
        verify(brandRepository).save(brand);
        assertThat(brand.getLegalEntityId()).isEqualTo(legalEntityId);
        assertAudit("legal_entity.created", companyId, legalEntityId, user.userId(), "LEGAL_ENTITY", legalEntityId);
    }

    @Test
    void createsLegalEntityWithoutBrandId_brandIdIsNotMandatory() throws Exception {
        // Ensure legal_entities has no mandatory brand relationship.
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("legal_entity.manage"), Set.of());
        when(legalEntityRepository.save(any(LegalEntity.class))).thenAnswer(invocation -> {
            LegalEntity legalEntity = invocation.getArgument(0);
            setId(legalEntity, legalEntityId);
            return legalEntity;
        });

        var response = service.createLegalEntity(
                new CreateLegalEntityCommand(
                        companyId,
                        null,
                        " Independent LE ",
                        " كيان مستقل ",
                        null,
                        null,
                        null,
                        " Abha ",
                        "SA"),
                user);

        assertThat(response.id()).isEqualTo(legalEntityId);
        assertThat(response.brandId()).isNull();
        assertThat(response.commercialRegistrationNumber()).isNull();
        assertThat(response.vatRegistrationNumber()).isNull();
        assertThat(response.nationalAddress()).isNull();
        assertThat(response.legalNameEn()).isEqualTo("Independent LE");
        assertThat(response.city()).isEqualTo("Abha");
        verify(permissionService).require(user, "legal_entity.manage", RequiredScope.ikalCompany(companyId));
        verify(brandRepository, never()).findAccessibleById(any());
        verify(brandRepository, never()).save(any());
        assertAudit("legal_entity.created", companyId, legalEntityId, user.userId(), "LEGAL_ENTITY", legalEntityId);
    }

    @Test
    void updateLegalEntityRequiresManagePermissionAndAuditsChange() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("legal_entity.manage"), Set.of());
        LegalEntity legalEntity = legalEntity(companyId, brandId, legalEntityId);
        when(legalEntityRepository.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));
        when(permissionService.hasPermission(user, "legal_entity.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(legalEntityRepository.save(legalEntity)).thenReturn(legalEntity);

        var response = service.updateLegalEntity(
                legalEntityId,
                new UpdateLegalEntityCommand(
                        "SH Hala Holding",
                        "SH Hala Holding AR",
                        "VAT-200",
                        "Riyadh 456",
                        "Jeddah",
                        "SA",
                        LegalEntityStatus.SUSPENDED,
                        "license renewal"),
                user);

        assertThat(response.status()).isEqualTo(LegalEntityStatus.SUSPENDED);
        assertThat(response.legalNameEn()).isEqualTo("SH Hala Holding");
        assertThat(response.city()).isEqualTo("Jeddah");
        verify(permissionService, never())
                .require(user, "legal_entity.manage", RequiredScope.legalEntity(legalEntityId));
        verify(auditService).recordLegalEntityUpdated(
                companyId,
                legalEntityId,
                user.userId(),
                Set.of(
                        "legalNameEn",
                        "legalNameAr",
                        "vatRegistrationNumber",
                        "nationalAddress",
                        "city",
                        "status"));
    }

    @Test
    void updateLegalEntityRejectsSuspensionWithoutReason() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("legal_entity.manage"), Set.of());
        LegalEntity legalEntity = legalEntity(companyId, null, legalEntityId);
        when(legalEntityRepository.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));
        when(permissionService.hasPermission(user, "legal_entity.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);

        UpdateLegalEntityCommand command = new UpdateLegalEntityCommand(
                "Legal Entity",
                "Legal Entity AR",
                null,
                null,
                "Riyadh",
                "SA",
                LegalEntityStatus.SUSPENDED,
                " ");

        assertThatThrownBy(() -> service.updateLegalEntity(legalEntityId, command, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
        verify(legalEntityRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void getsLegalEntityWithLegalEntityScopeWhenCompanyReadIsAbsent() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(
                companyId,
                Set.of("legal_entity.read"),
                Set.of(ResolvedScope.of(ScopeType.LEGAL_ENTITY, legalEntityId)));
        LegalEntity legalEntity = legalEntity(companyId, UUID.randomUUID(), legalEntityId);
        when(legalEntityRepository.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));
        var response = service.getLegalEntity(legalEntityId, user);

        assertThat(response.id()).isEqualTo(legalEntityId);
    }

    @Test
    void searchesLegalEntitiesAtCompanyScope() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("legal_entity.read"),
                Set.of(ResolvedScope.of(ScopeType.IKAL_COMPANY, companyId)));
        LegalEntity legalEntity = legalEntity(companyId, brandId, legalEntityId);
        when(legalEntityRepository.searchAccessible(companyId, brandId, LegalEntityStatus.ACTIVE, "hala"))
                .thenReturn(List.of(legalEntity));

        var responses = service.searchLegalEntities(
                new LegalEntitySearchQuery(companyId, brandId, LegalEntityStatus.ACTIVE, " hala "),
                user);

        assertThat(responses).extracting(response -> response.id()).containsExactly(legalEntityId);
        verify(permissionService).require(user, "legal_entity.read", RequiredScope.ikalCompany(companyId));
    }

    @Test
    void isolatesLegalEntityListsAndConcealsGuessedEntityDetails() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID allowedId = UUID.randomUUID();
        UUID guessedId = UUID.randomUUID();
        LegalEntity allowed = legalEntity(companyId, null, allowedId);
        LegalEntity guessed = legalEntity(companyId, null, guessedId);
        when(legalEntityRepository.searchAccessible(companyId, null, null, null))
                .thenReturn(List.of(allowed, guessed));
        when(legalEntityRepository.findAccessibleById(guessedId)).thenReturn(Optional.of(guessed));
        CurrentUser user = user(companyId, Set.of("legal_entity.read"),
                Set.of(ResolvedScope.of(ScopeType.LEGAL_ENTITY, allowedId)));

        assertThat(service.searchLegalEntities(
                new LegalEntitySearchQuery(companyId, null, null, null), user))
                .extracting(response -> response.id()).containsExactly(allowedId);
        assertThatThrownBy(() -> service.getLegalEntity(guessedId, user))
                .isInstanceOf(com.ikal.ops.common.exception.NotFoundOrAccessDeniedException.class);
    }

    @Test
    void addsCertificateAtLegalEntityScopeAndAuditsChange() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID certificateId = UUID.randomUUID();
        CurrentUser user = user(
                companyId,
                Set.of("legal_entity.certificate.manage"),
                Set.of(ResolvedScope.of(ScopeType.LEGAL_ENTITY, legalEntityId)));
        LegalEntity legalEntity = legalEntity(companyId, UUID.randomUUID(), legalEntityId);
        when(legalEntityRepository.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));
        when(certificateRepository.save(any(LegalEntityCertificate.class))).thenAnswer(invocation -> {
            LegalEntityCertificate certificate = invocation.getArgument(0);
            setId(certificate, certificateId);
            return certificate;
        });

        var response = service.addCertificate(
                legalEntityId,
                new AddCertificateCommand(
                        CertificateType.COMMERCIAL_REGISTRATION,
                        "secret://cr",
                        LocalDate.of(2026, 1, 1),
                        LocalDate.of(2026, 12, 31)),
                user);

        assertThat(response.id()).isEqualTo(certificateId);
        assertThat(response.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(response.type()).isEqualTo(CertificateType.COMMERCIAL_REGISTRATION);
        verify(permissionService)
                .require(user, "legal_entity.certificate.manage", RequiredScope.legalEntity(legalEntityId));
        assertAudit(
                "legal_entity.certificate.added",
                companyId,
                legalEntityId,
                user.userId(),
                "LEGAL_ENTITY_CERTIFICATE",
                certificateId);
    }

    @Test
    void deniesCrossCompanyLegalEntityForNonCeoBeforePermissionCheck() throws Exception {
        UUID userCompanyId = UUID.randomUUID();
        UUID otherCompanyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(userCompanyId, Set.of("legal_entity.read"), Set.of());
        when(legalEntityRepository.findAccessibleById(legalEntityId))
                .thenReturn(Optional.of(legalEntity(otherCompanyId, UUID.randomUUID(), legalEntityId)));

        assertThatThrownBy(() -> service.getLegalEntity(legalEntityId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(permissionService, never()).require(any(), any(), any());
    }

    @Test
    void propagatesPermissionDenialFromPermissionService() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(), Set.of());
        LegalEntity legalEntity = legalEntity(companyId, UUID.randomUUID(), legalEntityId);
        when(legalEntityRepository.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));
        assertThatThrownBy(() -> service.getLegalEntity(legalEntityId, user))
                .isInstanceOf(com.ikal.ops.common.exception.NotFoundOrAccessDeniedException.class);
    }

    @Test
    void deniesCreateWithoutCompanyManagePermission() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(), Set.of());
        org.mockito.Mockito.doThrow(new AccessDeniedException("Missing permission: legal_entity.manage"))
                .when(permissionService)
                .require(user, "legal_entity.manage", RequiredScope.ikalCompany(companyId));

        CreateLegalEntityCommand command = new CreateLegalEntityCommand(
                companyId, null, "Ikal Trading", "Ikal Trading AR", null, null, null, "Riyadh", "SA");

        assertThatThrownBy(() -> service.createLegalEntity(command, user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: legal_entity.manage");
        verify(legalEntityRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void deniesUpdateWithoutCompanyOrLegalEntityManagePermission() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(), Set.of());
        LegalEntity legalEntity = legalEntity(companyId, null, legalEntityId);
        when(legalEntityRepository.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));
        when(permissionService.hasPermission(user, "legal_entity.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(false);
        org.mockito.Mockito.doThrow(new AccessDeniedException("Missing permission: legal_entity.manage"))
                .when(permissionService)
                .require(user, "legal_entity.manage", RequiredScope.legalEntity(legalEntityId));

        UpdateLegalEntityCommand command = new UpdateLegalEntityCommand(
                "Ikal Trading", "Ikal Trading AR", null, null, "Riyadh", "SA", null, null);

        assertThatThrownBy(() -> service.updateLegalEntity(legalEntityId, command, user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: legal_entity.manage");
        verify(legalEntityRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    @Test
    void deniesSearchWithoutCompanyReadPermission() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(), Set.of());
        org.mockito.Mockito.doThrow(new AccessDeniedException("Missing permission: legal_entity.read"))
                .when(permissionService)
                .require(user, "legal_entity.read", RequiredScope.ikalCompany(companyId));

        LegalEntitySearchQuery query = new LegalEntitySearchQuery(companyId, null, null, null);

        assertThatThrownBy(() -> service.searchLegalEntities(query, user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: legal_entity.read");
        verify(legalEntityRepository, never()).searchAccessible(any(), any(), any(), any());
    }

    @Test
    void deniesCertificateMutationWithoutLegalEntityCertificatePermission() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(), Set.of());
        when(legalEntityRepository.findAccessibleById(legalEntityId))
                .thenReturn(Optional.of(legalEntity(companyId, null, legalEntityId)));
        org.mockito.Mockito.doThrow(
                        new AccessDeniedException("Missing permission: legal_entity.certificate.manage"))
                .when(permissionService)
                .require(
                        user,
                        "legal_entity.certificate.manage",
                        RequiredScope.legalEntity(legalEntityId));

        AddCertificateCommand command = new AddCertificateCommand(
                CertificateType.COMMERCIAL_REGISTRATION,
                "secret://cr",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31));

        assertThatThrownBy(() -> service.addCertificate(legalEntityId, command, user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: legal_entity.certificate.manage");
        verify(certificateRepository, never()).save(any());
        verify(auditService, never()).record(any(AuditCommand.class));
    }

    private void assertAudit(
            String action,
            UUID companyId,
            UUID legalEntityId,
            UUID actorUserId,
            String resourceType,
            UUID resourceId) {
        ArgumentCaptor<AuditCommand> captor = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(captor.capture());
        AuditCommand command = captor.getValue();
        assertThat(command.action()).isEqualTo(action);
        assertThat(command.ikalCompanyId()).isEqualTo(companyId);
        assertThat(command.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(command.actorUserId()).isEqualTo(actorUserId);
        assertThat(command.resourceType()).isEqualTo(resourceType);
        assertThat(command.resourceId()).isEqualTo(resourceId);
    }

    private static Brand brand(UUID companyId, UUID brandId) throws Exception {
        Brand brand = new Brand(companyId, "SH Hala", "SH Hala AR", "SHH", BrandType.RESTAURANT);
        setId(brand, brandId);
        return brand;
    }

    private static LegalEntity legalEntity(UUID companyId, UUID brandId, UUID legalEntityId) throws Exception {
        LegalEntity legalEntity = new LegalEntity(
                companyId,
                brandId,
                "SH Hala Trading",
                "SH Hala Trading AR",
                "CR-100");
        setId(legalEntity, legalEntityId);
        return legalEntity;
    }

    private static CurrentUser user(UUID companyId, Set<String> permissions, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), companyId, "oidc-subject", permissions, scopes);
    }

    private static void setId(Object entity, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
