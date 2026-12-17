package com.smartdungeon.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Réglages du jeu lus dans application.yaml (préfixe "smartdungeon").
 */
@ConfigurationProperties(prefix = "smartdungeon")
public record JeuProperties(Memoire memoire, Rag rag, boolean prechauffage, Jeton jeton, Temperatures temperatures) {

    /**
     * @param declenchement nombre de tours à partir duquel les anciens tours sont résumés
     * @param toursGardes   nombre de derniers tours gardés mot pour mot après le résumé
     */
    public record Memoire(int declenchement, int toursGardes) {
    }

    /**
     * @param actif            active le RAG sur le lore
     * @param nombrePassages   nombre de passages du lore ajoutés au prompt
     * @param seuilSimilarite  similarité minimale (0 à 1) pour qu'un passage soit retenu
     */
    public record Rag(boolean actif, int nombrePassages, double seuilSimilarite) {
    }

    /** Signature et durée de vie des jetons de connexion. */
    public record Jeton(String secret, Duration duree) {
    }

    /** Température de chaque appel à l'IA qui renvoie du JSON. */
    public record Temperatures(double questions, double apercu, double aleatoire, double scenario, double analyse) {
    }
}
