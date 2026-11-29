package com.portail.employes.dto;

/** Paid-leave balance for one employee and one calendar year, in working days. */
public record LeaveBalance(Long employeeId, int year, long allowance, long taken, long pending, long remaining) {
}
