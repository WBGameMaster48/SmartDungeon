package com.smartdungeon.dto;

/**
 * Réponse du maître du jeu à une action du joueur.
 */
public record NarrationResponse(String partieId, String narration) {
}
