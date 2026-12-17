package com.smartdungeon.dto;

import com.smartdungeon.model.Resultat;
import com.smartdungeon.model.references.Caracteristique;

public record JetDto(Caracteristique caracteristique, int de, int modificateur, int seuil,
                     int total, boolean reussi, Resultat resultat) {
}
