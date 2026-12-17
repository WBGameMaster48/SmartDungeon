package com.smartdungeon.service;

import com.smartdungeon.config.JeuProperties;
import com.smartdungeon.dto.CreationDto;
import com.smartdungeon.dto.PartieDto;
import com.smartdungeon.dto.QuestionsCreation;
import com.smartdungeon.dto.ReponseCreation;
import com.smartdungeon.dto.SurvivantAleatoire;
import com.smartdungeon.dto.SurvivantGenere;
import com.smartdungeon.exception.ErreurJeu;
import com.smartdungeon.ia.AppelIA;
import com.smartdungeon.ia.ReponsesIA.AleatoireIA;
import com.smartdungeon.ia.ReponsesIA.ArcIA;
import com.smartdungeon.ia.ReponsesIA.QuestionsIA;
import com.smartdungeon.ia.ReponsesIA.ScenarioIA;
import com.smartdungeon.ia.ReponsesIA.SurvivantIA;
import com.smartdungeon.ia.ValidationIA;
import com.smartdungeon.model.Arc;
import com.smartdungeon.model.Joueur;
import com.smartdungeon.model.Objectif;
import com.smartdungeon.model.Partie;
import com.smartdungeon.model.Survivant;
import com.smartdungeon.model.Tour;
import com.smartdungeon.model.references.Caracteristique;
import com.smartdungeon.model.references.StatutArc;
import com.smartdungeon.repository.JoueurRepository;
import com.smartdungeon.repository.PartieRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.session.CreateSessionRequest;
import org.springframework.ai.session.SessionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Création guidée du survivant (routes 4, 5, 9, 10) : l'IA pose des questions, propose un survivant,
 * puis prépare le scénario de la partie (lieu de départ, 3 arcs, tour 0).
 */
@Service
public class CreationService {

    private static final Logger log = LoggerFactory.getLogger(CreationService.class);

    private static final String LETTRES = "ABCDEFGHIJKLMNOPRSTVYZ";
    private static final List<String> VILLES = List.of("Caen", "Rouen", "Bayeux", "Lisieux", "Falaise", "Cherbourg",
            "Évreux", "Honfleur", "Granville", "Dieppe", "Alençon", "Saint-Lô");

    private final AppelIA appelIA;
    private final JeuProperties.Temperatures temperatures;
    private final JoueurRepository joueurRepository;
    private final PartieRepository partieRepository;
    private final SessionService sessionService;
    private final TransactionTemplate transaction;

    public CreationService(AppelIA appelIA, JeuProperties proprietes, JoueurRepository joueurRepository,
                           PartieRepository partieRepository, SessionService sessionService,
                           TransactionTemplate transaction) {
        this.appelIA = appelIA;
        this.temperatures = proprietes.temperatures();
        this.joueurRepository = joueurRepository;
        this.partieRepository = partieRepository;
        this.sessionService = sessionService;
        this.transaction = transaction;
    }

    /** Route 9 : le MJ pose 0 à 3 questions sur ce qui manque à l'histoire. */
    public QuestionsCreation questions(CreationDto dto) {
        return appelIA.json("creation-questions", message(dto), QuestionsIA.class, ValidationIA::questions,
                        temperatures.questions(), 500)
                // L'IA n'a pas répondu correctement : on passe directement à l'aperçu
                .orElse(new QuestionsCreation(true, List.of()));
    }

    /** Route 4 : le survivant déduit de l'histoire, sans rien sauvegarder. */
    public SurvivantGenere apercu(CreationDto dto) {
        return appelIA.json("creation-survivant", message(dto), SurvivantIA.class, ValidationIA::survivant,
                        temperatures.apercu(), 400)
                .orElseGet(() -> survivantDeSecours(dto));
    }

    /** Route 10 : un survivant complet inventé par le MJ. */
    public SurvivantAleatoire aleatoire() {
        ThreadLocalRandom hasard = ThreadLocalRandom.current();
        // Un petit tirage dans le message : sinon le modèle invente souvent le même personnage
        String message = "Invente un nouveau survivant. Pour varier : son prénom commence par « "
                + LETTRES.charAt(hasard.nextInt(LETTRES.length())) + " » et il vient de "
                + VILLES.get(hasard.nextInt(VILLES.size())) + ".";
        return appelIA.json("creation-aleatoire", message, AleatoireIA.class, CreationService::validerAleatoire,
                        temperatures.aleatoire(), 700)
                .orElseGet(CreationService::aleatoireDeSecours);
    }

    /** Route 5 : crée la partie avec le survivant validé dans l'aperçu, et son scénario. */
    public PartieDto creer(Long joueurId, CreationDto dto) {
        SurvivantGenere survivant = ValidationIA.survivant(dto.survivant());
        if (survivant == null) {
            survivant = apercu(dto); // le front n'a pas envoyé d'aperçu valide
        }
        ScenarioIA scenario = appelIA.json("creation-scenario", messageScenario(dto, survivant), ScenarioIA.class,
                        ValidationIA::scenario, temperatures.scenario(), 700) // un scénario fait ~430 tokens : 700 laisse de la marge sans couper le JSON
                .orElseGet(() -> scenarioDeSecours(dto.nom()));

        SurvivantGenere s = survivant;
        PartieDto partie = transaction.execute(statut -> enregistrer(joueurId, dto, s, scenario));

        // La conversation avec le MJ commence par l'ouverture de la partie (jamais résumée ensuite)
        String idSession = "partie-" + partie.id();
        try {
            sessionService.create(CreateSessionRequest.builder().id(idSession).build());
            sessionService.appendMessage(idSession,
                    new AssistantMessage(scenario.narration() + "\n\n" + scenario.situation()));
        } catch (RuntimeException e) {
            log.warn("Session de la partie {} non initialisée : {}", partie.id(), e.getMessage());
        }
        return partie;
    }

    // ------------------------------------------------------------------ enregistrement

    private PartieDto enregistrer(Long joueurId, CreationDto dto, SurvivantGenere genere, ScenarioIA scenario) {
        Joueur joueur = joueurRepository.findById(joueurId)
                .orElseThrow(() -> ErreurJeu.nonAutorise("Ton compte n'existe plus, reconnecte-toi."));

        Survivant survivant = new Survivant(dto.nom().strip(), dto.histoire().strip(), genere.caracteristiques());
        Partie partie = new Partie(survivant, scenario.lieuDepart(), genere.queteFinale(), genere.inventaire());

        List<ArcIA> arcs = scenario.arcs();
        for (int i = 0; i < arcs.size(); i++) {
            ArcIA arcIA = arcs.get(i);
            String retournement = arcIA.retournement() != null ? arcIA.retournement() : "Rien n'est plus comme avant.";
            Arc arc = new Arc(i + 1, arcIA.titre(), retournement, i == 0 ? StatutArc.EN_COURS : StatutArc.VERROUILLE);
            for (int j = 0; j < arcIA.objectifs().size(); j++) {
                arc.ajouterObjectif(new Objectif(j + 1, arcIA.objectifs().get(j)));
            }
            partie.ajouterArc(arc);
        }
        partie.ajouterTour(new Tour(0, scenario.situation(), null, null, scenario.narration()));
        partie.proposerChoix(scenario.choix());
        joueur.ajouterPartie(partie);
        partieRepository.save(partie);
        return Convertisseur.partie(partie, partie.getChoix());
    }

    // ------------------------------------------------------------------ messages envoyés à l'IA

    private static String message(CreationDto dto) {
        StringBuilder message = new StringBuilder()
                .append("Nom : ").append(dto.nom().strip()).append('\n')
                .append("Histoire : ").append(dto.histoire().strip()).append('\n');
        List<ReponseCreation> reponses = dto.reponses() == null ? List.of() : dto.reponses();
        if (!reponses.isEmpty()) {
            message.append("Réponses du joueur à tes questions :\n");
            for (ReponseCreation r : reponses) {
                if (r != null && r.reponse() != null && !r.reponse().isBlank()) {
                    message.append("- ").append(r.question()).append(" → ").append(r.reponse().strip()).append('\n');
                }
            }
        }
        return message.toString();
    }

    private static String messageScenario(CreationDto dto, SurvivantGenere s) {
        return message(dto)
                + "Métier : " + (s.metier() == null ? "inconnu" : s.metier()) + '\n'
                + "Inventaire : " + String.join(", ", s.inventaire()) + '\n'
                + "Quête finale : " + s.queteFinale() + '\n';
    }

    private static SurvivantAleatoire validerAleatoire(AleatoireIA ia) {
        String nom = ValidationIA.texte(ia.nom(), 60);
        String histoire = ValidationIA.texte(ia.histoire(), 1000);
        SurvivantGenere survivant = ValidationIA.survivant(ia.survivant());
        return nom == null || histoire == null || survivant == null ? null
                : new SurvivantAleatoire(nom, histoire, survivant);
    }

    // ------------------------------------------------------------------ valeurs de secours

    /** Si l'IA échoue deux fois : un survivant simple, mais valide. */
    private static SurvivantGenere survivantDeSecours(CreationDto dto) {
        Map<Caracteristique, Integer> caracteristiques = new EnumMap<>(Caracteristique.class);
        caracteristiques.put(Caracteristique.PERCEPTION, 3);
        caracteristiques.put(Caracteristique.SANG_FROID, 2);
        caracteristiques.put(Caracteristique.AGILITE, 1);
        caracteristiques.put(Caracteristique.FORCE, 0);
        String but = dto.reponses() == null ? null : dto.reponses().stream()
                .filter(r -> r != null && r.question() != null && r.question().toLowerCase().contains("cherch"))
                .map(ReponseCreation::reponse)
                .filter(r -> r != null && !r.isBlank())
                .findFirst().orElse(null);
        String quete = but != null ? ValidationIA.texte(but, 300) : "Rejoindre la zone de quarantaine de Caen avant l'hiver.";
        return new SurvivantGenere(null, caracteristiques, Map.of(),
                List.of("Lampe torche", "Bandages", "Couteau suisse"), quete);
    }

    private static SurvivantAleatoire aleatoireDeSecours() {
        Map<Caracteristique, Integer> c = new EnumMap<>(Caracteristique.class);
        c.put(Caracteristique.FORCE, 1);
        c.put(Caracteristique.AGILITE, 0);
        c.put(Caracteristique.PERCEPTION, 3);
        c.put(Caracteristique.SANG_FROID, 2);
        return new SurvivantAleatoire("Martine Lefort",
                "Garde forestière depuis trente ans dans la forêt de Cerisy. J'ai vu les animaux fuir trois jours "
                        + "avant tout le monde. Je ne cours plus aussi vite qu'avant, mais je repère une trace dans la boue "
                        + "à vingt mètres. Mon radio-émetteur capte encore un signal, venu de la côte.",
                new SurvivantGenere("Garde forestière", c,
                        Map.of(Caracteristique.FORCE, "solide pour son âge", Caracteristique.AGILITE, "genoux fatigués",
                                Caracteristique.PERCEPTION, "pisteuse hors pair", Caracteristique.SANG_FROID, "trente ans de forêt"),
                        List.of("Radio-émetteur", "Jumelles", "Couteau de chasse"),
                        "Trouver l'origine du signal radio qui émet depuis la côte."));
    }

    private static ScenarioIA scenarioDeSecours(String nom) {
        return new ScenarioIA("Gare de Lisieux",
                List.of(new ArcIA("Le premier abri",
                                List.of("Trouver un abri pour la nuit", "Réunir des provisions", "Capter un signal"),
                                "L'abri n'était pas vide : quelqu'un y vivait encore il y a quelques heures."),
                        new ArcIA("La route", List.of("Trouver un véhicule", "Quitter la ville"),
                                "La route est surveillée : les pillards attendaient quelqu'un comme toi."),
                        new ArcIA("Le dernier signal", List.of("Atteindre l'émetteur", "Accomplir ta quête"),
                                "Le signal n'a jamais été un appel à l'aide.")),
                "La nuit tombe sur la gare de Lisieux et la pluie acide ronge déjà les wagons abandonnés. "
                        + nom.strip() + ", tu n'as plus que ce que tu portes sur toi, et une certitude : ici, il ne faut pas rester.",
                "Des grattements résonnent derrière le rideau de fer du guichet, sur ta gauche. Que fais-tu ?",
                List.of("Fouiller les environs", "Écouter à la porte", "Chercher une sortie"));
    }
}
