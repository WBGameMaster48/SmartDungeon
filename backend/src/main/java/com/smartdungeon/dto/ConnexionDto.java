package com.smartdungeon.dto;

import jakarta.validation.constraints.NotBlank;

/** POST /api/auth/connexion : identifiant = pseudo ou e-mail. */
public record ConnexionDto(
        @NotBlank(message = "L'identifiant est obligatoire") String identifiant,
        @NotBlank(message = "Le mot de passe est obligatoire") String motDePasse
) {
}
