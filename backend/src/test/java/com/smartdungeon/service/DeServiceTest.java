package com.smartdungeon.service;

import com.smartdungeon.dto.ResultatDe;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeServiceTest {

    private final DeService deService = new DeService();

    @Test
    void chaqueDeResteEntreUnEtLeNombreDeFaces() {
        for (int i = 0; i < 1000; i++) {
            ResultatDe resultat = deService.lancer(3, 6);
            assertEquals(3, resultat.des().size());
            resultat.des().forEach(de -> assertTrue(de >= 1 && de <= 6, "Dé hors limites : " + de));
        }
    }

    @Test
    void leTotalEstLaSommeDesDes() {
        ResultatDe resultat = deService.lancer(4, 20);
        int somme = resultat.des().stream().mapToInt(Integer::intValue).sum();
        assertEquals(somme, resultat.total());
    }

    @Test
    void refuseZeroDe() {
        assertThrows(IllegalArgumentException.class, () -> deService.lancer(0, 6));
    }

    @Test
    void refuseUnDeAUneSeuleFace() {
        assertThrows(IllegalArgumentException.class, () -> deService.lancer(1, 1));
    }
}
