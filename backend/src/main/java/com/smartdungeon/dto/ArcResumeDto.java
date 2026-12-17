package com.smartdungeon.dto;

/** L'arc affiché sur une carte de "Mes parties". */
public record ArcResumeDto(int ordre, String titre, int objectifsAtteints, int objectifsTotal) {
}
