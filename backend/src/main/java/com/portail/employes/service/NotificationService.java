package com.portail.employes.service;

import com.portail.employes.dto.NotificationFeed;
import com.portail.employes.dto.NotificationResponse;
import com.portail.employes.exception.ResourceNotFoundException;
import com.portail.employes.model.AppUser;
import com.portail.employes.model.Notification;
import com.portail.employes.model.Role;
import com.portail.employes.repository.AppUserRepository;
import com.portail.employes.repository.NotificationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/** In-app notifications shown under the bell icon. */
@Service
@Transactional
public class NotificationService {

    private static final int FEED_SIZE = 20;

    private final NotificationRepository repository;
    private final AppUserRepository userRepository;
    private final Clock clock;

    public NotificationService(NotificationRepository repository, AppUserRepository userRepository, Clock clock) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    /** Notifies the account linked to an employee, if any. */
    public void notifyEmployee(Long employeeId, String message, String link) {
        userRepository.findByEmployeeId(employeeId)
                .filter(AppUser::isEnabled)
                .ifPresent(user -> repository.save(new Notification(user, message, link, LocalDateTime.now(clock))));
    }

    /** Notifies every active administrator except {@code exceptUsername} (the person who triggered it). */
    public void notifyAdmins(String message, String link, String exceptUsername) {
        LocalDateTime now = LocalDateTime.now(clock);
        userRepository.findByRoleAndEnabledTrue(Role.ADMIN).stream()
                .filter(admin -> !admin.getUsername().equalsIgnoreCase(exceptUsername))
                .forEach(admin -> repository.save(new Notification(admin, message, link, now)));
    }

    @Transactional(readOnly = true)
    public NotificationFeed feed(String username) {
        AppUser user = user(username);
        return new NotificationFeed(
                repository.countByRecipientIdAndReadFalse(user.getId()),
                repository.findByRecipientIdOrderByCreatedAtDescIdDesc(user.getId(), PageRequest.of(0, FEED_SIZE))
                        .stream().map(NotificationResponse::from).toList());
    }

    public void markRead(String username, Long id) {
        AppUser user = user(username);
        Notification n = repository.findById(id)
                .filter(x -> x.getRecipient().getId().equals(user.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Notification introuvable : " + id));
        n.setRead(true);
    }

    public int markAllRead(String username) {
        return repository.markAllRead(user(username).getId());
    }

    private AppUser user(String username) {
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new AccessDeniedException("Compte introuvable"));
    }
}
