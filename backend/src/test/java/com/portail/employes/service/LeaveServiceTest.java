package com.portail.employes.service;

import com.portail.employes.dto.CalendarEntry;
import com.portail.employes.dto.LeaveBalance;
import com.portail.employes.dto.LeaveCreateRequest;
import com.portail.employes.dto.LeaveResponse;
import com.portail.employes.exception.BusinessRuleException;
import com.portail.employes.exception.ConflictException;
import com.portail.employes.model.*;
import com.portail.employes.repository.AppUserRepository;
import com.portail.employes.repository.EmployeeRepository;
import com.portail.employes.repository.LeaveRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaveServiceTest {

    /** Wednesday. */
    private static final LocalDate TODAY = LocalDate.of(2026, 6, 10);
    private static final LocalDate NEXT_MONDAY = LocalDate.of(2026, 6, 15);
    private static final LocalDate NEXT_FRIDAY = LocalDate.of(2026, 6, 19);

    @Mock
    private LeaveRequestRepository leaveRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private AppUserRepository userRepository;

    @Mock
    private AuditService auditService;

    @Mock
    private NotificationService notificationService;

    private LeaveService service;
    private Employee sarah;
    private Employee thomas;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new LeaveService(leaveRepository, employeeRepository, userRepository, auditService, notificationService, clock, 25);
        sarah = employee(1L, "Sarah", "Benali");
        thomas = employee(2L, "Thomas", "Martin");
        lenient().when(userRepository.findByUsernameIgnoreCase("sarah"))
                .thenReturn(Optional.of(new AppUser("sarah", "x", Role.EMPLOYEE, sarah)));
        lenient().when(userRepository.findByUsernameIgnoreCase("admin"))
                .thenReturn(Optional.of(new AppUser("admin", "x", Role.ADMIN, null)));
        lenient().when(employeeRepository.findById(1L)).thenReturn(Optional.of(sarah));
        lenient().when(employeeRepository.findById(2L)).thenReturn(Optional.of(thomas));
        lenient().when(leaveRepository.save(any(LeaveRequest.class))).thenAnswer(inv -> {
            LeaveRequest l = inv.getArgument(0);
            l.setId(100L);
            return l;
        });
    }

    private static Employee employee(long id, String first, String last) {
        Employee e = new Employee();
        e.setId(id);
        e.setFirstName(first);
        e.setLastName(last);
        return e;
    }

    private static LeaveRequest leave(Employee e, LeaveStatus status, LocalDate start) {
        LeaveRequest l = new LeaveRequest();
        l.setId(50L);
        l.setEmployee(e);
        l.setType(LeaveType.PAID_LEAVE);
        l.setStartDate(start);
        l.setEndDate(start.plusDays(4));
        l.setWorkingDays(5);
        l.setStatus(status);
        l.setCreatedAt(LocalDateTime.of(2026, 6, 1, 10, 0));
        return l;
    }

    private static LeaveCreateRequest request(Long employeeId, LeaveType type, LocalDate start, LocalDate end) {
        return new LeaveCreateRequest(employeeId, type, start, end, "  Vacances  ");
    }

    @Test
    void create_computesWorkingDaysAndStartsPending() {
        LeaveResponse created = service.create("sarah", request(null, LeaveType.PAID_LEAVE, NEXT_MONDAY, NEXT_FRIDAY));

        assertThat(created.status()).isEqualTo(LeaveStatus.PENDING);
        assertThat(created.workingDays()).isEqualTo(5);
        assertThat(created.employeeName()).isEqualTo("Sarah Benali");
        assertThat(created.reason()).isEqualTo("Vacances");
        assertThat(created.createdAt()).isEqualTo(TODAY.atTime(9, 0));
        verify(auditService).record(eq("sarah"), eq(AuditAction.CREATE), eq("LeaveRequest"), eq(100L), contains("Sarah Benali"));
        verify(notificationService).notifyAdmins(contains("Nouvelle demande de congé de Sarah Benali (5 j"), eq("/conges"), eq("sarah"));
    }

    @Test
    void create_employeeAlwaysFilesForThemselves() {
        service.create("sarah", request(2L, LeaveType.RTT, NEXT_MONDAY, NEXT_MONDAY));

        ArgumentCaptor<LeaveRequest> captor = ArgumentCaptor.forClass(LeaveRequest.class);
        verify(leaveRepository).save(captor.capture());
        assertThat(captor.getValue().getEmployee()).isSameAs(sarah);
    }

    @Test
    void create_adminCanFileForAnyEmployeeIncludingPastDates() {
        LeaveResponse created = service.create("admin", request(2L, LeaveType.RTT, TODAY.minusDays(7), TODAY.minusDays(7)));
        assertThat(created.employeeId()).isEqualTo(2L);
    }

    @Test
    void create_rejectsEndBeforeStart() {
        assertThatThrownBy(() -> service.create("sarah", request(null, LeaveType.RTT, NEXT_FRIDAY, NEXT_MONDAY)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("date de fin");
    }

    @Test
    void create_rejectsPastStartForEmployeesExceptSickLeave() {
        LocalDate lastMonday = LocalDate.of(2026, 6, 8);
        assertThatThrownBy(() -> service.create("sarah", request(null, LeaveType.PAID_LEAVE, lastMonday, lastMonday)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("passé");

        assertThat(service.create("sarah", request(null, LeaveType.SICK, lastMonday, lastMonday)).workingDays()).isEqualTo(1);
    }

    @Test
    void create_rejectsPeriodWithoutWorkingDay() {
        assertThatThrownBy(() -> service.create("sarah",
                request(null, LeaveType.RTT, LocalDate.of(2026, 6, 13), LocalDate.of(2026, 6, 14))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("aucun jour ouvré");
    }

    @Test
    void create_rejectsRequestsSpanningTwoYears() {
        assertThatThrownBy(() -> service.create("sarah",
                request(null, LeaveType.PAID_LEAVE, LocalDate.of(2026, 12, 28), LocalDate.of(2027, 1, 4))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void create_rejectsOverlap() {
        when(leaveRepository.existsOverlap(1L, LeaveStatus.ACTIVE, NEXT_MONDAY, NEXT_FRIDAY)).thenReturn(true);

        assertThatThrownBy(() -> service.create("sarah", request(null, LeaveType.RTT, NEXT_MONDAY, NEXT_FRIDAY)))
                .isInstanceOf(ConflictException.class);
        verify(leaveRepository, never()).save(any());
    }

    @Test
    void create_rejectsPaidLeaveBeyondRemainingBalance() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);
        when(leaveRepository.sumWorkingDays(1L, LeaveType.PAID_LEAVE, LeaveStatus.APPROVED, from, to)).thenReturn(18L);
        when(leaveRepository.sumWorkingDays(1L, LeaveType.PAID_LEAVE, LeaveStatus.PENDING, from, to)).thenReturn(4L);

        assertThatThrownBy(() -> service.create("sarah", request(null, LeaveType.PAID_LEAVE, NEXT_MONDAY, NEXT_FRIDAY)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("3 jour(s) disponible(s), 5 demandé(s)");
    }

    @Test
    void create_failsForAccountWithoutEmployee() {
        when(userRepository.findByUsernameIgnoreCase("orphan"))
                .thenReturn(Optional.of(new AppUser("orphan", "x", Role.EMPLOYEE, null)));

        assertThatThrownBy(() -> service.create("orphan", request(null, LeaveType.RTT, NEXT_MONDAY, NEXT_MONDAY)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void balance_subtractsTakenAndPendingDays() {
        when(employeeRepository.existsById(1L)).thenReturn(true);
        when(leaveRepository.sumWorkingDays(eq(1L), eq(LeaveType.PAID_LEAVE), eq(LeaveStatus.APPROVED), any(), any())).thenReturn(10L);
        when(leaveRepository.sumWorkingDays(eq(1L), eq(LeaveType.PAID_LEAVE), eq(LeaveStatus.PENDING), any(), any())).thenReturn(5L);

        LeaveBalance balance = service.balance("sarah", 2L, null);

        assertThat(balance).isEqualTo(new LeaveBalance(1L, 2026, 25, 10, 5, 10));
    }

    @Test
    void search_restrictsEmployeesToTheirOwnRequests() {
        PageRequest pr = PageRequest.of(0, 10);
        when(leaveRepository.search(any(), any(), eq(pr))).thenReturn(new PageImpl<>(List.of(), pr, 0));

        service.search("sarah", 2L, null, pr);
        verify(leaveRepository).search(1L, null, pr);

        service.search("admin", 2L, LeaveStatus.PENDING, pr);
        verify(leaveRepository).search(2L, LeaveStatus.PENDING, pr);
    }

    @Test
    void approve_recordsDecision() {
        LeaveRequest pending = leave(sarah, LeaveStatus.PENDING, NEXT_MONDAY);
        when(leaveRepository.findById(50L)).thenReturn(Optional.of(pending));

        LeaveResponse result = service.approve("admin", 50L, " Bonnes vacances ");

        assertThat(result.status()).isEqualTo(LeaveStatus.APPROVED);
        assertThat(result.decidedBy()).isEqualTo("admin");
        assertThat(result.decisionComment()).isEqualTo("Bonnes vacances");
        assertThat(result.decidedAt()).isNotNull();
        verify(notificationService).notifyEmployee(eq(1L), contains("a été validée : « Bonnes vacances »"), eq("/conges"));
        verify(auditService).record(eq("admin"), eq(AuditAction.APPROVE), eq("LeaveRequest"), eq(50L), any());
    }

    @Test
    void approve_isAdminOnlyAndOnlyForPendingRequests() {
        assertThatThrownBy(() -> service.approve("sarah", 50L, null)).isInstanceOf(AccessDeniedException.class);

        when(leaveRepository.findById(50L)).thenReturn(Optional.of(leave(sarah, LeaveStatus.REJECTED, NEXT_MONDAY)));
        assertThatThrownBy(() -> service.approve("admin", 50L, null))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("déjà été traitée");
    }

    @Test
    void cancel_ownFutureApprovedLeave() {
        when(leaveRepository.findById(50L)).thenReturn(Optional.of(leave(sarah, LeaveStatus.APPROVED, NEXT_MONDAY)));

        assertThat(service.cancel("sarah", 50L).status()).isEqualTo(LeaveStatus.CANCELLED);
        verify(notificationService).notifyAdmins(contains("a annulé sa demande validée"), eq("/conges"), eq("sarah"));
    }

    @Test
    void cancel_byAdminNotifiesTheEmployee() {
        when(leaveRepository.findById(50L)).thenReturn(Optional.of(leave(sarah, LeaveStatus.PENDING, NEXT_MONDAY)));

        service.cancel("admin", 50L);

        verify(notificationService).notifyEmployee(eq(1L), contains("annulé par les RH"), eq("/conges"));
    }

    @Test
    void calendar_hidesOtherPeoplesLeaveTypeAndPendingRequestsFromEmployees() {
        LeaveRequest own = leave(sarah, LeaveStatus.APPROVED, NEXT_MONDAY);
        LeaveRequest other = leave(thomas, LeaveStatus.APPROVED, NEXT_MONDAY);
        other.setType(LeaveType.SICK);
        LocalDate from = LocalDate.of(2026, 6, 1);
        LocalDate to = LocalDate.of(2026, 6, 30);
        when(leaveRepository.findOverlapping(from, to, List.of(LeaveStatus.APPROVED), null)).thenReturn(List.of(own, other));

        List<CalendarEntry> entries = service.calendar("sarah", from, to, null);

        assertThat(entries).extracting(CalendarEntry::type).containsExactly(LeaveType.PAID_LEAVE, null);
    }

    @Test
    void calendar_adminSeesPendingAndTypes() {
        LeaveRequest other = leave(thomas, LeaveStatus.PENDING, NEXT_MONDAY);
        other.setType(LeaveType.SICK);
        LocalDate from = LocalDate.of(2026, 6, 1);
        LocalDate to = LocalDate.of(2026, 6, 30);
        when(leaveRepository.findOverlapping(from, to, LeaveStatus.ACTIVE, 3L)).thenReturn(List.of(other));

        assertThat(service.calendar("admin", from, to, 3L)).singleElement()
                .extracting(CalendarEntry::type, CalendarEntry::status)
                .containsExactly(LeaveType.SICK, LeaveStatus.PENDING);
    }

    @Test
    void calendar_rejectsInvalidOrTooLongRanges() {
        assertThatThrownBy(() -> service.calendar("sarah", TODAY, TODAY.minusDays(1), null))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.calendar("sarah", TODAY, TODAY.plusDays(62), null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("62 jours");
    }

    @Test
    void cancel_refusesSomeoneElsesRequest() {
        when(leaveRepository.findById(50L)).thenReturn(Optional.of(leave(thomas, LeaveStatus.PENDING, NEXT_MONDAY)));

        assertThatThrownBy(() -> service.cancel("sarah", 50L)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void cancel_refusesLeaveThatAlreadyStarted() {
        when(leaveRepository.findById(50L)).thenReturn(Optional.of(leave(sarah, LeaveStatus.APPROVED, TODAY)));

        assertThatThrownBy(() -> service.cancel("sarah", 50L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("ne peut plus être annulée");
    }
}
