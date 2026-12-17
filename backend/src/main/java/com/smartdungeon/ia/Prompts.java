package com.smartdungeon.ia;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Les prompts de resources/prompts/*.txt, chargés une fois au démarrage. */
@Component
public class Prompts {

    private final Map<String, String> textes = new HashMap<>();

    public Prompts(ResourcePatternResolver ressources) throws IOException {
        for (Resource fichier : ressources.getResources("classpath:prompts/*.txt")) {
            String nom = fichier.getFilename().replace(".txt", "");
            textes.put(nom, fichier.getContentAsString(StandardCharsets.UTF_8).strip());
        }
    }

    /** Ex. get("creation-questions") pour prompts/creation-questions.txt */
    public String get(String nom) {
        String texte = textes.get(nom);
        if (texte == null) {
            throw new UncheckedIOException(new IOException("Prompt introuvable : prompts/" + nom + ".txt"));
        }
        return texte;
    }
}
