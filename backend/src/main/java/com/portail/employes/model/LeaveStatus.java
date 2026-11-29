package com.portail.employes.model;

import java.util.List;

public enum LeaveStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED;

    /** Statuses that reserve the period (used for overlap and balance checks). */
    public static final List<LeaveStatus> ACTIVE = List.of(PENDING, APPROVED);
}
