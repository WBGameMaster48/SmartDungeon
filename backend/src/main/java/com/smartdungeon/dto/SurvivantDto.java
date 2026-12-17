package com.smartdungeon.dto;

import com.smartdungeon.model.references.Caracteristique;
import com.smartdungeon.model.references.Etat;

import java.util.List;
import java.util.Map;

/** Les caractéristiques valent directement le modificateur (+2, 0...). */
public record SurvivantDto(String nom, String histoire, int pv, int pvMax,
                           Map<Caracteristique, Integer> caracteristiques,
                           List<Etat> etats, List<ObjetDto> inventaire) {
}
