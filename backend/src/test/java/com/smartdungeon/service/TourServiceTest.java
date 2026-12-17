package com.smartdungeon.service;

import com.smartdungeon.config.JeuProperties;
import com.smartdungeon.model.references.Caracteristique;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TourServiceTest {

    @Test
    void choisitLaCaracteristiqueSelonLesMotsDeLAction() {
        assertEquals(Caracteristique.AGILITE, TourService.caracteristiqueDe("Je cours vers la sortie"));
        assertEquals(Caracteristique.FORCE, TourService.caracteristiqueDe("J'enfonce la porte"));
        assertEquals(Caracteristique.PERCEPTION, TourService.caracteristiqueDe("Je fouille le sac"));
        assertEquals(Caracteristique.SANG_FROID, TourService.caracteristiqueDe("Je parle calmement aux gardes"));
    }

    @Test
    void unJetonSigneEstValideEtUnJetonModifieNeLEstPas() {
        JetonService jetons = new JetonService(new JeuProperties(null, null, false,
                new JeuProperties.Jeton("secret-de-test", Duration.ofHours(1)), null));
        String jeton = jetons.creer(42L);
        assertEquals(42L, jetons.verifier(jeton).orElseThrow());
        assertFalse(jetons.verifier(jeton + "x").isPresent());
        assertTrue(jetons.verifier("n'importe quoi").isEmpty());
    }
}
