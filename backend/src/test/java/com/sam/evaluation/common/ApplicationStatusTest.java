package com.sam.evaluation.common;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.sam.evaluation.common.ApplicationStatus.APPROVED;
import static com.sam.evaluation.common.ApplicationStatus.DRAFT;
import static com.sam.evaluation.common.ApplicationStatus.PENDING_ADVISOR;
import static com.sam.evaluation.common.ApplicationStatus.PENDING_REP;
import static com.sam.evaluation.common.ApplicationStatus.REJECTED;
import static com.sam.evaluation.common.ApplicationStatus.RETURNED;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The status machine from section 8 of the design spec, checked for every pair of statuses.
 */
class ApplicationStatusTest {

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED = Map.of(
            DRAFT, EnumSet.of(PENDING_REP),
            RETURNED, EnumSet.of(PENDING_REP),
            PENDING_REP, EnumSet.of(PENDING_ADVISOR, REJECTED, RETURNED),
            PENDING_ADVISOR, EnumSet.of(APPROVED, REJECTED, RETURNED),
            APPROVED, EnumSet.noneOf(ApplicationStatus.class),
            REJECTED, EnumSet.noneOf(ApplicationStatus.class));

    @Test
    void statusMachineAllowsOnlySpecTransitions() {
        for (ApplicationStatus from : ApplicationStatus.values()) {
            for (ApplicationStatus to : ApplicationStatus.values()) {
                assertThat(from.canTransitionTo(to))
                        .as(from + " -> " + to)
                        .isEqualTo(ALLOWED.get(from).contains(to));
            }
        }
    }

    @Test
    void onlyDraftAndReturnedAreEditable() {
        for (ApplicationStatus status : ApplicationStatus.values()) {
            assertThat(status.isEditable()).as(status.name()).isEqualTo(status == DRAFT || status == RETURNED);
        }
    }
}
