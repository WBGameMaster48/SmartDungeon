package com.smartdungeon.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de POST /api/parties/{partieId}/actions, par exemple { "action": "J'ouvre la porte du bunker" }.
 */
public record ActionJoueurRequest(
        @NotBlank(message = "L'action ne peut pas être vide")
        @Size(max = 1000, message = "1000 caractères maximum")
        String action
) {
}
