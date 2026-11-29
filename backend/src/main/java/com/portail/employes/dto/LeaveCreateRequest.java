package com.portail.employes.dto;

import com.portail.employes.model.LeaveType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record LeaveCreateRequest(
        /** Only used when an administrator files a request on behalf of an employee. */
        Long employeeId,

        @NotNull(message = "Le type de congé est obligatoire")
        LeaveType type,

        @NotNull(message = "La date de début est obligatoire")
        LocalDate startDate,

        @NotNull(message = "La date de fin est obligatoire")
        LocalDate endDate,

        @Size(max = 500, message = "Le motif ne doit pas dépasser 500 caractères")
        String reason
) {
}
