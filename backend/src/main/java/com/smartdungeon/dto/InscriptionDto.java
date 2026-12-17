package com.smartdungeon.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** POST /api/auth/inscription */
public record InscriptionDto(
        @NotBlank(message = "Le pseudo est obligatoire")
        @Size(min = 3, max = 30, message = "Le pseudo doit faire entre 3 et 30 caractères")
        String pseudo,

        @NotBlank(message = "L'e-mail est obligatoire")
        @Email(message = "E-mail invalide")
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(min = 8, max = 100, message = "Le mot de passe doit faire au moins 8 caractères")
        String motDePasse
) {
}
