package com.smartdungeon.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/** POST /api/parties/questions, /api/parties/apercu et /api/parties */
public record CreationDto(
        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 60, message = "60 caractères maximum pour le nom")
        String nom,

        @NotBlank(message = "L'histoire est obligatoire")
        @Size(max = 1000, message = "1000 caractères maximum pour l'histoire")
        String histoire,

        /** Peut être null ou vide */
        List<ReponseCreation> reponses,

        /** null pour l'aperçu, rempli pour la création (le survivant validé dans l'aperçu) */
        SurvivantGenere survivant
) {
}
