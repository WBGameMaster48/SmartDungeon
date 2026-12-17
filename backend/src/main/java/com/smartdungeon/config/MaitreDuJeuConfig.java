package com.smartdungeon.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.ChatModelSummarizer;
import org.springframework.ai.session.compaction.CompactionWindow;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Les deux clients IA du jeu :
 * <ul>
 *   <li>{@code maitreDuJeuClient} raconte les tours. Il a une session memory par partie
 *       (historique en base PostgreSQL) ; quand la partie devient longue, les vieux tours sont
 *       résumés par l'IA en tâche de fond (compaction), pour que le prompt reste court et rapide.</li>
 *   <li>{@code iaSansMemoire} sert aux appels qui renvoient du JSON (création du survivant,
 *       scénario, analyse d'un tour) : pas d'historique, réponse courte.</li>
 * </ul>
 */
@Configuration
@EnableConfigurationProperties(JeuProperties.class)
public class MaitreDuJeuConfig {

    private static final String PROMPT_RESUME = """
            Tu résumes une partie de jeu de rôle (horreur post-apocalyptique en Normandie) entre un joueur et le maître du jeu.
            Ce résumé remplacera les anciens échanges : le maître du jeu doit pouvoir continuer l'histoire sans incohérence.
            Garde : les lieux visités, les personnages et créatures rencontrés, les objets trouvés ou perdus,
            les blessures, les décisions importantes du joueur, les mystères et menaces encore en cours.
            Écris en français, au passé, en un seul paragraphe de 10 phrases maximum.
            Si un résumé précédent est fourni, intègre-le sans le recopier mot pour mot.
            """;

    @Bean
    public ChatClient maitreDuJeuClient(ChatModel chatModel, SessionService sessionService,
                                        JeuProperties proprietes, ReglagesIA reglages) {
        // Le résumé est fait par le même modèle, en tâche de fond (asyncCompaction) :
        // le joueur n'attend jamais la compaction.
        ChatModelSummarizer resumeur = ChatModelSummarizer.builder(chatModel)
                .systemPrompt(PROMPT_RESUME)
                .shadowPrompt("Résume la partie jusqu'ici.")
                .chatOptions(reglages.options(0.3, 500))
                .build();

        return ChatClient.builder(chatModel)
                .defaultAdvisors(SessionAdvisors.builder(sessionService)
                        .compaction(new TurnCountTrigger(proprietes.memoire().declenchement()),
                                WindowCompactionStrategy.builder()
                                        .window(CompactionWindow.lastTurns(proprietes.memoire().toursGardes()))
                                        .summarizer(resumeur)
                                        .build())
                        .asyncCompaction(true)
                        .build())
                .build();
    }

    @Bean
    public ChatClient iaSansMemoire(ChatModel chatModel) {
        return ChatClient.builder(chatModel).build();
    }

    /** Threads qui jouent les tours en streaming (un par tour en cours). */
    @Bean(destroyMethod = "shutdown")
    public ExecutorService executeurTours() {
        AtomicInteger numero = new AtomicInteger();
        return Executors.newCachedThreadPool(tache -> {
            Thread thread = new Thread(tache, "tour-" + numero.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        });
    }

    /** Base vectorielle en mémoire pour le RAG, remplie au démarrage par LoreService. */
    @Bean
    public SimpleVectorStore loreVectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }
}
