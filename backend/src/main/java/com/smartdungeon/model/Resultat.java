package net.ent.etnc.smart_dungeon.model;

/** Résultat d'un jet de dé à 20 faces et dégâts maximum possibles. */
public enum Resultat {
    ECHEC_CRITIQUE("Échec critique", 4),
    ECHEC("Échec", 2),
    REUSSITE("Réussite", 0),
    REUSSITE_CRITIQUE("Réussite critique", 0);

    private final String libelle;
    private final int degatsMax;

    /** Associe à chaque résultat son texte affiché et ses dégâts maximum. */
    Resultat(String libelle, int degatsMax) {
        this.libelle = libelle;
        this.degatsMax = degatsMax;
    }

    /** Traduit la valeur du dé (1 à 20) en résultat. */
    public static Resultat depuis(int de) {
        if (de == 1) return ECHEC_CRITIQUE;
        if (de < 10) return ECHEC;
        if (de < 20) return REUSSITE;
        return REUSSITE_CRITIQUE;
    }

    /** Texte affiché au joueur et envoyé à l'IA. */
    public String libelle() {
        return libelle;
    }

    /** Dégâts maximum permis avec ce résultat (l'IA peut en infliger moins, ou aucun). */
    public int degatsMax() {
        return degatsMax;
    }
}
