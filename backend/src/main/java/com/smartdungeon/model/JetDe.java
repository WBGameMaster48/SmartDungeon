package com.smartdungeon.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import com.smartdungeon.model.references.Caracteristique;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class JetDe {

    @Enumerated(EnumType.STRING)
    @Column(name = "jet_caracteristique")
    private Caracteristique caracteristique;

    @Column(name = "jet_de")
    private Integer de;

    @Column(name = "jet_modificateur")
    private Integer modificateur;

    @Column(name = "jet_seuil")
    private Integer seuil;

    public JetDe(Caracteristique caracteristique, int de, int modificateur, int seuil) {
        this.caracteristique = caracteristique;
        this.de = de;
        this.modificateur = modificateur;
        this.seuil = seuil;
    }

    public int getTotal() {
        return de + modificateur;
    }

    // Le résultat se déduit du dé, du total et du seuil : il n'est pas stocké
    public Resultat getResultat() {
        return Resultat.depuis(de, getTotal(), seuil);
    }

    public boolean estReussi() {
        return getResultat().estReussi();
    }
}
