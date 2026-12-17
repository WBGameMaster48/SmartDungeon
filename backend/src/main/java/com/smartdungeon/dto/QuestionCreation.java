package com.smartdungeon.dto;

import java.util.List;

/** Une question du MJ pour compléter l'histoire, avec 3 réponses cliquables. */
public record QuestionCreation(String id, String question, List<String> suggestions) {
}
