package com.smartdungeon.ia;

import com.smartdungeon.config.ReglagesIA;
import com.smartdungeon.exception.ErreursIA;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.Function;

/**
 * Appels à l'IA qui doivent renvoyer du JSON (création, scénario, analyse d'un tour).
 * <p>
 * Le schéma JSON du record est envoyé à Ollama, qui force la forme de la réponse.
 * Java vérifie ensuite le contenu (ex. caractéristiques 3, 2, 1, 0) : si c'est faux, un 2e essai,
 * et si c'est encore faux, l'appelant utilise une valeur de secours. Le jeu ne bloque jamais.
 */
@Component
public class AppelIA {

    private static final Logger log = LoggerFactory.getLogger(AppelIA.class);
    private static final int ESSAIS = 2;

    private final ChatClient ia;
    private final Prompts prompts;
    private final ReglagesIA reglages;
    private final ErreursIA erreursIA;

    public AppelIA(@Qualifier("iaSansMemoire") ChatClient ia, Prompts prompts, ReglagesIA reglages, ErreursIA erreursIA) {
        this.ia = ia;
        this.prompts = prompts;
        this.reglages = reglages;
        this.erreursIA = erreursIA;
    }

    /**
     * @param prompt      nom du prompt système (fichier dans resources/prompts)
     * @param message     message utilisateur (les données du joueur)
     * @param type        record attendu en JSON
     * @param valider     renvoie le résultat corrigé, ou null s'il est inutilisable
     * @param temperature créativité
     * @param numPredict  longueur max de la réponse, en tokens
     * @return le résultat validé, ou vide après 2 essais ratés
     */
    public <T, R> Optional<R> json(String prompt, String message, Class<T> type, Function<T, R> valider,
                                   double temperature, int numPredict) {
        for (int essai = 1; essai <= ESSAIS; essai++) {
            long debut = System.currentTimeMillis();
            try {
                T brut = ia.prompt()
                        .system(prompts.get(prompt))
                        .user(message)
                        .options(reglages.builder(temperature, numPredict))
                        .call()
                        .entity(type, spec -> spec.useProviderStructuredOutput());
                R resultat = brut == null ? null : valider.apply(brut);
                if (resultat != null) {
                    log.info("IA {} : réponse valide en {} ms (essai {})", prompt, System.currentTimeMillis() - debut, essai);
                    return Optional.of(resultat);
                }
                log.warn("IA {} : réponse incohérente (essai {}) : {}", prompt, essai, brut);
            } catch (RuntimeException e) {
                if (erreursIA.estPanneOllama(e)) {
                    throw e; // Ollama arrêté ou modèle absent : on prévient le joueur
                }
                log.warn("IA {} : réponse illisible (essai {}) : {}", prompt, essai, e.getMessage());
            }
        }
        return Optional.empty();
    }
}
