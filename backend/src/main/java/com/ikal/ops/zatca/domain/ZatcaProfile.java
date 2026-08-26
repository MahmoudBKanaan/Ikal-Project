package com.ikal.ops.zatca.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "zatca_profiles")
public class ZatcaProfile extends IkalScopedEntity {
    @Column(name = "legal_entity_id", nullable = false, updatable = false)
    private UUID legalEntityId;
    @Column(name = "environment", nullable = false, length = 30)
    private String environment;
    @Column(name = "configuration_json")
    private String configurationJson;
    @Column(name = "credential_reference", nullable = false, length = 255)
    private String credentialReference;
    @Column(name = "status", nullable = false, length = 30)
    private String status;
    @Column(name = "simulation", nullable = false)
    private boolean simulation;
    @Column(name = "production_approved", nullable = false)
    private boolean productionApproved;

    protected ZatcaProfile() {
    }

    public ZatcaProfile(UUID companyId, UUID legalEntityId, String environment,
            String configurationJson, String credentialReference, String status,
            boolean simulation, boolean productionApproved) {
        super(companyId);
        this.legalEntityId = Objects.requireNonNull(legalEntityId, "legalEntityId is required");
        this.environment = environment;
        this.configurationJson = configurationJson;
        this.credentialReference = credentialReference;
        this.status = status;
        this.simulation = simulation;
        this.productionApproved = productionApproved;
    }

    public void update(String environment, String configurationJson, String status,
            boolean simulation, boolean productionApproved) {
        if (productionApproved && (!"PRODUCTION".equals(environment) || simulation)) {
            throw new IllegalArgumentException("production approval requires a production profile");
        }
        this.environment = environment;
        this.configurationJson = configurationJson;
        this.status = status;
        this.simulation = simulation;
        this.productionApproved = productionApproved;
    }

    public UUID getLegalEntityId() { return legalEntityId; }
    public String getEnvironment() { return environment; }
    public String getConfigurationJson() { return configurationJson; }
    public String getCredentialReference() { return credentialReference; }
    public String getStatus() { return status; }
    public boolean isSimulation() { return simulation; }
    public boolean isProductionApproved() { return productionApproved; }
}
