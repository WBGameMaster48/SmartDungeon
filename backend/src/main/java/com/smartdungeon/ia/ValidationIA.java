package com.smartdungeon.ia;

import com.smartdungeon.dto.QuestionCreation;
import com.smartdungeon.dto.QuestionsCreation;
import com.smartdungeon.dto.SurvivantGenere;
import com.smartdungeon.ia.ReponsesIA.ArcIA;
import com.smartdungeon.ia.ReponsesIA.QuestionsIA;
import com.smartdungeon.ia.ReponsesIA.ScenarioIA;
import com.smartdungeon.ia.ReponsesIA.SurvivantIA;
import com.smartdungeon.model.references.Caracteristique;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * "Java arbitre" : vérifie et nettoie ce que renvoie l'IA. Chaque méthode renvoie null
 * si la réponse est inutilisable (AppelIA fait alors un nouvel essai).
 */
public final class ValidationIA {

    private static final Set<String> REPERES = Set.of("METIER", "BUT", "FORCE_FAIBLESSE", "EQUIPEMENT");

    private ValidationIA() {
    }

    /** Texte nettoyé et coupé à max caractères, ou null s'il est vide. */
    public static String texte(String brut, int max) {
        if (brut == null || brut.isBlank()) {
            return null;
        }
        String propre = brut.strip().replaceAll("\\s+", " ");
        return propre.length() <= max ? propre : propre.substring(0, max).strip();
    }

    /** Liste de textes courts non vides, au plus max éléments. */
    public static List<String> liste(List<String> brute, int max, int longueurMax) {
        if (brute == null) {
            return List.of();
        }
        return brute.stream()
                .map(t -> texte(t, longueurMax))
                .filter(Objects::nonNull)
                .distinct()
                .limit(max)
                .toList();
    }

    public static SurvivantGenere survivant(SurvivantIA ia) {
        if (ia == null || ia.caracteristiques() == null) {
            return null;
        }
        Map<Caracteristique, Integer> caracteristiques = new EnumMap<>(Caracteristique.class);
        caracteristiques.put(Caracteristique.FORCE, ia.caracteristiques().force());
        caracteristiques.put(Caracteristique.AGILITE, ia.caracteristiques().agilite());
        caracteristiques.put(Caracteristique.PERCEPTION, ia.caracteristiques().perception());
        caracteristiques.put(Caracteristique.SANG_FROID, ia.caracteristiques().sangFroid());
        completerValeurManquante(caracteristiques);

        Map<Caracteristique, String> justifications = new EnumMap<>(Caracteristique.class);
        if (ia.justifications() != null) {
            ajouterSiPresent(justifications, Caracteristique.FORCE, ia.justifications().force());
            ajouterSiPresent(justifications, Caracteristique.AGILITE, ia.justifications().agilite());
            ajouterSiPresent(justifications, Caracteristique.PERCEPTION, ia.justifications().perception());
            ajouterSiPresent(justifications, Caracteristique.SANG_FROID, ia.justifications().sangFroid());
        }
        return survivant(new SurvivantGenere(texte(ia.metier(), 40), caracteristiques, justifications,
                ia.inventaire(), ia.queteFinale()));
    }

    /**
     * Si une seule caractéristique manque et que les 3 autres sont correctes,
     * elle reçoit la valeur restante parmi 3, 2, 1 et 0 (évite un nouvel appel à l'IA).
     */
    static void completerValeurManquante(Map<Caracteristique, Integer> caracteristiques) {
        List<Caracteristique> manquantes = new ArrayList<>();
        Set<Integer> restantes = new HashSet<>(Set.of(0, 1, 2, 3));
        for (Caracteristique c : Caracteristique.values()) {
            Integer valeur = caracteristiques.get(c);
            if (valeur == null) {
                manquantes.add(c);
            } else if (!restantes.remove(valeur)) {
                return; // valeur hors de 0..3 ou en double : la validation la rejettera
            }
        }
        if (manquantes.size() == 1 && restantes.size() == 1) {
            caracteristiques.put(manquantes.get(0), restantes.iterator().next());
        }
    }

    /**
     * Règles du survivant : les 4 caractéristiques valent 3, 2, 1 et 0 (une fois chacune),
     * 3 objets dans l'inventaire, une quête finale.
     */
    public static SurvivantGenere survivant(SurvivantGenere s) {
        if (s == null || s.caracteristiques() == null) {
            return null;
        }
        List<Integer> valeurs = new ArrayList<>();
        for (Caracteristique c : Caracteristique.values()) {
            valeurs.add(s.caracteristiques().get(c));
        }
        if (valeurs.contains(null) || !new HashSet<>(valeurs).equals(Set.of(0, 1, 2, 3))) {
            return null;
        }
        List<String> inventaire = liste(s.inventaire(), 3, 40);
        String quete = texte(s.queteFinale(), 300);
        if (inventaire.size() < 3 || quete == null) {
            return null;
        }
        Map<Caracteristique, String> justifications = new EnumMap<>(Caracteristique.class);
        if (s.justifications() != null) {
            s.justifications().forEach((c, t) -> ajouterSiPresent(justifications, c, t));
        }
        return new SurvivantGenere(texte(s.metier(), 40), new EnumMap<>(s.caracteristiques()),
                justifications, inventaire, quete);
    }

    public static QuestionsCreation questions(QuestionsIA ia) {
        if (ia == null) {
            return null;
        }
        List<QuestionCreation> questions = new ArrayList<>();
        Set<String> dejaPosees = new HashSet<>();
        if (ia.questions() != null) {
            for (QuestionCreation q : ia.questions()) {
                String id = q.id() == null ? "" : q.id().strip().toUpperCase();
                String question = texte(q.question(), 150);
                List<String> suggestions = liste(q.suggestions(), 3, 80);
                if (REPERES.contains(id) && question != null && suggestions.size() >= 2 && dejaPosees.add(id)) {
                    questions.add(new QuestionCreation(id, question, suggestions));
                }
            }
        }
        List<QuestionCreation> retenues = questions.stream().limit(3).toList();
        return new QuestionsCreation(retenues.isEmpty(), retenues);
    }

    /** Au moins un arc avec au moins un objectif, un lieu, une narration et une situation. */
    public static ScenarioIA scenario(ScenarioIA ia) {
        if (ia == null || ia.arcs() == null) {
            return null;
        }
        List<ArcIA> arcs = new ArrayList<>();
        for (ArcIA arc : ia.arcs()) {
            String titre = texte(arc.titre(), 80);
            List<String> objectifs = liste(arc.objectifs(), 3, 120);
            if (titre != null && !objectifs.isEmpty()) {
                arcs.add(new ArcIA(titre, objectifs, texte(arc.retournement(), 600)));
            }
            if (arcs.size() == 3) {
                break;
            }
        }
        String lieu = texte(ia.lieuDepart(), 80);
        String narration = texte(ia.narration(), 1500);
        String situation = texte(ia.situation(), 400);
        if (arcs.isEmpty() || lieu == null || narration == null || situation == null) {
            return null;
        }
        return new ScenarioIA(lieu, arcs, narration, situation, liste(ia.choix(), 3, 60));
    }

    private static void ajouterSiPresent(Map<Caracteristique, String> map, Caracteristique c, String texte) {
        String propre = texte(texte, 60);
        if (c != null && propre != null) {
            map.put(c, propre);
        }
    }
}
