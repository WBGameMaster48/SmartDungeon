package com.smartdungeon.model;

import com.smartdungeon.model.references.Caracteristique;
import com.smartdungeon.model.references.StatutArc;
import com.smartdungeon.model.references.StatutPartie;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Règles de jeu portées par Partie, JetDe et Resultat. */
class PartieTest {

    private Partie nouvellePartie() {
        Survivant survivant = new Survivant("Léa", "Infirmière", Map.of(
                Caracteristique.FORCE, 1, Caracteristique.AGILITE, 2,
                Caracteristique.PERCEPTION, 3, Caracteristique.SANG_FROID, 0));
        Partie partie = new Partie(survivant, "Rouen", "Retrouver Hugo", List.of("Lampe", "Bandages"));
        Arc arc1 = new Arc(1, "Le toit", "Surprise 1", StatutArc.EN_COURS);
        arc1.ajouterObjectif(new Objectif(1, "Monter"));
        arc1.ajouterObjectif(new Objectif(2, "Réparer"));
        Arc arc2 = new Arc(2, "Le pont", "Surprise 2", StatutArc.VERROUILLE);
        arc2.ajouterObjectif(new Objectif(1, "Traverser"));
        partie.ajouterArc(arc1);
        partie.ajouterArc(arc2);
        return partie;
    }

    @Test
    void lesPointsDeVieRestentEntreZeroEtLeMaximum() {
        Partie partie = nouvellePartie();
        partie.soigner(5);
        assertEquals(Partie.PV_MAX, partie.getVie());
        partie.perdreVie(3);
        assertEquals(Partie.PV_MAX - 3, partie.getVie());
        assertTrue(partie.estEnCours());
    }

    @Test
    void aZeroPointDeVieLeSurvivantEstMort() {
        Partie partie = nouvellePartie();
        partie.perdreVie(50);
        assertEquals(0, partie.getVie());
        assertEquals(StatutPartie.MORT, partie.getStatut());
        partie.soigner(2);
        assertEquals(0, partie.getVie(), "on ne soigne pas un mort");
    }

    @Test
    void finirUnArcDebloqueLeSuivantPuisLaVictoire() {
        Partie partie = nouvellePartie();
        assertEquals("Monter", partie.avancerArc().getLibelle());
        assertEquals("Réparer", partie.avancerArc().getLibelle());
        assertEquals(StatutArc.TERMINE, partie.getArcs().get(0).getStatut());
        assertEquals(StatutArc.EN_COURS, partie.getArcs().get(1).getStatut());
        assertTrue(partie.estEnCours());

        partie.avancerArc();
        assertEquals(StatutPartie.VICTOIRE, partie.getStatut());
        assertNull(partie.avancerArc(), "plus rien à valider");
    }

    @Test
    void retirerUnObjetNeRetireQuUnExemplaire() {
        Partie partie = nouvellePartie();
        partie.ajouterObjet("Bandages");
        assertTrue(partie.retirerObjet("bandages"));
        assertEquals(List.of("Lampe", "Bandages"), partie.getInventaire());
        assertFalse(partie.retirerObjet("Fusil"));
    }

    @Test
    void lesCritiquesDependentDuDeEtLeRestDuSeuil() {
        assertEquals(Resultat.ECHEC_CRITIQUE, new JetDe(Caracteristique.FORCE, 1, 3, 2).getResultat());
        assertEquals(Resultat.REUSSITE_CRITIQUE, new JetDe(Caracteristique.FORCE, 20, -1, 25).getResultat());
        assertEquals(Resultat.REUSSITE, new JetDe(Caracteristique.FORCE, 10, 2, 12).getResultat());
        assertEquals(Resultat.ECHEC, new JetDe(Caracteristique.FORCE, 10, 1, 12).getResultat());
    }
}
