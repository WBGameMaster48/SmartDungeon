package com.smartdungeon.service;

import com.smartdungeon.config.JeuProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * RAG sur le lore du jeu (resources/lore/*.md).
 * <p>
 * Au démarrage, chaque fichier est découpé en passages (un par titre "## "), puis chaque passage
 * est transformé en vecteur par Ollama (modèle d'embedding) et rangé dans une base vectorielle.
 * À chaque action, les passages les plus proches de l'action sont ajoutés au prompt.
 * <p>
 * Le RAG n'est jamais bloquant : si Ollama ou le modèle d'embedding manque, le jeu tourne sans,
 * et l'indexation est retentée au plus une fois par minute.
 */
@Service
public class LoreService {

    private static final Logger log = LoggerFactory.getLogger(LoreService.class);

    private static final long DELAI_NOUVEL_ESSAI_MS = 60_000;

    private final SimpleVectorStore vectorStore;
    private final ResourcePatternResolver ressources;
    private final JeuProperties.Rag reglages;
    private final Advisor advisor;

    private final AtomicBoolean enCours = new AtomicBoolean(false);
    private volatile boolean pret = false;
    private volatile long dernierEssai = 0;
    private volatile int nombrePassages = 0;
    private volatile String etat;

    public LoreService(SimpleVectorStore loreVectorStore, ResourcePatternResolver ressources, JeuProperties proprietes) {
        this.vectorStore = loreVectorStore;
        this.ressources = ressources;
        this.reglages = proprietes.rag();
        this.etat = reglages.actif() ? "en attente" : "désactivé";
        this.advisor = new LoreAdvisor(loreVectorStore, reglages.nombrePassages(), reglages.seuilSimilarite());
    }

    /** Lance l'indexation en tâche de fond : le backend démarre sans attendre Ollama. */
    @EventListener(ApplicationReadyEvent.class)
    public void auDemarrage() {
        lancerIndexation();
    }

    /** L'advisor RAG, seulement quand le lore est indexé. */
    public Optional<Advisor> advisor() {
        if (!pret) {
            lancerIndexation(); // Ollama a peut-être été lancé depuis
            return Optional.empty();
        }
        return Optional.of(advisor);
    }

    public String getEtat() {
        return etat;
    }

    public int getNombrePassages() {
        return nombrePassages;
    }

    // ------------------------------------------------------------------

    private void lancerIndexation() {
        if (!reglages.actif() || pret || System.currentTimeMillis() - dernierEssai < DELAI_NOUVEL_ESSAI_MS) {
            return;
        }
        if (!enCours.compareAndSet(false, true)) {
            return;
        }
        dernierEssai = System.currentTimeMillis();
        Thread tache = new Thread(this::indexer, "indexation-lore");
        tache.setDaemon(true);
        tache.start();
    }

    private void indexer() {
        try {
            List<Document> passages = lirePassages();
            if (passages.isEmpty()) {
                etat = "aucun fichier dans resources/lore";
                return;
            }
            long debut = System.currentTimeMillis();
            vectorStore.add(passages); // appelle Ollama pour calculer les vecteurs
            nombrePassages = passages.size();
            pret = true;
            etat = "actif";
            log.info("RAG prêt : {} passages du lore indexés en {} ms",
                    passages.size(), System.currentTimeMillis() - debut);
        } catch (Exception e) {
            etat = "indisponible (" + e.getClass().getSimpleName() + ")";
            log.warn("RAG indisponible, le jeu continue sans. Ollama est-il lancé ? "
                    + "Le modèle d'embedding est-il installé (ollama pull nomic-embed-text) ? Cause : {}", e.getMessage());
        } finally {
            enCours.set(false);
        }
    }

    /** Un passage par section "## " ; le titre du fichier ("# ") est rappelé dans chaque passage. */
    private List<Document> lirePassages() throws IOException {
        List<Document> passages = new ArrayList<>();
        for (Resource fichier : ressources.getResources("classpath:lore/*.md")) {
            String nomFichier = fichier.getFilename();
            String titreFichier = "";
            String titreSection = null;
            StringBuilder contenu = new StringBuilder();
            for (String ligne : fichier.getContentAsString(StandardCharsets.UTF_8).split("\\R")) {
                if (ligne.startsWith("# ")) {
                    titreFichier = ligne.substring(2).strip();
                } else if (ligne.startsWith("## ")) {
                    ajouterPassage(passages, nomFichier, titreFichier, titreSection, contenu);
                    titreSection = ligne.substring(3).strip();
                    contenu.setLength(0);
                } else {
                    contenu.append(ligne).append('\n');
                }
            }
            ajouterPassage(passages, nomFichier, titreFichier, titreSection, contenu);
        }
        return passages;
    }

    private static void ajouterPassage(List<Document> passages, String fichier, String titreFichier,
                                       String titreSection, StringBuilder contenu) {
        String texte = contenu.toString().strip();
        if (texte.isEmpty()) {
            return;
        }
        String titre = titreSection == null ? titreFichier : titreFichier + " — " + titreSection;
        passages.add(Document.builder()
                .text(titre + "\n" + texte)
                .metadata("fichier", fichier)
                .metadata("titre", titre)
                .build());
    }
}
