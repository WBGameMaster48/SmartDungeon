package com.smartdungeon;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Vérifie que l'application démarre (pas besoin qu'Ollama soit lancé).
 * Utilise le PostgreSQL du conteneur Docker (application.yaml) : le conteneur doit être lancé.
 */
@SpringBootTest(properties = {
        "smartdungeon.prechauffage=false",
        "smartdungeon.rag.actif=false"
})
class SmartDungeonApplicationTests {

    @Test
    void contextLoads() {
    }
}
