package com.portail.employes.service;

import com.portail.employes.dto.DepartmentRequest;
import com.portail.employes.dto.DepartmentResponse;
import com.portail.employes.exception.ConflictException;
import com.portail.employes.exception.ResourceNotFoundException;
import com.portail.employes.model.Department;
import com.portail.employes.repository.DepartmentRepository;
import com.portail.employes.repository.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private DepartmentService departmentService;

    private static Department department(long id, String name) {
        Department d = new Department(name, null);
        d.setId(id);
        return d;
    }

    @Test
    void findAll_sortsByNameAndAttachesEmployeeCounts() {
        when(departmentRepository.findAll()).thenReturn(List.of(department(2L, "RH"), department(1L, "Finance")));
        when(departmentRepository.countEmployeesByDepartment())
                .thenReturn(List.<Object[]>of(new Object[]{2L, "RH", 3L}, new Object[]{1L, "Finance", 0L}));

        List<DepartmentResponse> result = departmentService.findAll();

        assertThat(result).extracting(DepartmentResponse::name).containsExactly("Finance", "RH");
        assertThat(result).extracting(DepartmentResponse::employeeCount).containsExactly(0L, 3L);
    }

    @Test
    void create_trimsNameAndRejectsDuplicates() {
        when(departmentRepository.existsByNameIgnoreCase("Finance")).thenReturn(false, true);
        when(departmentRepository.save(any(Department.class))).thenAnswer(inv -> inv.getArgument(0));

        DepartmentResponse created = departmentService.create(new DepartmentRequest("  Finance ", "Compta"));
        assertThat(created.name()).isEqualTo("Finance");
        assertThat(created.employeeCount()).isZero();

        assertThatThrownBy(() -> departmentService.create(new DepartmentRequest("Finance", null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void update_changesNameAndDescription() {
        Department existing = department(1L, "Finance");
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(departmentRepository.existsByNameIgnoreCaseAndIdNot("Finances", 1L)).thenReturn(false);
        when(employeeRepository.countByDepartmentId(1L)).thenReturn(2L);

        DepartmentResponse updated = departmentService.update(1L, new DepartmentRequest("Finances", "Nouvelle desc"));

        assertThat(existing.getName()).isEqualTo("Finances");
        assertThat(updated.description()).isEqualTo("Nouvelle desc");
        assertThat(updated.employeeCount()).isEqualTo(2);
    }

    @Test
    void delete_refusesWhenEmployeesAreAttached() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department(1L, "Finance")));
        when(employeeRepository.countByDepartmentId(1L)).thenReturn(3L);

        assertThatThrownBy(() -> departmentService.delete(1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("3 employé");
        verify(departmentRepository, never()).delete(any());
    }

    @Test
    void delete_removesEmptyDepartment() {
        Department empty = department(1L, "Finance");
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(empty));
        when(employeeRepository.countByDepartmentId(1L)).thenReturn(0L);

        departmentService.delete(1L);

        verify(departmentRepository).delete(empty);
    }

    @Test
    void findById_throwsWhenMissing() {
        when(departmentRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> departmentService.findById(7L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
