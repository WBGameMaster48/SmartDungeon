package com.smartdungeon.dto;

import com.smartdungeon.model.references.Caracteristique;

import java.util.List;
import java.util.Map;

/** Le survivant proposé par le MJ (aperçu) : rien n'est sauvegardé. */
public record SurvivantGenere(String metier,
                              Map<Caracteristique, Integer> caracteristiques,
                              Map<Caracteristique, String> justifications,
                              List<String> inventaire,
                              String queteFinale) {
}
