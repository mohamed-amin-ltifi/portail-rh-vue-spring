package com.portail.employes.service;

import com.portail.employes.dto.DepartmentRequest;
import com.portail.employes.dto.DepartmentResponse;
import com.portail.employes.exception.ConflictException;
import com.portail.employes.exception.ResourceNotFoundException;
import com.portail.employes.model.AuditAction;
import com.portail.employes.model.Department;
import com.portail.employes.repository.DepartmentRepository;
import com.portail.employes.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditService auditService;

    public DepartmentService(DepartmentRepository departmentRepository, EmployeeRepository employeeRepository,
                             AuditService auditService) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> findAll() {
        Map<Long, Long> counts = departmentRepository.countEmployeesByDepartment().stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[2]));
        return departmentRepository.findAll().stream()
                .sorted((a, b) -> a.getName().compareToIgnoreCase(b.getName()))
                .map(d -> DepartmentResponse.from(d, counts.getOrDefault(d.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public DepartmentResponse findById(Long id) {
        Department department = getEntity(id);
        return DepartmentResponse.from(department, employeeRepository.countByDepartmentId(id));
    }

    public DepartmentResponse create(DepartmentRequest request) {
        if (departmentRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new ConflictException("Un département nommé '" + request.name().trim() + "' existe déjà");
        }
        Department saved = departmentRepository.save(new Department(request.name().trim(), request.description()));
        auditService.record(AuditAction.CREATE, "Department", saved.getId(), saved.getName());
        return DepartmentResponse.from(saved, 0);
    }

    public DepartmentResponse update(Long id, DepartmentRequest request) {
        Department department = getEntity(id);
        if (departmentRepository.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw new ConflictException("Un département nommé '" + request.name().trim() + "' existe déjà");
        }
        department.setName(request.name().trim());
        department.setDescription(request.description());
        auditService.record(AuditAction.UPDATE, "Department", id, department.getName());
        return DepartmentResponse.from(department, employeeRepository.countByDepartmentId(id));
    }

    public void delete(Long id) {
        Department department = getEntity(id);
        long count = employeeRepository.countByDepartmentId(id);
        if (count > 0) {
            throw new ConflictException("Impossible de supprimer le département : " + count + " employé(s) y sont rattachés");
        }
        departmentRepository.delete(department);
        auditService.record(AuditAction.DELETE, "Department", id, department.getName());
    }

    Department getEntity(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Département introuvable : " + id));
    }
}
