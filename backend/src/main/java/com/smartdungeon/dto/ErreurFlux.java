package com.smartdungeon.dto;

/**
 * Erreur survenue pendant un streaming (événement SSE "erreur").
 */
public record ErreurFlux(String message) {
}
