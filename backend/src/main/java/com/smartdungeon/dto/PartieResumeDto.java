package com.smartdungeon.dto;

import com.smartdungeon.model.references.StatutPartie;

import java.time.LocalDateTime;

/** Carte de l'écran Mes parties : GET /api/parties */
public record PartieResumeDto(Long id, String nomSurvivant, String lieuActuel, int numeroTour,
                              StatutPartie statut, int pv, int pvMax, ArcResumeDto arc,
                              String derniereNarration, LocalDateTime dateDerniereAction) {
}
