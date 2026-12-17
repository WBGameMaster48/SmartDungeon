package net.ent.etnc.smart_dungeon.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import net.ent.etnc.smart_dungeon.model.references.Caracteristique;
import net.ent.etnc.smart_dungeon.model.references.Etat;
import java.util.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Survivant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String nom;

    @Column(length = 4000)
    private String histoire;

    @ElementCollection
    @CollectionTable(name = "survivant_caracteristique", joinColumns = @JoinColumn(name = "survivant_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "caracteristique")
    @Column(name = "valeur")
    private Map<Caracteristique, Integer> caracteristiques = new EnumMap<>(Caracteristique.class);

    @ElementCollection
    @CollectionTable(name = "survivant_etat", joinColumns = @JoinColumn(name = "survivant_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "etat")
    private Set<Etat> etats = new HashSet<>();

    public Survivant(String nom, String histoire, Map<Caracteristique, Integer> caracteristiques) {
        this.nom = nom;
        this.histoire = histoire;
        this.caracteristiques.putAll(caracteristiques);
    }

    public Map<Caracteristique, Integer> getCaracteristiques() {
        return Collections.unmodifiableMap(caracteristiques);
    }

    public Set<Etat> getEtats() {
        return Collections.unmodifiableSet(etats);
    }

    // La valeur stockée est directement le modificateur (ex. +2)
    public int getModificateur(Caracteristique c) {
        return caracteristiques.getOrDefault(c, 0);
    }

    public void ajouterEtat(Etat etat) {
        etats.add(etat);
    }
}
