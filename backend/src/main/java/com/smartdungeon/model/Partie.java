package net.ent.etnc.smart_dungeon.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.ent.etnc.smart_dungeon.model.references.StatutArc;
import net.ent.etnc.smart_dungeon.model.references.StatutPartie;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** État d'une partie en cours : thème, vie, inventaire, menace, tour et historique du récit. */
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Partie {

    @Id
    private String id = UUID.randomUUID().toString();
    private String theme;

    @ElementCollection
    @CollectionTable(name = "partie_historique", joinColumns = @JoinColumn(name = "partie_id"))
    @OrderColumn(name = "position")
    @Column(name = "evenement", length = 4000)
    private List<String> historique = new ArrayList<>();

    private int vie = 10;

    @Column(name = "numero_tour")
    private int tour = 0;

    @ElementCollection
    @CollectionTable(name = "partie_inventaire", joinColumns = @JoinColumn(name = "partie_id"))
    @OrderColumn(name = "position")
    @Column(name = "objet")
    private List<String> inventaire = new ArrayList<>(
            List.of("pied-de-biche", "kit de crochetage", "lampe torche", "couteau"));

    private String danger = "";

    // Champs et relations du dossier de conception
    private String lieuActuel;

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

    /** Crée une partie sur le thème donné. */
    public Partie(String theme) {
        this.theme = theme;
    }

    /** Ajoute un événement à l'historique, qui sert de mémoire à l'IA. */
    public void memoriser(String evenement) {
        historique.add(evenement);
    }

    /** Renvoie les derniers événements (limités pour ne pas saturer le modèle). */
    public String resume() {
        return String.join("\n", historique.subList(Math.max(0, historique.size() - 8), historique.size()));
    }

    /**
     * Applique les conséquences voulues par l'IA, dans les limites fixées par le dé,
     * puis passe au tour suivant.
     */
    public void appliquer(Resultat resultat, int degats, String objetPerdu, String nouveauDanger,
                          List<String> objetsTrouves, int soin) {
        // Les dégâts restent entre 0 et le maximum du résultat
        vie = Math.max(0, vie - Math.max(0, Math.min(degats, resultat.degatsMax())));
        // Un objet ne peut être perdu qu'en cas d'échec
        if (objetPerdu != null && (resultat == Resultat.ECHEC || resultat == Resultat.ECHEC_CRITIQUE)) {
            inventaire.removeIf(objet -> objet.equalsIgnoreCase(objetPerdu.strip()));
        }
        danger = nouveauDanger == null ? "" : nouveauDanger.strip();
        // Réussite : 1 objet au maximum ; réussite critique : 2 objets et un soin possible
        boolean critique = resultat == Resultat.REUSSITE_CRITIQUE;
        if (objetsTrouves != null && (critique || resultat == Resultat.REUSSITE)) {
            objetsTrouves.stream()
                    .filter(objet -> objet != null && !objet.isBlank())
                    .limit(critique ? 2 : 1)
                    .forEach(objet -> inventaire.add(objet.strip()));
        }
        if (critique) {
            vie = Math.min(10, vie + Math.max(0, Math.min(soin, 2)));
        }
        tour++;
        dateDerniereAction = LocalDateTime.now();
        if (vie == 0) {
            statut = StatutPartie.MORT;
        } else if (tour >= 8) {
            statut = StatutPartie.VICTOIRE;
        }
    }

    /** Copie de la liste des objets que le héros possède encore. */
    public List<String> getInventaire() {
        return List.copyOf(inventaire);
    }

    /** Menace actuelle (alarme, horde...), vide s'il n'y en a pas. */
    public String getDanger() {
        return danger;
    }

    /** La partie finit à la mort du héros ou après 8 tours. */
    public boolean terminee() {
        return vie == 0 || tour >= 8 || statut == StatutPartie.ABANDONNEE;
    }

    /** Identifiant unique de la partie. */
    public String getId() {
        return id;
    }

    /** Thème de l'aventure. */
    public String getTheme() {
        return theme;
    }

    /** Points de vie restants. */
    public int getVie() {
        return vie;
    }

    /** Définit le survivant et le point de départ du scénario. */
    public void initialiser(Survivant survivant, String lieuActuel, String queteFinale) {
        this.survivant = survivant;
        this.lieuActuel = lieuActuel;
        this.queteFinale = queteFinale;
    }

    public void abandonner() {
        statut = StatutPartie.ABANDONNEE;
    }

    public void ajouterArc(Arc arc) {
        arcs.add(arc);
    }

    public void ajouterTour(Tour nouveauTour) {
        tours.add(nouveauTour);
    }

    public Arc getArcEnCours() {
        return arcs.stream()
                .filter(a -> a.getStatut() == StatutArc.EN_COURS)
                .findFirst()
                .orElse(null);
    }

    void setJoueur(Joueur joueur) {
        this.joueur = joueur;
    }

    public List<Arc> getArcs() {
        return Collections.unmodifiableList(arcs);
    }

    public List<Tour> getTours() {
        return Collections.unmodifiableList(tours);
    }

    public Joueur getJoueur() {
        return joueur;
    }

    public Survivant getSurvivant() {
        return survivant;
    }

    public StatutPartie getStatut() {
        return statut;
    }

    public String getLieuActuel() {
        return lieuActuel;
    }

    public String getQueteFinale() {
        return queteFinale;
    }

    public int getTour() {
        return tour;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public LocalDateTime getDateDerniereAction() {
        return dateDerniereAction;
    }
}
