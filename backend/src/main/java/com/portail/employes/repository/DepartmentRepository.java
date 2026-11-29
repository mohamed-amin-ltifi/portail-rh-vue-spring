package com.portail.employes.repository;

import com.portail.employes.model.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    /** Each row: [departmentId, departmentName, employeeCount]. */
    @Query("select d.id, d.name, count(e) from Department d left join d.employees e group by d.id, d.name order by d.name")
    List<Object[]> countEmployeesByDepartment();
}
