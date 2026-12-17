package com.smartdungeon.dto;

import com.smartdungeon.model.references.StatutPartie;

import java.util.List;

/** Réponse d'un tour joué. lieuActuel : ajouté au contrat, le lieu peut changer pendant le tour. */
public record TourDto(int numero, String actionJoueur, String narration, String situation, JetDto jet,
                      SurvivantDto survivant, List<ArcDto> arcs, StatutPartie statut, List<String> choix,
                      String lieuActuel) {
}
