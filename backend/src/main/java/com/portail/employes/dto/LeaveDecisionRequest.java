package com.portail.employes.dto;

import jakarta.validation.constraints.Size;

public record LeaveDecisionRequest(
        @Size(max = 500, message = "Le commentaire ne doit pas dépasser 500 caractères")
        String comment
) {
}
