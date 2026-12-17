package com.smartdungeon.dto;

/** Réponse de la connexion : le jeton part ensuite dans l'en-tête Authorization: Bearer ... */
public record JetonDto(String jeton, String pseudo) {
}
