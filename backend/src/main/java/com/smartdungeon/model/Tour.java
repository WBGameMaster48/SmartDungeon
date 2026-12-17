package net.ent.etnc.smart_dungeon.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Tour {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @PositiveOrZero
    private int numero;

    @Column(length = 4000)
    private String situation;

    @Column(length = 2000)
    private String actionJoueur; // null au tour 0

    @Embedded
    private JetDe jet; // null au tour 0

    @Column(length = 4000)
    private String narration;

    private LocalDateTime date;

    public Tour(int numero, String situation, String actionJoueur, JetDe jet, String narration) {
        this.numero = numero;
        this.situation = situation;
        this.actionJoueur = actionJoueur;
        this.jet = jet;
        this.narration = narration;
        this.date = LocalDateTime.now();
    }
}
