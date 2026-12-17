package com.smartdungeon.dto;

import java.util.List;

/** complet = rien ne manque, le front passe directement à l'aperçu. */
public record QuestionsCreation(boolean complet, List<QuestionCreation> questions) {
}
