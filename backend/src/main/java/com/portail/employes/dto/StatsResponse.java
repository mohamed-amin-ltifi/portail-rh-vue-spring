package com.portail.employes.dto;

import java.math.BigDecimal;
import java.util.List;

public record StatsResponse(
        long totalEmployees,
        long activeEmployees,
        long onLeaveEmployees,
        long inactiveEmployees,
        long totalDepartments,
        /** Null for non-administrators. */
        BigDecimal averageSalary,
        long pendingLeaveRequests,
        long employeesOnLeaveToday,
        List<DepartmentCount> employeesByDepartment
) {
    public record DepartmentCount(Long departmentId, String departmentName, long count) {
    }

    public StatsResponse withoutSalary() {
        return new StatsResponse(totalEmployees, activeEmployees, onLeaveEmployees, inactiveEmployees,
                totalDepartments, null, pendingLeaveRequests, employeesOnLeaveToday, employeesByDepartment);
    }
}
