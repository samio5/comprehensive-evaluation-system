package com.sam.evaluation.common;

/**
 * The four user roles. Stored by name in {@code sys_user.role}.
 */
public enum Role {
    STUDENT,
    CLASS_REP,
    ADVISOR,
    ADMIN;

    public ApplicationStatus reviewStatus() {
        return switch (this) {
            case CLASS_REP -> ApplicationStatus.PENDING_REP;
            case ADVISOR -> ApplicationStatus.PENDING_ADVISOR;
            default -> null;
        };
    }
}
