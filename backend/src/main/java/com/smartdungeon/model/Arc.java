package com.smartdungeon.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import com.smartdungeon.model.references.StatutArc;
import lombok.Setter;
import java.util.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Arc {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int ordre;

    @NotBlank
    private String titre;

    @Column(length = 2000)
    private String retournement;

    @Setter
    @NotNull
    @Enumerated(EnumType.STRING)
    private StatutArc statut;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "arc_id")
    @OrderBy("ordre")
    private List<Objectif> objectifs = new ArrayList<>();

    public Arc(int ordre, String titre, String retournement, StatutArc statut) {
        this.ordre = ordre;
        this.titre = titre;
        this.retournement = retournement;
        this.statut = statut;
    }

    public List<Objectif> getObjectifs() {
        return Collections.unmodifiableList(objectifs);
    }

    public void ajouterObjectif(Objectif objectif) {
        objectifs.add(objectif);
    }

    // Renvoie l'objectif validé, ou null s'ils sont déjà tous atteints
    public Objectif validerProchainObjectif() {
        Objectif prochain = objectifs.stream()
                .filter(o -> !o.isAtteint())
                .min(Comparator.comparingInt(Objectif::getOrdre))
                .orElse(null);
        if (prochain != null) {
            prochain.atteindre();
        }
        return prochain;
    }

    /** Le prochain objectif à atteindre, ou null s'ils sont tous atteints. */
    public Objectif getObjectifEnCours() {
        return objectifs.stream()
                .filter(o -> !o.isAtteint())
                .min(Comparator.comparingInt(Objectif::getOrdre))
                .orElse(null);
    }

    public long getNombreObjectifsAtteints() {
        return objectifs.stream().filter(Objectif::isAtteint).count();
    }

    public boolean estComplet() {
        return !objectifs.isEmpty() && objectifs.stream().allMatch(Objectif::isAtteint);
    }
}
