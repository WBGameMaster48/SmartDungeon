package net.ent.etnc.smart_dungeon.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Objectif {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int ordre;

    @NotBlank
    private String libelle;

    private boolean atteint;

    public Objectif(int ordre, String libelle) {
        this.ordre = ordre;
        this.libelle = libelle;
    }

    void atteindre() {
        atteint = true;
    }
}
