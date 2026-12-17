package com.smartdungeon.service;

import com.smartdungeon.config.JeuProperties;
import com.smartdungeon.config.ReglagesIA;
import com.smartdungeon.dto.JetDto;
import com.smartdungeon.dto.TourDto;
import com.smartdungeon.exception.ErreurJeu;
import com.smartdungeon.ia.AppelIA;
import com.smartdungeon.ia.Prompts;
import com.smartdungeon.ia.ReponsesIA.AnalyseIA;
import com.smartdungeon.ia.ValidationIA;
import com.smartdungeon.model.Arc;
import com.smartdungeon.model.JetDe;
import com.smartdungeon.model.Objectif;
import com.smartdungeon.model.Partie;
import com.smartdungeon.model.Resultat;
import com.smartdungeon.model.Survivant;
import com.smartdungeon.model.Tour;
import com.smartdungeon.model.references.Caracteristique;
import com.smartdungeon.model.references.Etat;
import com.smartdungeon.model.references.StatutPartie;
import com.smartdungeon.repository.PartieRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Un tour de jeu (route 7), en 4 temps :
 * <ol>
 *   <li><b>Java</b> choisit la caractéristique, lance le d20 et décide des conséquences mécaniques
 *       (dégâts, soin, objet trouvé) : c'est le code qui tranche.</li>
 *   <li><b>L'IA</b> raconte le tour en streaming (session memory + RAG), en suivant ces conséquences.</li>
 *   <li><b>L'IA</b> analyse son récit en JSON : objectif atteint ? objet trouvé ? nouveau lieu ? situation, idées.</li>
 *   <li><b>Java</b> vérifie cette analyse (ex. pas d'objectif validé sur un échec) et enregistre le tour.</li>
 * </ol>
 */
@Service
public class TourService {

    private static final Logger log = LoggerFactory.getLogger(TourService.class);

    /** Mots de l'action → caractéristique testée (sinon SANG_FROID : parler, attendre, se calmer...). */
    private static final List<MotsCles> MOTS_CLES = List.of(
            new MotsCles(Caracteristique.AGILITE, "fui|fuy|cour|saut|esquiv|cach|discr|grimp|ramp|glisse|faufil|escalad|plonge|évite|evite"),
            new MotsCles(Caracteristique.FORCE, "forc|pouss|frapp|enfonc|soulev|port|tir|cass|arrach|cogn|défonc|defonc|barricad|bloqu|tabass|lutt|attaqu"),
            new MotsCles(Caracteristique.PERCEPTION, "fouill|observ|écout|ecout|regard|cherch|examin|ramass|inspect|guett|repér|reper|lis |lire|scrut|analys|répar|repar"));

    /** Ce que l'écran reçoit pendant le tour (streaming). Les méthodes ne font rien par défaut. */
    public interface EcouteurTour {
        default void jet(JetDto jet) {
        }

        default void morceau(String texte) {
        }

        EcouteurTour AUCUN = new EcouteurTour() {
        };
    }

    private final PartieRepository partieRepository;
    private final ChatClient maitreDuJeuClient;
    private final AppelIA appelIA;
    private final Prompts prompts;
    private final ReglagesIA reglages;
    private final LoreService loreService;
    private final TransactionTemplate transaction;
    private final double temperatureAnalyse;

    public TourService(PartieRepository partieRepository,
                       @Qualifier("maitreDuJeuClient") ChatClient maitreDuJeuClient,
                       AppelIA appelIA, Prompts prompts, ReglagesIA reglages, LoreService loreService,
                       TransactionTemplate transaction, JeuProperties proprietes) {
        this.partieRepository = partieRepository;
        this.maitreDuJeuClient = maitreDuJeuClient;
        this.appelIA = appelIA;
        this.prompts = prompts;
        this.reglages = reglages;
        this.loreService = loreService;
        this.transaction = transaction;
        this.temperatureAnalyse = proprietes.temperatures().analyse();
    }

    /** Vérifie avant de lancer le streaming (pour renvoyer un vrai 404 / 400 au front). */
    public void verifierJouable(Long joueurId, Long partieId) {
        transaction.executeWithoutResult(statut -> chargerPartieEnCours(joueurId, partieId));
    }

    public TourDto jouer(Long joueurId, Long partieId, String action, EcouteurTour ecouteur) {
        String texte = action.strip();

        // 1. Java : jet de dé et conséquences mécaniques
        Preparation prep = transaction.execute(statut -> preparer(chargerPartieEnCours(joueurId, partieId), texte));
        ecouteur.jet(Convertisseur.jet(prep.jet()));

        // 2. L'IA raconte (streaming)
        long debut = System.currentTimeMillis();
        String narration = raconter(prep, ecouteur);
        log.info("Partie {} tour {} : narration en {} ms", partieId, prep.numero(), System.currentTimeMillis() - debut);

        // 3. L'IA analyse son récit (inutile si le survivant est mort)
        AnalyseIA analyse = prep.mort() ? null : analyser(prep, narration);

        // 4. Java vérifie et enregistre
        return transaction.execute(statut -> enregistrer(joueurId, partieId, prep, narration, analyse));
    }

    // ------------------------------------------------------------------ 1. préparation

    private Partie chargerPartieEnCours(Long joueurId, Long partieId) {
        Partie partie = partieRepository.findByIdAndJoueurId(partieId, joueurId)
                .orElseThrow(() -> ErreurJeu.introuvable("Introuvable : cette partie n'existe pas ou n'est pas à toi."));
        if (!partie.estEnCours()) {
            throw ErreurJeu.invalide("Cette partie est terminée.");
        }
        return partie;
    }

    private Preparation preparer(Partie partie, String texte) {
        ThreadLocalRandom hasard = ThreadLocalRandom.current();
        Survivant s = partie.getSurvivant();

        Caracteristique caracteristique = caracteristiqueDe(texte);
        int de = hasard.nextInt(1, 21);
        int seuil = 10 + hasard.nextInt(5); // 10 à 14
        JetDe jet = new JetDe(caracteristique, de, s.getModificateur(caracteristique), seuil);
        Resultat resultat = jet.getResultat();

        // Dégâts : jamais plus que ce que permet le résultat (règle de l'enum Resultat)
        int degats = switch (resultat) {
            case ECHEC -> hasard.nextInt(1, resultat.degatsMax() + 1);
            case ECHEC_CRITIQUE -> hasard.nextInt(3, resultat.degatsMax() + 1);
            default -> 0;
        };
        boolean critique = resultat == Resultat.REUSSITE_CRITIQUE;
        int soin = critique && partie.getVie() < Partie.PV_MAX ? hasard.nextInt(1, 3) : 0;
        boolean objetPossible = critique || (resultat == Resultat.REUSSITE && hasard.nextInt(100) < 25);

        Arc arc = partie.getArcEnCours();
        Objectif objectif = arc == null ? null : arc.getObjectifEnCours();
        boolean dernierObjectif = arc != null && objectif != null
                && arc.getNombreObjectifsAtteints() == arc.getObjectifs().size() - 1
                && partie.getArcs().stream().noneMatch(a -> a.getOrdre() > arc.getOrdre());

        return new Preparation(partie.getIdSession(), partie.getTour() + 1, texte, jet, degats, soin, objetPossible,
                partie.getVie() - degats <= 0, s.getNom(), s.getHistoire(), partie.getQueteFinale(),
                partie.getLieuActuel(), partie.getVie(), List.copyOf(partie.getInventaire()),
                s.getEtats().stream().map(TourService::libelle).toList(),
                arc == null ? null : arc.getTitre(), objectif == null ? null : objectif.getLibelle(), dernierObjectif,
                situationPrecedente(partie));
    }

    /** La situation décrite à la fin du tour précédent (ou de l'ouverture), pour que le récit enchaîne. */
    private static String situationPrecedente(Partie partie) {
        List<Tour> tours = partie.getTours();
        return tours.isEmpty() ? null : tours.get(tours.size() - 1).getSituation();
    }

    static Caracteristique caracteristiqueDe(String action) {
        for (MotsCles motsCles : MOTS_CLES) {
            if (motsCles.motif().matcher(action).find()) {
                return motsCles.caracteristique();
            }
        }
        return Caracteristique.SANG_FROID;
    }

    // ------------------------------------------------------------------ 2. narration

    private String raconter(Preparation prep, EcouteurTour ecouteur) {
        String systeme = prompts.get("maitre-du-jeu")
                .replace("{{NOM}}", prep.nom())
                .replace("{{HISTOIRE}}", prep.histoire())
                .replace("{{QUETE}}", prep.quete());

        ChatClient.ChatClientRequestSpec requete = maitreDuJeuClient.prompt()
                .system(systeme)
                .user(messageNarration(prep))
                // 0.6 : récit plus cohérent qu'à 0.8 ; 250 tokens = 2 à 4 phrases avec de la marge
                .options(reglages.builder(0.6, 250))
                .advisors(SessionAdvisors.session(prep.idSession()));
        loreService.advisor().ifPresent(lore -> requete.advisors(lore));

        String narration = requete.stream().content()
                .doOnNext(ecouteur::morceau)
                .collect(Collectors.joining())
                .block(Duration.ofMinutes(5));
        return narration == null || narration.isBlank() ? "Le silence retombe, lourd et menaçant." : narration.strip();
    }

    private static String messageNarration(Preparation p) {
        JetDe jet = p.jet();
        Resultat resultat = jet.getResultat();
        // Rappel à chaque tour : un petit modèle perd vite ce qui n'est que dans le prompt système
        StringBuilder m = new StringBuilder()
                .append("Rappel : le survivant s'appelle ").append(p.nom()).append(" (garde toujours ce nom). Il est à « ")
                .append(p.lieu()).append(" ».\n");
        if (p.situationPrecedente() != null && !p.situationPrecedente().isBlank()) {
            m.append("Situation juste avant : ").append(p.situationPrecedente()).append('\n');
        }
        m.append("Tour ").append(p.numero()).append(". Action du joueur : « ").append(p.action()).append(" »\n")
                .append("Jet de ").append(jet.getCaracteristique()).append(" : ").append(resultat.libelle().toUpperCase())
                .append(" (d20 ").append(jet.getDe()).append(signe(jet.getModificateur())).append(" = ").append(jet.getTotal())
                .append(", seuil ").append(jet.getSeuil()).append(").\n")
                .append("Conséquences imposées par le jeu :\n");
        if (p.mort()) {
            m.append("- Ses blessures sont mortelles : raconte la mort du survivant. C'est la fin de la partie.\n");
        } else if (p.degats() > 0) {
            m.append(p.degats() >= 3 ? "- Le survivant est gravement blessé.\n" : "- Le survivant est légèrement blessé.\n");
        }
        if (p.soin() > 0) {
            m.append("- Un moment de répit : le survivant reprend un peu de forces.\n");
        }
        if (p.objetPossible()) {
            m.append("- Il trouve un objet utile et cohérent avec le lieu : nomme-le clairement.\n");
        }
        if (p.degats() == 0 && p.soin() == 0 && !p.objetPossible()) {
            m.append("- Aucune autre conséquence.\n");
        }
        m.append("État avant le tour : lieu « ").append(p.lieu()).append(" », inventaire : ")
                .append(p.inventaire().isEmpty() ? "vide" : String.join(", ", p.inventaire()));
        if (!p.etats().isEmpty()) {
            m.append(", état : ").append(String.join(", ", p.etats()));
        }
        m.append(".\n");
        if (p.objectif() != null && !p.mort()) {
            m.append("Objectif en cours : « ").append(p.objectif()).append(" » (arc « ").append(p.arc()).append(" »).\n");
            if (resultat.estReussi()) {
                m.append("Si l'action sert cet objectif, tu peux raconter qu'il est accompli.");
                if (p.dernierObjectif()) {
                    m.append(" C'est le dernier objectif de la quête : s'il est accompli, raconte une fin victorieuse.");
                }
                m.append('\n');
            } else {
                m.append("Le jet est raté : cet objectif ne peut pas être accompli à ce tour.\n");
            }
        }
        return m.toString();
    }

    // ------------------------------------------------------------------ 3. analyse

    private AnalyseIA analyser(Preparation p, String narration) {
        String message = "État avant le tour :\n"
                + "- Lieu : " + p.lieu() + "\n"
                + "- Inventaire : " + (p.inventaire().isEmpty() ? "vide" : String.join(", ", p.inventaire())) + "\n"
                + "- Objectif en cours : " + (p.objectif() == null ? "aucun" : "« " + p.objectif() + " »") + "\n"
                + "Action du joueur : « " + p.action() + " »\n"
                + "Résultat du jet : " + p.jet().getResultat().libelle() + "\n"
                + "Récit du maître du jeu :\n" + narration + "\n";
        try {
            return appelIA.json("tour-analyse", message, AnalyseIA.class, a -> a, temperatureAnalyse, 300).orElse(null);
        } catch (RuntimeException e) {
            // Le récit est déjà affiché : on enregistre le tour même sans analyse
            log.warn("Analyse du tour impossible : {}", e.getMessage());
            return null;
        }
    }

    // ------------------------------------------------------------------ 4. enregistrement

    private TourDto enregistrer(Long joueurId, Long partieId, Preparation p, String narration, AnalyseIA analyse) {
        Partie partie = chargerPartieEnCours(joueurId, partieId);
        Survivant survivant = partie.getSurvivant();
        JetDe jet = p.jet();
        Resultat resultat = jet.getResultat();

        partie.perdreVie(p.degats());
        if (resultat == Resultat.ECHEC_CRITIQUE) {
            survivant.ajouterEtat(Etat.BLESSE);
        }
        if (p.soin() > 0) {
            partie.soigner(p.soin());
            survivant.retirerEtat(Etat.BLESSE);
        }

        if (analyse != null && partie.estEnCours()) {
            // Java arbitre : l'IA ne peut valider un objectif que sur un jet réussi
            if (analyse.objectifAtteint() && resultat.estReussi() && p.objectif() != null) {
                partie.avancerArc();
            }
            String objetTrouve = ValidationIA.texte(analyse.objetTrouve(), 40);
            if (p.objetPossible() && objetTrouve != null) {
                partie.ajouterObjet(objetTrouve);
            }
            String objetPerdu = ValidationIA.texte(analyse.objetPerdu(), 40);
            if (!resultat.estReussi() && objetPerdu != null) {
                partie.retirerObjet(objetPerdu); // ignoré si l'objet n'est pas dans l'inventaire
            }
            String lieu = ValidationIA.texte(analyse.lieuActuel(), 60);
            if (lieu != null) {
                partie.changerLieu(lieu);
            }
        }

        String situation;
        List<String> choix;
        if (partie.getStatut() == StatutPartie.MORT) {
            situation = survivant.getNom() + " n'a pas survécu.";
            choix = List.of();
        } else if (partie.getStatut() == StatutPartie.VICTOIRE) {
            situation = "Quête accomplie.";
            choix = List.of();
        } else {
            String proposee = analyse == null ? null : ValidationIA.texte(analyse.situation(), 400);
            situation = proposee != null ? proposee : "Que fais-tu ?";
            choix = analyse == null ? List.of() : ValidationIA.liste(analyse.choix(), 3, 60);
        }

        partie.ajouterTour(new Tour(p.numero(), situation, p.action(), jet, narration));
        partie.proposerChoix(choix);

        return new TourDto(p.numero(), p.action(), narration, situation, Convertisseur.jet(jet),
                Convertisseur.survivant(partie), Convertisseur.arcs(partie), partie.getStatut(), choix,
                partie.getLieuActuel());
    }

    private static String libelle(Etat etat) {
        return switch (etat) {
            case BLESSE -> "blessé";
            case AFFAME -> "affamé";
            case INFECTE -> "infecté";
            case EPUISE -> "épuisé";
        };
    }

    private static String signe(int n) {
        return n >= 0 ? " + " + n : " - " + (-n);
    }

    private record MotsCles(Caracteristique caracteristique, Pattern motif) {
        MotsCles(Caracteristique caracteristique, String motif) {
            this(caracteristique, Pattern.compile(motif, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        }
    }

    /** Tout ce qui est décidé avant d'appeler l'IA (copie : pas d'entité hors transaction). */
    private record Preparation(String idSession, int numero, String action, JetDe jet, int degats, int soin,
                               boolean objetPossible, boolean mort, String nom, String histoire, String quete,
                               String lieu, int vie, List<String> inventaire, List<String> etats,
                               String arc, String objectif, boolean dernierObjectif, String situationPrecedente) {
    }
}
