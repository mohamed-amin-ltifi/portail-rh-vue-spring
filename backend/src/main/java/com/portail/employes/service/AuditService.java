package com.portail.employes.service;

import com.portail.employes.dto.AuditEntryResponse;
import com.portail.employes.dto.PageResponse;
import com.portail.employes.model.AuditAction;
import com.portail.employes.model.AuditEntry;
import com.portail.employes.repository.AuditEntryRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;

/** Append-only journal of sensitive actions (who did what, when). */
@Service
public class AuditService {

    private final AuditEntryRepository repository;
    private final Clock clock;

    public AuditService(AuditEntryRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /** Records an action by the current user, inside the caller's transaction (rolled back with it). */
    @Transactional(propagation = Propagation.REQUIRED)
    public void record(AuditAction action, String entityType, Long entityId, String details) {
        record(currentActor(), action, entityType, entityId, details);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void record(String actor, AuditAction action, String entityType, Long entityId, String details) {
        repository.save(new AuditEntry(LocalDateTime.now(clock), actor, action, entityType, entityId, truncate(details)));
    }

    /** Commits even if the caller's transaction rolls back (e.g. failed logins). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordIndependently(String actor, AuditAction action, String entityType, Long entityId, String details) {
        record(actor, action, entityType, entityId, details);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditEntryResponse> search(String actor, String entityType, AuditAction action, Pageable pageable) {
        String a = StringUtils.hasText(actor) ? actor.trim().toLowerCase() : null;
        String t = StringUtils.hasText(entityType) ? entityType.trim() : null;
        return PageResponse.from(repository.search(a, t, action, pageable).map(AuditEntryResponse::from));
    }

    private static String currentActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() ? auth.getName() : "system";
    }

    private static String truncate(String s) {
        return s != null && s.length() > 500 ? s.substring(0, 497) + "..." : s;
    }
}
