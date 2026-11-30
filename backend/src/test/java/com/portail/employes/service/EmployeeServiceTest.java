package com.portail.employes.service;

import com.portail.employes.dto.EmployeeRequest;
import com.portail.employes.dto.EmployeeResponse;
import com.portail.employes.dto.PageResponse;
import com.portail.employes.dto.StatsResponse;
import com.portail.employes.exception.ConflictException;
import com.portail.employes.exception.ResourceNotFoundException;
import com.portail.employes.model.Department;
import com.portail.employes.model.Employee;
import com.portail.employes.model.EmployeeStatus;
import com.portail.employes.model.LeaveStatus;
import com.portail.employes.repository.AppUserRepository;
import com.portail.employes.repository.DepartmentRepository;
import com.portail.employes.repository.EmployeeRepository;
import com.portail.employes.repository.LeaveRequestRepository;
import com.portail.employes.repository.NotificationRepository;
import com.portail.employes.model.AuditAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private LeaveRequestRepository leaveRepository;

    @Mock
    private AppUserRepository userRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private AuditService auditService;

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 10);

    private EmployeeService employeeService;

    private Department it;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        employeeService = new EmployeeService(employeeRepository, departmentRepository, leaveRepository, userRepository,
                notificationRepository, auditService, clock);
        it = new Department("Informatique", "Dev");
        it.setId(1L);
    }

    private static EmployeeRequest request(String email, Long departmentId) {
        return new EmployeeRequest("  Sarah ", " Benali ", email, "", "Développeuse",
                new BigDecimal("48000"), LocalDate.of(2021, 3, 15), null, departmentId);
    }

    @Test
    void create_normalizesFieldsAndDefaultsStatusToActive() {
        when(employeeRepository.existsByEmailIgnoreCase("sarah@entreprise.fr")).thenReturn(false);
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(it));
        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> {
            Employee e = inv.getArgument(0);
            e.setId(10L);
            return e;
        });

        EmployeeResponse created = employeeService.create(request(" Sarah@Entreprise.FR ", 1L));

        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        Employee saved = captor.getValue();
        assertThat(saved.getFirstName()).isEqualTo("Sarah");
        assertThat(saved.getLastName()).isEqualTo("Benali");
        assertThat(saved.getEmail()).isEqualTo("sarah@entreprise.fr");
        assertThat(saved.getPhone()).isNull();
        assertThat(saved.getStatus()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(saved.getDepartment()).isSameAs(it);
        assertThat(created.id()).isEqualTo(10L);
        assertThat(created.departmentName()).isEqualTo("Informatique");
        verify(auditService).record(AuditAction.CREATE, "Employee", 10L, "Sarah Benali (sarah@entreprise.fr)");
    }

    @Test
    void create_rejectsDuplicateEmail() {
        when(employeeRepository.existsByEmailIgnoreCase("sarah@entreprise.fr")).thenReturn(true);

        assertThatThrownBy(() -> employeeService.create(request("sarah@entreprise.fr", null)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("sarah@entreprise.fr");
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void create_rejectsUnknownDepartment() {
        when(employeeRepository.existsByEmailIgnoreCase(any())).thenReturn(false);
        when(departmentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.create(request("x@entreprise.fr", 99L)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void update_allowsKeepingOwnEmail() {
        Employee existing = new Employee();
        existing.setId(5L);
        existing.setEmail("sarah@entreprise.fr");
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(employeeRepository.existsByEmailIgnoreCaseAndIdNot("sarah@entreprise.fr", 5L)).thenReturn(false);

        EmployeeResponse updated = employeeService.update(5L, request("sarah@entreprise.fr", null));

        assertThat(updated.firstName()).isEqualTo("Sarah");
        assertThat(updated.departmentId()).isNull();
    }

    @Test
    void update_rejectsEmailOfAnotherEmployee() {
        Employee existing = new Employee();
        existing.setId(5L);
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(employeeRepository.existsByEmailIgnoreCaseAndIdNot("taken@entreprise.fr", 5L)).thenReturn(true);

        assertThatThrownBy(() -> employeeService.update(5L, request("taken@entreprise.fr", null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void findById_throwsWhenMissing() {
        when(employeeRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.findById(42L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void delete_removesExistingEmployee() {
        Employee existing = new Employee();
        when(employeeRepository.findById(3L)).thenReturn(Optional.of(existing));

        employeeService.delete(3L);

        verify(leaveRepository).deleteByEmployeeId(3L);
        verify(notificationRepository).deleteByRecipientEmployeeId(3L);
        verify(userRepository).deleteByEmployeeId(3L);
        verify(auditService).record(eq(AuditAction.DELETE), eq("Employee"), eq(3L), any());
        verify(employeeRepository).delete(existing);
    }

    @Test
    void exportCsv_quotesCellsAndNeutralisesFormulas() {
        Employee e = new Employee();
        e.setFirstName("=HYPERLINK(\"x\")");
        e.setLastName("Benali");
        e.setEmail("sarah@entreprise.fr");
        e.setJobTitle("Dev; \"senior\"");
        e.setHireDate(LocalDate.of(2021, 3, 15));
        e.setSalary(new BigDecimal("48000.00"));
        e.setStatus(EmployeeStatus.ACTIVE);
        e.setDepartment(it);
        when(employeeRepository.search(eq("%ben%"), eq(null), eq(null), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(e)));

        String csv = employeeService.exportCsv("Ben", null, null);

        String[] lines = csv.split("\n");
        assertThat(lines[0]).startsWith("\uFEFFNom;Prénom;Email");
        assertThat(lines[1]).isEqualTo("\"Benali\";\"'=HYPERLINK(\"\"x\"\")\";\"sarah@entreprise.fr\";;"
                + "\"Dev; \"\"senior\"\"\";\"Informatique\";\"2021-03-15\";\"48000.00\";\"ACTIVE\"");
    }

    @Test
    void search_buildsLowercaseLikePatternAndIgnoresBlankQuery() {
        Pageable pageable = PageRequest.of(0, 10);
        when(employeeRepository.search(any(), any(), any(), eq(pageable))).thenReturn(new PageImpl<>(List.of(), pageable, 0));

        employeeService.search("  BenAli ", 1L, EmployeeStatus.ACTIVE, pageable);
        verify(employeeRepository).search("%benali%", 1L, EmployeeStatus.ACTIVE, pageable);

        PageResponse<EmployeeResponse> page = employeeService.search("   ", null, null, pageable);
        verify(employeeRepository).search(null, null, null, pageable);
        assertThat(page.totalElements()).isZero();
    }

    @Test
    void stats_aggregatesCountsAndRoundsAverageSalary() {
        when(employeeRepository.count()).thenReturn(4L);
        when(employeeRepository.countByStatus(EmployeeStatus.ACTIVE)).thenReturn(2L);
        when(employeeRepository.countByStatus(EmployeeStatus.ON_LEAVE)).thenReturn(1L);
        when(employeeRepository.countByStatus(EmployeeStatus.INACTIVE)).thenReturn(1L);
        when(departmentRepository.count()).thenReturn(1L);
        when(employeeRepository.averageSalary()).thenReturn(new BigDecimal("45333.3333"));
        when(departmentRepository.countEmployeesByDepartment())
                .thenReturn(List.<Object[]>of(new Object[]{1L, "Informatique", 4L}));
        when(leaveRepository.countByStatus(LeaveStatus.PENDING)).thenReturn(3L);
        when(leaveRepository.countEmployeesOnLeave(TODAY)).thenReturn(1L);

        StatsResponse stats = employeeService.stats();

        assertThat(stats.totalEmployees()).isEqualTo(4);
        assertThat(stats.activeEmployees()).isEqualTo(2);
        assertThat(stats.averageSalary()).isEqualByComparingTo("45333.33");
        assertThat(stats.pendingLeaveRequests()).isEqualTo(3);
        assertThat(stats.employeesOnLeaveToday()).isEqualTo(1);
        assertThat(stats.employeesByDepartment())
                .containsExactly(new StatsResponse.DepartmentCount(1L, "Informatique", 4L));
    }

    @Test
    void stats_returnsZeroAverageWhenNoSalary() {
        when(employeeRepository.averageSalary()).thenReturn(null);
        when(departmentRepository.countEmployeesByDepartment()).thenReturn(List.of());

        assertThat(employeeService.stats().averageSalary()).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
