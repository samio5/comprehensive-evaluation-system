package com.sam.evaluation.common;

/**
 * Status of a bonus application. Stored by name in {@code bonus_application.status}.
 * See section 8 of the design spec for the allowed transitions.
 */
public enum ApplicationStatus {
    DRAFT,
    PENDING_REP,
    PENDING_ADVISOR,
    APPROVED,
    REJECTED,
    RETURNED
}
