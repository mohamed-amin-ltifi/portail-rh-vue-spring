package com.portail.employes.dto;

import com.portail.employes.model.AuditAction;
import com.portail.employes.model.AuditEntry;

import java.time.LocalDateTime;

public record AuditEntryResponse(Long id, LocalDateTime timestamp, String actor, AuditAction action,
                                 String entityType, Long entityId, String details) {

    public static AuditEntryResponse from(AuditEntry e) {
        return new AuditEntryResponse(e.getId(), e.getTimestamp(), e.getActor(), e.getAction(),
                e.getEntityType(), e.getEntityId(), e.getDetails());
    }
}
