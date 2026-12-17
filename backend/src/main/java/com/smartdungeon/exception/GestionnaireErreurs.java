package com.smartdungeon.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

import java.util.stream.Collectors;

/**
 * Transforme les erreurs en réponses JSON lisibles par le front.
 */
@RestControllerAdvice
public class GestionnaireErreurs {

    private static final Logger log = LoggerFactory.getLogger(GestionnaireErreurs.class);

    private final ErreursIA erreursIA;

    public GestionnaireErreurs(ErreursIA erreursIA) {
        this.erreursIA = erreursIA;
    }

    /** Requête invalide (champ manquant, valeur hors limites...). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(erreur -> erreur.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message);
    }

    /** Erreur métier avec son code (401, 404, 409, 400...). */
    @ExceptionHandler(ErreurJeu.class)
    public ProblemDetail erreurJeu(ErreurJeu e) {
        return ProblemDetail.forStatusAndDetail(e.getStatut(), e.getMessage());
    }

    /** Erreur métier levée dans un service. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail regleMetier(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    /** Ollama n'est pas lancé ou pas joignable. */
    @ExceptionHandler(ResourceAccessException.class)
    public ProblemDetail ollamaInjoignable(ResourceAccessException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, erreursIA.messagePourJoueur(e));
    }

    /** Ollama a répondu par une erreur (modèle absent, surcharge...). */
    @ExceptionHandler({NonTransientAiException.class, TransientAiException.class})
    public ProblemDetail erreurOllama(RuntimeException e) {
        log.warn("Erreur Ollama : {}", e.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, erreursIA.messagePourJoueur(e));
    }
}
