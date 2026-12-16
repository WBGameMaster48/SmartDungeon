package com.smartdungeon.exception;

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

    /** Requête invalide (champ manquant, valeur hors limites...). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(erreur -> erreur.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message);
    }

    /** Erreur métier levée dans un service. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail regleMetier(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    /** Ollama n'est pas lancé ou pas joignable. */
    @ExceptionHandler(ResourceAccessException.class)
    public ProblemDetail ollamaInjoignable(ResourceAccessException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Le maître du jeu ne répond pas : vérifiez qu'Ollama est lancé (ollama serve).");
    }
}
