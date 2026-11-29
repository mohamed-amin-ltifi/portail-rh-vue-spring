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
import com.portail.employes.repository.DepartmentRepository;
import com.portail.employes.repository.EmployeeRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@Transactional
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;

    public EmployeeService(EmployeeRepository employeeRepository, DepartmentRepository departmentRepository) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<EmployeeResponse> search(String query, Long departmentId, EmployeeStatus status, Pageable pageable) {
        String pattern = StringUtils.hasText(query) ? "%" + query.trim().toLowerCase() + "%" : null;
        return PageResponse.from(employeeRepository.search(pattern, departmentId, status, pageable)
                .map(EmployeeResponse::from));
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
        return EmployeeResponse.from(employeeRepository.save(employee));
    }

    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = getEntity(id);
        String email = normalizeEmail(request.email());
        if (employeeRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("Un employé utilise déjà l'email " + email);
        }
        apply(employee, request, email);
        return EmployeeResponse.from(employee);
    }

    public void delete(Long id) {
        employeeRepository.delete(getEntity(id));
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
