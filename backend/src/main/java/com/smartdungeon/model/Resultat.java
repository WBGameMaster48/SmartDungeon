package com.smartdungeon.model;

/** Résultat d'un jet de d20 et dégâts maximum possibles. */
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

    /** Traduit la valeur du dé (1 à 20) en résultat, sans modificateur ni seuil (seuil 10). */
    public static Resultat depuis(int de) {
        return depuis(de, de, 10);
    }

    /**
     * Le dé naturel décide des critiques (1 = échec critique, 20 = réussite critique) ;
     * sinon le total (dé + modificateur) doit atteindre le seuil.
     */
    public static Resultat depuis(int de, int total, int seuil) {
        if (de == 1) return ECHEC_CRITIQUE;
        if (de == 20) return REUSSITE_CRITIQUE;
        return total >= seuil ? REUSSITE : ECHEC;
    }

    public boolean estReussi() {
        return this == REUSSITE || this == REUSSITE_CRITIQUE;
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
