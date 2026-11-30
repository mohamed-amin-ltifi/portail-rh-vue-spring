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
import com.portail.employes.model.AuditAction;
import com.portail.employes.model.LeaveStatus;
import com.portail.employes.repository.AppUserRepository;
import com.portail.employes.repository.DepartmentRepository;
import com.portail.employes.repository.EmployeeRepository;
import com.portail.employes.repository.LeaveRequestRepository;
import com.portail.employes.repository.NotificationRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final LeaveRequestRepository leaveRepository;
    private final AppUserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final AuditService auditService;
    private final Clock clock;

    public EmployeeService(EmployeeRepository employeeRepository, DepartmentRepository departmentRepository,
                           LeaveRequestRepository leaveRepository, AppUserRepository userRepository,
                           NotificationRepository notificationRepository, AuditService auditService, Clock clock) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.leaveRepository = leaveRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<EmployeeResponse> search(String query, Long departmentId, EmployeeStatus status, Pageable pageable) {
        return PageResponse.from(employeeRepository.search(likePattern(query), departmentId, status, pageable)
                .map(EmployeeResponse::from));
    }

    /** CSV (semicolon-separated, UTF-8 with BOM so Excel opens accents correctly). */
    @Transactional(readOnly = true)
    public String exportCsv(String query, Long departmentId, EmployeeStatus status) {
        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append("Nom;Prénom;Email;Téléphone;Poste;Département;Date d'embauche;Salaire;Statut\n");
        employeeRepository.search(likePattern(query), departmentId, status,
                        Pageable.unpaged(Sort.by("lastName", "firstName")))
                .forEach(e -> csv.append(String.join(";",
                        cell(e.getLastName()), cell(e.getFirstName()), cell(e.getEmail()), cell(e.getPhone()),
                        cell(e.getJobTitle()), cell(e.getDepartment() != null ? e.getDepartment().getName() : null),
                        cell(e.getHireDate() != null ? e.getHireDate().toString() : null),
                        cell(e.getSalary() != null ? e.getSalary().toPlainString() : null),
                        cell(e.getStatus().name()))).append('\n'));
        return csv.toString();
    }

    private static String cell(String value) {
        if (value == null) {
            return "";
        }
        // Neutralise spreadsheet formula injection, then quote.
        String v = value.matches("^[=+\\-@].*") ? "'" + value : value;
        return '"' + v.replace("\"", "\"\"") + '"';
    }

    private static String likePattern(String query) {
        return StringUtils.hasText(query) ? "%" + query.trim().toLowerCase() + "%" : null;
    }

    @Transactional(readOnly = true)
    public EmployeeResponse findById(Long id) {
        return EmployeeResponse.from(getEntity(id));
    }

    public EmployeeResponse create(EmployeeRequest request) {
        String email = normalizeEmail(request.email());
        if (employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Un employé utilise déjà l'email " + email);
        }
        Employee employee = new Employee();
        apply(employee, request, email);
        Employee saved = employeeRepository.save(employee);
        auditService.record(AuditAction.CREATE, "Employee", saved.getId(), fullName(saved) + " (" + email + ")");
        return EmployeeResponse.from(saved);
    }

    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = getEntity(id);
        String email = normalizeEmail(request.email());
        if (employeeRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("Un employé utilise déjà l'email " + email);
        }
        apply(employee, request, email);
        auditService.record(AuditAction.UPDATE, "Employee", id, fullName(employee));
        return EmployeeResponse.from(employee);
    }

    public void delete(Long id) {
        Employee employee = getEntity(id);
        leaveRepository.deleteByEmployeeId(id);
        notificationRepository.deleteByRecipientEmployeeId(id);
        userRepository.deleteByEmployeeId(id);
        employeeRepository.delete(employee);
        auditService.record(AuditAction.DELETE, "Employee", id, fullName(employee) + " (" + employee.getEmail() + ")");
    }

    private static String fullName(Employee e) {
        return e.getFirstName() + " " + e.getLastName();
    }

    @Transactional(readOnly = true)
    public StatsResponse stats() {
        BigDecimal avg = employeeRepository.averageSalary();
        List<StatsResponse.DepartmentCount> byDepartment = departmentRepository.countEmployeesByDepartment().stream()
                .map(row -> new StatsResponse.DepartmentCount((Long) row[0], (String) row[1], (Long) row[2]))
                .toList();
        return new StatsResponse(
                employeeRepository.count(),
                employeeRepository.countByStatus(EmployeeStatus.ACTIVE),
                employeeRepository.countByStatus(EmployeeStatus.ON_LEAVE),
                employeeRepository.countByStatus(EmployeeStatus.INACTIVE),
                departmentRepository.count(),
                avg != null ? avg.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO,
                leaveRepository.countByStatus(LeaveStatus.PENDING),
                leaveRepository.countEmployeesOnLeave(LocalDate.now(clock)),
                byDepartment);
    }

    private void apply(Employee employee, EmployeeRequest request, String email) {
        employee.setFirstName(request.firstName().trim());
        employee.setLastName(request.lastName().trim());
        employee.setEmail(email);
        employee.setPhone(StringUtils.hasText(request.phone()) ? request.phone().trim() : null);
        employee.setJobTitle(request.jobTitle().trim());
        employee.setSalary(request.salary());
        employee.setHireDate(request.hireDate());
        employee.setStatus(request.status() != null ? request.status() : EmployeeStatus.ACTIVE);
        employee.setDepartment(resolveDepartment(request.departmentId()));
    }

    private Department resolveDepartment(Long departmentId) {
        if (departmentId == null) {
            return null;
        }
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Département introuvable : " + departmentId));
    }

    private Employee getEntity(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employé introuvable : " + id));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
