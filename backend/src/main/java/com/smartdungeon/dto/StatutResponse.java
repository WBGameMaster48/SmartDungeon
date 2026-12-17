package com.smartdungeon.dto;

/**
 * État de l'IA, pour diagnostiquer rapidement : GET /api/statut.
 *
 * @param ollamaJoignable Ollama répond sur son port
 * @param modele          modèle utilisé par le maître du jeu
 * @param rag             état du RAG (actif, désactivé, indisponible...)
 * @param passagesLore    nombre de passages du lore indexés
 */
public record StatutResponse(boolean ollamaJoignable, String modele, String rag, int passagesLore) {
}
