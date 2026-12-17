package com.smartdungeon.ia;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.smartdungeon.dto.QuestionCreation;

import java.util.List;

/**
 * Formes JSON demandées à l'IA (le schéma de chaque record est envoyé à Ollama).
 * Elles sont séparées des DTO du front : Java les vérifie avant de s'en servir.
 */
public final class ReponsesIA {

    private ReponsesIA() {
    }

    // Integer et pas int : l'IA oublie parfois une valeur, ValidationIA la complète au lieu de tout rejeter
    public record CaracteristiquesIA(@JsonProperty("FORCE") Integer force,
                                     @JsonProperty("AGILITE") Integer agilite,
                                     @JsonProperty("PERCEPTION") Integer perception,
                                     @JsonProperty("SANG_FROID") Integer sangFroid) {
    }

    public record JustificationsIA(@JsonProperty("FORCE") String force,
                                   @JsonProperty("AGILITE") String agilite,
                                   @JsonProperty("PERCEPTION") String perception,
                                   @JsonProperty("SANG_FROID") String sangFroid) {
    }

    /** prompts/creation-survivant.txt */
    public record SurvivantIA(String metier, CaracteristiquesIA caracteristiques, JustificationsIA justifications,
                              List<String> inventaire, String queteFinale) {
    }

    /** prompts/creation-aleatoire.txt */
    public record AleatoireIA(String nom, String histoire, SurvivantIA survivant) {
    }

    /** prompts/creation-questions.txt */
    public record QuestionsIA(boolean complet, List<QuestionCreation> questions) {
    }

    public record ArcIA(String titre, List<String> objectifs, String retournement) {
    }

    /** prompts/creation-scenario.txt */
    public record ScenarioIA(String lieuDepart, List<ArcIA> arcs, String narration, String situation,
                             List<String> choix) {
    }

    /** prompts/tour-analyse.txt */
    public record AnalyseIA(boolean objectifAtteint, String objetTrouve, String objetPerdu, String lieuActuel,
                            String situation, List<String> choix) {
    }
}
