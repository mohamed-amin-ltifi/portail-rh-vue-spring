package com.portail.employes.dto;

import com.portail.employes.model.Department;
import com.portail.employes.model.Employee;
import com.portail.employes.model.EmployeeStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EmployeeResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        String jobTitle,
        BigDecimal salary,
        LocalDate hireDate,
        EmployeeStatus status,
        Long departmentId,
        String departmentName
) {

    public static EmployeeResponse from(Employee e) {
        Department d = e.getDepartment();
        return new EmployeeResponse(e.getId(), e.getFirstName(), e.getLastName(), e.getEmail(),
                e.getPhone(), e.getJobTitle(), e.getSalary(), e.getHireDate(), e.getStatus(),
                d != null ? d.getId() : null, d != null ? d.getName() : null);
    }

    /** Salary is confidential: only administrators can see it. */
    public EmployeeResponse withoutSalary() {
        return new EmployeeResponse(id, firstName, lastName, email, phone, jobTitle, null, hireDate,
                status, departmentId, departmentName);
    }
}
