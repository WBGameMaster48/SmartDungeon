package com.smartdungeon.ia;

import com.smartdungeon.dto.SurvivantGenere;
import com.smartdungeon.model.references.Caracteristique;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Java arbitre ce que renvoie l'IA. */
class ValidationIATest {

    private static SurvivantGenere survivant(int f, int a, int p, int s, List<String> inventaire) {
        return new SurvivantGenere("Infirmière", Map.of(Caracteristique.FORCE, f, Caracteristique.AGILITE, a,
                Caracteristique.PERCEPTION, p, Caracteristique.SANG_FROID, s), Map.of(), inventaire, "Retrouver Hugo.");
    }

    @Test
    void accepteLesValeurs3210UneFoisChacune() {
        assertNotNull(ValidationIA.survivant(survivant(1, 2, 3, 0, List.of("a", "b", "c"))));
    }

    @Test
    void refuseDesCaracteristiquesQuiNeSontPas3210() {
        assertNull(ValidationIA.survivant(survivant(3, 3, 3, 3, List.of("a", "b", "c"))));
        assertNull(ValidationIA.survivant(survivant(1, 2, 3, 4, List.of("a", "b", "c"))));
    }

    @Test
    void exigeTroisObjetsEtCoupeLeSurplus() {
        assertNull(ValidationIA.survivant(survivant(1, 2, 3, 0, List.of("a", "b"))));
        assertEquals(3, ValidationIA.survivant(survivant(1, 2, 3, 0, List.of("a", "b", "c", "d"))).inventaire().size());
    }

    @Test
    void nettoieLesTextes() {
        assertEquals("deux mots", ValidationIA.texte("  deux \n  mots ", 50));
        assertNull(ValidationIA.texte("   ", 50));
        assertEquals("abc", ValidationIA.texte("abcdef", 3));
    }
}
