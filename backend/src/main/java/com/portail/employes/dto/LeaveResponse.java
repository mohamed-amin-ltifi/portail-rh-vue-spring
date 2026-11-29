package com.portail.employes.dto;

import com.portail.employes.model.Employee;
import com.portail.employes.model.LeaveRequest;
import com.portail.employes.model.LeaveStatus;
import com.portail.employes.model.LeaveType;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record LeaveResponse(
        Long id,
        Long employeeId,
        String employeeName,
        String departmentName,
        LeaveType type,
        LocalDate startDate,
        LocalDate endDate,
        int workingDays,
        String reason,
        LeaveStatus status,
        String decisionComment,
        String decidedBy,
        LocalDateTime createdAt,
        LocalDateTime decidedAt
) {

    public static LeaveResponse from(LeaveRequest l) {
        Employee e = l.getEmployee();
        return new LeaveResponse(l.getId(), e.getId(), e.getFirstName() + " " + e.getLastName(),
                e.getDepartment() != null ? e.getDepartment().getName() : null,
                l.getType(), l.getStartDate(), l.getEndDate(), l.getWorkingDays(), l.getReason(),
                l.getStatus(), l.getDecisionComment(), l.getDecidedBy(), l.getCreatedAt(), l.getDecidedAt());
    }
}
