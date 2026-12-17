package com.smartdungeon.dto;

/** Un tour de l'historique (tour 0 = situation de départ, sans action ni jet). */
public record TourHistoriqueDto(int numero, String actionJoueur, JetDto jet, String narration, String situation) {
}
