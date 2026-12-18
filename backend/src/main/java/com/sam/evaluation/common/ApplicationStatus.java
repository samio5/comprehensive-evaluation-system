package com.sam.evaluation.common;

import java.util.EnumSet;
import java.util.Set;

/**
 * Status of a bonus application. Stored by name in {@code bonus_application.status}.
 * The allowed transitions follow section 8 of the design spec and are checked only here.
 */
public enum ApplicationStatus {
    DRAFT,
    PENDING_REP,
    PENDING_ADVISOR,
    APPROVED,
    REJECTED,
    RETURNED;

    /** Whether the status machine allows moving from this status to {@code target}. */
    public boolean canTransitionTo(ApplicationStatus target) {
        return nextStatuses().contains(target);
    }

    /** Whether the owner may still change the application (and its files). */
    public boolean isEditable() {
        return this == DRAFT || this == RETURNED;
    }

    private Set<ApplicationStatus> nextStatuses() {
        return switch (this) {
            case DRAFT, RETURNED -> EnumSet.of(PENDING_REP);
            case PENDING_REP -> EnumSet.of(PENDING_ADVISOR, REJECTED, RETURNED);
            case PENDING_ADVISOR -> EnumSet.of(APPROVED, REJECTED, RETURNED);
            case APPROVED, REJECTED -> EnumSet.noneOf(ApplicationStatus.class);
        };
    }
}
