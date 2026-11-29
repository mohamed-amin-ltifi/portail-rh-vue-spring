package com.portail.employes.dto;

import java.math.BigDecimal;
import java.util.List;

public record StatsResponse(
        long totalEmployees,
        long activeEmployees,
        long onLeaveEmployees,
        long inactiveEmployees,
        long totalDepartments,
        BigDecimal averageSalary,
        List<DepartmentCount> employeesByDepartment
) {
    public record DepartmentCount(Long departmentId, String departmentName, long count) {
    }
}
