package com.ikal.ops.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class AuditCommandTest {

    @Test
    void createsAuditCommandForKnowledgeBaseAuditEventShape() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();

        AuditCommand command = new AuditCommand(
                companyId,
                legalEntityId,
                brandId,
                actorUserId,
                " orders.order.read ",
                " order ",
                resourceId,
                " {\"reason\":\"sensitive\"} ");

        assertThat(command.ikalCompanyId()).isEqualTo(companyId);
        assertThat(command.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(command.brandId()).isEqualTo(brandId);
        assertThat(command.actorUserId()).isEqualTo(actorUserId);
        assertThat(command.action()).isEqualTo("orders.order.read");
        assertThat(command.resourceType()).isEqualTo("order");
        assertThat(command.resourceId()).isEqualTo(resourceId);
        assertThat(command.detailsJson()).isEqualTo("{\"reason\":\"sensitive\"}");
    }

    @Test
    void legacyFactoryLeavesOptionalBrandAbsent() {
        AuditCommand command = AuditCommand.of(null, null, null, "audit.export", "report", UUID.randomUUID());

        assertThat(command.brandId()).isNull();
    }

    @Test
    void factoryCreatesCommandWithoutDetails() {
        UUID resourceId = UUID.randomUUID();

        AuditCommand command = AuditCommand.of(null, null, null, "audit.export", "report", resourceId);

        assertThat(command.action()).isEqualTo("audit.export");
        assertThat(command.resourceType()).isEqualTo("report");
        assertThat(command.resourceId()).isEqualTo(resourceId);
        assertThat(command.detailsJson()).isNull();
    }

    @Test
    void withDetailsReturnsNewCommandWithNormalizedDetails() {
        AuditCommand original = AuditCommand.of(null, null, null, "audit.export", "report", UUID.randomUUID());

        AuditCommand updated = original.withDetails(" {\"format\":\"csv\"} ");

        assertThat(updated).isNotSameAs(original);
        assertThat(original.detailsJson()).isNull();
        assertThat(updated.detailsJson()).isEqualTo("{\"format\":\"csv\"}");
    }

    @Test
    void requiresAction() {
        assertThatThrownBy(() -> AuditCommand.of(null, null, null, null, "order", UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("action is required");
        assertThatThrownBy(() -> AuditCommand.of(null, null, null, " ", "order", UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("action is required");
    }

    @Test
    void treatsBlankOptionalTextAsAbsent() {
        AuditCommand command = new AuditCommand(
                null,
                null,
                null,
                "audit.sensitive.read",
                " ",
                null,
                " ");

        assertThat(command.resourceType()).isNull();
        assertThat(command.detailsJson()).isNull();
    }
}
