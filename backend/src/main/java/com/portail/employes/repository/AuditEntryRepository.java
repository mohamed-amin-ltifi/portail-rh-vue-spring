package com.portail.employes.repository;

import com.portail.employes.model.AuditAction;
import com.portail.employes.model.AuditEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditEntryRepository extends JpaRepository<AuditEntry, Long> {

    @Query("""
            select a from AuditEntry a
            where (:actor is null or lower(a.actor) = :actor)
              and (:entityType is null or a.entityType = :entityType)
              and (:action is null or a.action = :action)
            """)
    Page<AuditEntry> search(@Param("actor") String actor,
                            @Param("entityType") String entityType,
                            @Param("action") AuditAction action,
                            Pageable pageable);
}
