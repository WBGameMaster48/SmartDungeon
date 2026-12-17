package com.smartdungeon.exception;

import org.springframework.http.HttpStatus;

/**
 * Erreur métier avec son code HTTP : GestionnaireErreurs la transforme en ProblemDetail,
 * et le front affiche le message (champ "detail").
 */
public class ErreurJeu extends RuntimeException {

    private final HttpStatus statut;

    public ErreurJeu(HttpStatus statut, String message) {
        super(message);
        this.statut = statut;
    }

    public HttpStatus getStatut() {
        return statut;
    }

    public static ErreurJeu nonAutorise(String message) {
        return new ErreurJeu(HttpStatus.UNAUTHORIZED, message);
    }

    public static ErreurJeu introuvable(String message) {
        return new ErreurJeu(HttpStatus.NOT_FOUND, message);
    }

    public static ErreurJeu conflit(String message) {
        return new ErreurJeu(HttpStatus.CONFLICT, message);
    }

    public static ErreurJeu invalide(String message) {
        return new ErreurJeu(HttpStatus.BAD_REQUEST, message);
    }
}
