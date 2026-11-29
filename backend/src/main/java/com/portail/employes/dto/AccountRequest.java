package com.portail.employes.dto;

import com.portail.employes.model.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AccountRequest(
        @NotBlank(message = "L'identifiant est obligatoire")
        @Pattern(regexp = "^[a-zA-Z0-9._-]{3,60}$", message = "3 à 60 caractères : lettres, chiffres, . _ -")
        String username,

        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caractères")
        String password,

        Role role
) {
}
