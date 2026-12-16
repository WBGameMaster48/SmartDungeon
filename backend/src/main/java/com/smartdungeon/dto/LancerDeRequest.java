package com.smartdungeon.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Corps de POST /api/des/lancer, par exemple { "nombreDes": 1, "nombreFaces": 20 }.
 */
public record LancerDeRequest(
        @Min(value = 1, message = "Il faut lancer au moins 1 dé")
        @Max(value = 20, message = "20 dés maximum")
        int nombreDes,

        @Min(value = 2, message = "Un dé doit avoir au moins 2 faces")
        @Max(value = 100, message = "100 faces maximum")
        int nombreFaces
) {
}
