package com.portail.employes.service;

import com.portail.employes.dto.AnnouncementRequest;
import com.portail.employes.dto.AnnouncementResponse;
import com.portail.employes.dto.PageResponse;
import com.portail.employes.dto.UserInfo;
import com.portail.employes.exception.ResourceNotFoundException;
import com.portail.employes.model.Announcement;
import com.portail.employes.model.AnnouncementCategory;
import com.portail.employes.model.AuditAction;
import com.portail.employes.repository.AnnouncementRepository;
import com.portail.employes.repository.AppUserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@Transactional
public class AnnouncementService {

    private final AnnouncementRepository repository;
    private final AppUserRepository userRepository;
    private final AuditService auditService;
    private final Clock clock;

    public AnnouncementService(AnnouncementRepository repository, AppUserRepository userRepository,
                               AuditService auditService, Clock clock) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<AnnouncementResponse> feed(AnnouncementCategory category, Pageable pageable) {
        return PageResponse.from(repository.feed(category, pageable).map(AnnouncementResponse::from));
    }

    public AnnouncementResponse create(String username, AnnouncementRequest request) {
        Announcement a = new Announcement();
        apply(a, request);
        a.setAuthorUsername(username);
        a.setAuthorName(userRepository.findByUsernameIgnoreCase(username).map(UserInfo::from)
                .map(UserInfo::displayName).orElse(username));
        a.setCreatedAt(LocalDateTime.now(clock));
        Announcement saved = repository.save(a);
        auditService.record(username, AuditAction.CREATE, "Announcement", saved.getId(), saved.getTitle());
        return AnnouncementResponse.from(saved);
    }

    public AnnouncementResponse update(String username, Long id, AnnouncementRequest request) {
        Announcement a = get(id);
        apply(a, request);
        a.setUpdatedAt(LocalDateTime.now(clock));
        auditService.record(username, AuditAction.UPDATE, "Announcement", id, a.getTitle());
        return AnnouncementResponse.from(a);
    }

    public void delete(String username, Long id) {
        Announcement a = get(id);
        repository.delete(a);
        auditService.record(username, AuditAction.DELETE, "Announcement", id, a.getTitle());
    }

    private static void apply(Announcement a, AnnouncementRequest r) {
        a.setTitle(r.title().trim());
        a.setContent(r.content().trim());
        a.setCategory(r.category() != null ? r.category() : AnnouncementCategory.INFO);
        a.setPinned(r.pinned());
    }

    private Announcement get(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Annonce introuvable : " + id));
    }
}
