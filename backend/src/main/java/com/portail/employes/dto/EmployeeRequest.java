package com.portail.employes.dto;

import com.portail.employes.model.EmployeeStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EmployeeRequest(
        @NotBlank(message = "Le prénom est obligatoire")
        @Size(max = 80)
        String firstName,

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 80)
        String lastName,

        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "L'email n'est pas valide")
        @Size(max = 150)
        String email,

        @Pattern(regexp = "^$|^[+0-9 ().-]{6,30}$", message = "Le téléphone n'est pas valide")
        String phone,

        @NotBlank(message = "Le poste est obligatoire")
        @Size(max = 100)
        String jobTitle,

        @PositiveOrZero(message = "Le salaire doit être positif")
        @Digits(integer = 8, fraction = 2)
        BigDecimal salary,

        @NotNull(message = "La date d'embauche est obligatoire")
        @PastOrPresent(message = "La date d'embauche ne peut pas être dans le futur")
        LocalDate hireDate,

        EmployeeStatus status,

        Long departmentId
) {
}
