package com.smartdungeon.dto;

/**
 * Un morceau de la narration envoyé en streaming (événement SSE "morceau").
 * Le front les met bout à bout au fur et à mesure qu'ils arrivent.
 */
public record MorceauNarration(String texte) {
}
