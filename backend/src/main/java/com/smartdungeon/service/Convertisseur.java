package com.smartdungeon.service;

import com.smartdungeon.dto.ArcDto;
import com.smartdungeon.dto.ArcResumeDto;
import com.smartdungeon.dto.JetDto;
import com.smartdungeon.dto.ObjectifDto;
import com.smartdungeon.dto.ObjetDto;
import com.smartdungeon.dto.PartieDto;
import com.smartdungeon.dto.PartieResumeDto;
import com.smartdungeon.dto.SurvivantDto;
import com.smartdungeon.dto.TourHistoriqueDto;
import com.smartdungeon.model.Arc;
import com.smartdungeon.model.JetDe;
import com.smartdungeon.model.Partie;
import com.smartdungeon.model.Survivant;
import com.smartdungeon.model.Tour;
import com.smartdungeon.model.references.Caracteristique;
import com.smartdungeon.model.references.StatutArc;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Transforme les entités en DTO du contrat d'API (à appeler dans une transaction :
 * les listes des entités sont chargées à la demande).
 */
public final class Convertisseur {

    private Convertisseur() {
    }

    public static PartieDto partie(Partie partie, List<String> choix) {
        return new PartieDto(partie.getId(), partie.getStatut(), partie.getLieuActuel(), partie.getTour(),
                partie.getQueteFinale(), survivant(partie), arcs(partie),
                partie.getTours().stream().map(Convertisseur::tour).toList(), List.copyOf(choix));
    }

    public static PartieResumeDto resume(Partie partie) {
        // Arc en cours, ou le dernier arc terminé pour une partie finie
        Arc arc = partie.getArcEnCours();
        if (arc == null) {
            arc = partie.getArcs().stream()
                    .filter(a -> a.getStatut() == StatutArc.TERMINE)
                    .max(Comparator.comparingInt(Arc::getOrdre))
                    .orElse(null);
        }
        ArcResumeDto arcResume = arc == null ? null : new ArcResumeDto(arc.getOrdre(), arc.getTitre(),
                (int) arc.getNombreObjectifsAtteints(), arc.getObjectifs().size());
        Tour dernier = partie.getDernierTour();
        return new PartieResumeDto(partie.getId(), partie.getSurvivant().getNom(), partie.getLieuActuel(),
                partie.getTour(), partie.getStatut(), partie.getVie(), Partie.PV_MAX, arcResume,
                dernier == null ? null : dernier.getNarration(), partie.getDateDerniereAction());
    }

    public static SurvivantDto survivant(Partie partie) {
        Survivant s = partie.getSurvivant();
        // Copie : les collections JPA ne sont plus lisibles une fois la transaction finie
        Map<Caracteristique, Integer> caracteristiques = new EnumMap<>(Caracteristique.class);
        caracteristiques.putAll(s.getCaracteristiques());
        return new SurvivantDto(s.getNom(), s.getHistoire(), partie.getVie(), Partie.PV_MAX,
                caracteristiques, new ArrayList<>(s.getEtats()), inventaire(partie.getInventaire()));
    }

    public static List<ArcDto> arcs(Partie partie) {
        return partie.getArcs().stream().map(Convertisseur::arc).toList();
    }

    public static ArcDto arc(Arc arc) {
        boolean termine = arc.getStatut() == StatutArc.TERMINE;
        return new ArcDto(arc.getOrdre(), arc.getTitre(), arc.getStatut(),
                termine ? arc.getRetournement() : null, // secret tant que l'arc n'est pas fini
                arc.getObjectifs().stream()
                        .map(o -> new ObjectifDto(o.getOrdre(), o.getLibelle(), o.isAtteint()))
                        .toList());
    }

    public static TourHistoriqueDto tour(Tour tour) {
        return new TourHistoriqueDto(tour.getNumero(), tour.getActionJoueur(), jet(tour.getJet()),
                tour.getNarration(), tour.getSituation());
    }

    public static JetDto jet(JetDe jet) {
        if (jet == null || jet.getDe() == null) {
            return null;
        }
        return new JetDto(jet.getCaracteristique(), jet.getDe(), jet.getModificateur(), jet.getSeuil(),
                jet.getTotal(), jet.estReussi(), jet.getResultat());
    }

    /** Les objets en double sont regroupés : ["Bandages", "Bandages"] → Bandages ×2. */
    public static List<ObjetDto> inventaire(List<String> objets) {
        Map<String, Integer> quantites = new LinkedHashMap<>();
        objets.forEach(o -> quantites.merge(o, 1, Integer::sum));
        return quantites.entrySet().stream()
                .map(e -> new ObjetDto(e.getKey(), null, e.getValue()))
                .toList();
    }
}
