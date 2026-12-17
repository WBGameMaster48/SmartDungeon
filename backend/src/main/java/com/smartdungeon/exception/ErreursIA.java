package com.smartdungeon.exception;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.net.ConnectException;

/**
 * Traduit une erreur venant d'Ollama en message compréhensible par le joueur.
 * Sert pour les réponses classiques (GestionnaireErreurs) et pour le streaming (événement "erreur").
 */
@Component
public class ErreursIA {

    private final String modele;

    public ErreursIA(@Value("${spring.ai.ollama.chat.model}") String modele) {
        this.modele = modele;
    }

    /**
     * Ollama est arrêté ou le modèle n'est pas installé : inutile de réessayer,
     * il faut prévenir le joueur.
     */
    public boolean estPanneOllama(Throwable erreur) {
        return !messagePourJoueur(erreur).startsWith("Le maître du jeu a eu un problème");
    }

    public String messagePourJoueur(Throwable erreur) {
        for (Throwable cause = erreur; cause != null; cause = cause.getCause()) {
            // Ollama n'est pas lancé (RestClient pour les réponses classiques, WebClient pour le streaming)
            if (cause instanceof ConnectException
                    || cause instanceof ResourceAccessException
                    || cause instanceof WebClientRequestException) {
                return "Le maître du jeu ne répond pas : vérifiez qu'Ollama est lancé (ollama serve).";
            }
            // Ollama répond 404 quand le modèle n'est pas téléchargé
            if (cause instanceof HttpClientErrorException.NotFound
                    || cause instanceof WebClientResponseException.NotFound
                    || (cause.getMessage() != null && cause.getMessage().contains("not found"))) {
                return "Le modèle " + modele + " n'est pas installé dans Ollama : lancez « ollama pull " + modele + " ».";
            }
        }
        return "Le maître du jeu a eu un problème, réessayez. (" + erreur.getClass().getSimpleName() + ")";
    }
}
