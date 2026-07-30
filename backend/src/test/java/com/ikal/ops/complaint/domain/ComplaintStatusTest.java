package com.ikal.ops.complaint.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ComplaintStatusTest {

    @Test
    void definesAndParsesExactlyTheSkbComplaintStatuses() throws Exception {
        assertThat(ComplaintStatus.values()).extracting(Enum::name).containsExactly(
                "OPEN", "IN_REVIEW", "WAITING_CUSTOMER", "RESOLVED", "REJECTED", "CLOSED");
        assertThat(ComplaintStatus.fromApiValue(" open ")).isEqualTo(ComplaintStatus.OPEN);
        assertThat(ComplaintStatus.fromApiValue("in-review"))
                .isEqualTo(ComplaintStatus.IN_REVIEW);
        assertThat(ComplaintStatus.fromApiValue("waiting customer"))
                .isEqualTo(ComplaintStatus.WAITING_CUSTOMER);
        assertThat(ComplaintStatus.fromApiValue("resolved"))
                .isEqualTo(ComplaintStatus.RESOLVED);
        assertThat(ComplaintStatus.fromApiValue("REJECTED"))
                .isEqualTo(ComplaintStatus.REJECTED);
        assertThat(ComplaintStatus.fromApiValue("closed"))
                .isEqualTo(ComplaintStatus.CLOSED);

        Method parser = ComplaintStatus.class.getMethod("fromApiValue", String.class);
        assertThat(parser.getAnnotation(JsonCreator.class).mode())
                .isEqualTo(JsonCreator.Mode.DELEGATING);
    }

    @Test
    void rejectsMissingAndUnknownApiStatuses() {
        assertThatThrownBy(() -> ComplaintStatus.fromApiValue(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("status is required");
        assertThatThrownBy(() -> ComplaintStatus.fromApiValue(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("status is required");
        assertThatThrownBy(() -> ComplaintStatus.fromApiValue("ESCALATED_SECRET"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("unsupported complaint status");
    }

    @Test
    void enforcesTheControlledComplaintTransitionMatrix() {
        Map<ComplaintStatus, Set<ComplaintStatus>> allowed = Map.of(
                ComplaintStatus.OPEN, Set.of(
                        ComplaintStatus.OPEN, ComplaintStatus.IN_REVIEW,
                        ComplaintStatus.WAITING_CUSTOMER, ComplaintStatus.REJECTED,
                        ComplaintStatus.CLOSED),
                ComplaintStatus.IN_REVIEW, Set.of(
                        ComplaintStatus.IN_REVIEW, ComplaintStatus.WAITING_CUSTOMER,
                        ComplaintStatus.RESOLVED, ComplaintStatus.REJECTED,
                        ComplaintStatus.CLOSED),
                ComplaintStatus.WAITING_CUSTOMER, Set.of(
                        ComplaintStatus.WAITING_CUSTOMER, ComplaintStatus.IN_REVIEW,
                        ComplaintStatus.RESOLVED, ComplaintStatus.REJECTED,
                        ComplaintStatus.CLOSED),
                ComplaintStatus.RESOLVED, Set.of(
                        ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED,
                        ComplaintStatus.IN_REVIEW),
                ComplaintStatus.REJECTED, Set.of(
                        ComplaintStatus.REJECTED, ComplaintStatus.CLOSED,
                        ComplaintStatus.IN_REVIEW),
                ComplaintStatus.CLOSED, Set.of(ComplaintStatus.CLOSED));

        for (ComplaintStatus current : ComplaintStatus.values()) {
            for (ComplaintStatus target : ComplaintStatus.values()) {
                assertThat(current.canTransitionTo(target))
                        .as("%s -> %s", current, target)
                        .isEqualTo(allowed.get(current).contains(target));
            }
            assertThat(current.canTransitionTo(null)).isFalse();
        }
    }
}
