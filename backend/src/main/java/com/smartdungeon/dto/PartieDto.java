package com.smartdungeon.dto;

import com.smartdungeon.model.references.StatutPartie;

import java.util.List;

/** État complet d'une partie : GET /api/parties/{id} et réponse de POST /api/parties. */
public record PartieDto(Long id, StatutPartie statut, String lieuActuel, int numeroTour, String queteFinale,
                        SurvivantDto survivant, List<ArcDto> arcs, List<TourHistoriqueDto> tours,
                        List<String> choix) {
}
