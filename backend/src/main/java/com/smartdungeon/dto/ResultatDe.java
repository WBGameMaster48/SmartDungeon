package com.smartdungeon.dto;

import java.util.List;

/**
 * Résultat d'un lancer : chaque dé et le total. Exemple : 2d6 → des = [3, 5], total = 8.
 */
public record ResultatDe(int nombreDes, int nombreFaces, List<Integer> des, int total) {
}
