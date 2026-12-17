package com.smartdungeon.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** POST /api/parties/{id}/tours */
public record ActionDto(
        @NotBlank(message = "L'action ne peut pas être vide")
        @Size(max = 1000, message = "1000 caractères maximum")
        String texte
) {
}
