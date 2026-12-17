package com.smartdungeon.model;

import com.smartdungeon.model.references.StatutArc;
import com.smartdungeon.model.references.StatutPartie;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Une partie : le survivant, ses points de vie, son inventaire, les arcs du scénario et les tours joués.
 * Les règles qui modifient la partie sont ici : c'est Java qui arbitre, l'IA ne fait que raconter.
 */
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Partie {

    /** Points de vie de départ (et maximum). */
    public static final int PV_MAX = 10;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int vie = PV_MAX;

    @Column(name = "numero_tour")
    private int tour = 0;

    @ElementCollection
    @CollectionTable(name = "partie_inventaire", joinColumns = @JoinColumn(name = "partie_id"))
    @OrderColumn(name = "position")
    @Column(name = "objet")
    private List<String> inventaire = new ArrayList<>();

    private String lieuActuel;

    /** Idées d'actions proposées par le MJ pour le prochain tour. */
    @ElementCollection
    @CollectionTable(name = "partie_choix", joinColumns = @JoinColumn(name = "partie_id"))
    @OrderColumn(name = "position")
    @Column(name = "choix")
    private List<String> choix = new ArrayList<>();

    @Column(length = 1000)
    private String queteFinale;

    @Enumerated(EnumType.STRING)
    private StatutPartie statut = StatutPartie.EN_COURS;

    private LocalDateTime dateCreation = LocalDateTime.now();
    private LocalDateTime dateDerniereAction = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "joueur_id")
    private Joueur joueur;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "survivant_id")
    private Survivant survivant;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "partie_id")
    @OrderBy("ordre")
    private List<Arc> arcs = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "partie_id")
    @OrderBy("numero")
    private List<Tour> tours = new ArrayList<>();

    public Partie(Survivant survivant, String lieuActuel, String queteFinale, List<String> inventaire) {
        this.survivant = survivant;
        this.lieuActuel = lieuActuel;
        this.queteFinale = queteFinale;
        this.inventaire.addAll(inventaire);
    }

    // ------------------------------------------------------------------ règles

    public boolean estEnCours() {
        return statut == StatutPartie.EN_COURS;
    }

    /** Retire des points de vie (jamais en dessous de 0). À 0, le survivant est mort. */
    public void perdreVie(int pv) {
        vie = Math.max(0, vie - Math.max(0, pv));
        if (vie == 0) {
            statut = StatutPartie.MORT;
        }
    }

    /** Rend des points de vie (jamais au-dessus du maximum). */
    public void soigner(int pv) {
        if (vie > 0) {
            vie = Math.min(PV_MAX, vie + Math.max(0, pv));
        }
    }

    public void ajouterObjet(String objet) {
        inventaire.add(objet.strip());
    }

    /** Retire un exemplaire de l'objet (sans tenir compte des majuscules). Renvoie faux s'il n'y était pas. */
    public boolean retirerObjet(String objet) {
        for (int i = 0; i < inventaire.size(); i++) {
            if (inventaire.get(i).equalsIgnoreCase(objet.strip())) {
                inventaire.remove(i);
                return true;
            }
        }
        return false;
    }

    public void changerLieu(String lieu) {
        this.lieuActuel = lieu.strip();
    }

    /**
     * Valide le prochain objectif de l'arc en cours. Si l'arc est fini, il passe à TERMINE
     * (son retournement devient visible) et l'arc suivant démarre ; s'il n'y en a plus, c'est la victoire.
     *
     * @return l'objectif validé, ou null s'il n'y avait rien à valider
     */
    public Objectif avancerArc() {
        Arc enCours = getArcEnCours();
        if (enCours == null) {
            return null;
        }
        Objectif valide = enCours.validerProchainObjectif();
        if (enCours.estComplet()) {
            enCours.setStatut(StatutArc.TERMINE);
            arcs.stream()
                    .filter(a -> a.getStatut() == StatutArc.VERROUILLE)
                    .min(Comparator.comparingInt(Arc::getOrdre))
                    .ifPresentOrElse(suivant -> suivant.setStatut(StatutArc.EN_COURS),
                            () -> statut = StatutPartie.VICTOIRE);
        }
        return valide;
    }

    /** Enregistre un tour joué et avance le compteur. */
    public void ajouterTour(Tour nouveauTour) {
        tours.add(nouveauTour);
        tour = nouveauTour.getNumero();
        dateDerniereAction = LocalDateTime.now();
    }

    public void proposerChoix(List<String> nouveauxChoix) {
        choix.clear();
        choix.addAll(nouveauxChoix);
    }

    public void ajouterArc(Arc arc) {
        arcs.add(arc);
    }

    public void abandonner() {
        if (estEnCours()) {
            statut = StatutPartie.ABANDONNEE;
            dateDerniereAction = LocalDateTime.now();
        }
    }

    void setJoueur(Joueur joueur) {
        this.joueur = joueur;
    }

    // ------------------------------------------------------------------ lecture

    public Arc getArcEnCours() {
        return arcs.stream()
                .filter(a -> a.getStatut() == StatutArc.EN_COURS)
                .findFirst()
                .orElse(null);
    }

    public Tour getDernierTour() {
        return tours.isEmpty() ? null : tours.get(tours.size() - 1);
    }

    /** Identifiant de la conversation avec l'IA (session memory). */
    public String getIdSession() {
        return "partie-" + id;
    }

    public Long getId() {
        return id;
    }

    public int getVie() {
        return vie;
    }

    public int getTour() {
        return tour;
    }

    public List<String> getInventaire() {
        return Collections.unmodifiableList(inventaire);
    }

    public List<String> getChoix() {
        return Collections.unmodifiableList(choix);
    }

    public String getLieuActuel() {
        return lieuActuel;
    }

    public String getQueteFinale() {
        return queteFinale;
    }

    public StatutPartie getStatut() {
        return statut;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public LocalDateTime getDateDerniereAction() {
        return dateDerniereAction;
    }

    public Joueur getJoueur() {
        return joueur;
    }

    public Survivant getSurvivant() {
        return survivant;
    }

    public List<Arc> getArcs() {
        return Collections.unmodifiableList(arcs);
    }

    public List<Tour> getTours() {
        return Collections.unmodifiableList(tours);
    }
}
