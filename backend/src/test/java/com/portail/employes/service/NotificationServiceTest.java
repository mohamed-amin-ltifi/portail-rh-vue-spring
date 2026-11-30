package com.portail.employes.service;

import com.portail.employes.exception.ResourceNotFoundException;
import com.portail.employes.model.AppUser;
import com.portail.employes.model.Notification;
import com.portail.employes.model.Role;
import com.portail.employes.repository.AppUserRepository;
import com.portail.employes.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository repository;

    @Mock
    private AppUserRepository userRepository;

    private NotificationService service;
    private AppUser admin1;
    private AppUser admin2;

    @BeforeEach
    void setUp() {
        service = new NotificationService(repository, userRepository,
                Clock.fixed(Instant.parse("2026-06-10T09:00:00Z"), ZoneId.of("UTC")));
        admin1 = new AppUser("rh1", "x", Role.ADMIN, null);
        admin1.setId(1L);
        admin2 = new AppUser("rh2", "x", Role.ADMIN, null);
        admin2.setId(2L);
    }

    @Test
    void notifyAdmins_skipsTheAuthorOfTheAction() {
        when(userRepository.findByRoleAndEnabledTrue(Role.ADMIN)).thenReturn(List.of(admin1, admin2));

        service.notifyAdmins("Nouvelle demande", "/conges", "RH1");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getRecipient()).isSameAs(admin2);
        assertThat(captor.getValue().getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 6, 10, 9, 0));
    }

    @Test
    void notifyEmployee_doesNothingWithoutAnAccount() {
        when(userRepository.findByEmployeeId(5L)).thenReturn(Optional.empty());

        service.notifyEmployee(5L, "msg", null);

        verify(repository, never()).save(any());
    }

    @Test
    void markRead_refusesSomeoneElsesNotification() {
        when(userRepository.findByUsernameIgnoreCase("rh1")).thenReturn(Optional.of(admin1));
        Notification forOther = new Notification(admin2, "msg", null, LocalDateTime.now());
        when(repository.findById(9L)).thenReturn(Optional.of(forOther));

        assertThatThrownBy(() -> service.markRead("rh1", 9L)).isInstanceOf(ResourceNotFoundException.class);
        assertThat(forOther.isRead()).isFalse();
    }
}
