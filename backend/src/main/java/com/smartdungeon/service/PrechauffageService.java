package com.smartdungeon.service;

import com.smartdungeon.config.JeuProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import com.smartdungeon.config.ReglagesIA;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * Au démarrage, demande à Ollama de charger le modèle en mémoire (réponse de 1 token).
 * Sans ça, la toute première action du joueur attend le chargement (5 à 30 s selon le PC).
 * Le modèle reste ensuite chargé grâce à spring.ai.ollama.chat.keep-alive.
 */
@Service
public class PrechauffageService {

    private static final Logger log = LoggerFactory.getLogger(PrechauffageService.class);

    private final ChatModel chatModel;
    private final boolean actif;
    private final ReglagesIA reglages;

    public PrechauffageService(ChatModel chatModel, JeuProperties proprietes, ReglagesIA reglages) {
        this.chatModel = chatModel;
        this.actif = proprietes.prechauffage();
        this.reglages = reglages;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void auDemarrage() {
        if (!actif) {
            return;
        }
        Thread tache = new Thread(this::prechauffer, "prechauffage-ollama");
        tache.setDaemon(true);
        tache.start();
    }

    private void prechauffer() {
        long debut = System.currentTimeMillis();
        try {
            // Mêmes options que les vraies requêtes : sinon Ollama rechargerait le modèle à la 1re action
            chatModel.call(new Prompt("Bonjour", reglages.options(0, 1)));
            log.info("Modèle chargé dans Ollama en {} ms : le maître du jeu est prêt", System.currentTimeMillis() - debut);
        } catch (Exception e) {
            log.warn("Ollama ne répond pas encore (ollama serve ?) : le modèle sera chargé à la première action. Cause : {}",
                    e.getMessage());
        }
    }
}
