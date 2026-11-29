package com.portail.employes.repository;

import com.portail.employes.model.Employee;
import com.portail.employes.model.EmployeeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    long countByStatus(EmployeeStatus status);

    long countByDepartmentId(Long departmentId);

    @Query("select avg(e.salary) from Employee e where e.salary is not null")
    BigDecimal averageSalary();

    @EntityGraph(attributePaths = "department")
    @Query("""
            select e from Employee e
            where (:search is null
                   or lower(e.firstName) like :search
                   or lower(e.lastName) like :search
                   or lower(e.email) like :search
                   or lower(e.jobTitle) like :search)
              and (:departmentId is null or e.department.id = :departmentId)
              and (:status is null or e.status = :status)
            """)
    Page<Employee> search(@Param("search") String search,
                          @Param("departmentId") Long departmentId,
                          @Param("status") EmployeeStatus status,
                          Pageable pageable);
}
