package com.portail.employes.dto;

import com.portail.employes.model.LeaveStatus;
import com.portail.employes.model.LeaveType;

import java.time.LocalDate;

/** One absence in the team calendar. {@code type} is null when the viewer may not see it (privacy). */
public record CalendarEntry(Long leaveId, Long employeeId, String employeeName, String departmentName,
                            LocalDate startDate, LocalDate endDate, LeaveType type, LeaveStatus status) {
}
