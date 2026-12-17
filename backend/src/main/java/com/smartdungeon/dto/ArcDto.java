package com.smartdungeon.dto;

import com.smartdungeon.model.references.StatutArc;

import java.util.List;

/** retournement : null tant que l'arc n'est pas TERMINE (le joueur ne doit pas le voir avant). */
public record ArcDto(int ordre, String titre, StatutArc statut, String retournement, List<ObjectifDto> objectifs) {
}
