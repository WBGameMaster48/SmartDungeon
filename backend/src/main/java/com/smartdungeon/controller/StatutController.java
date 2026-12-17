package com.smartdungeon.controller;

import com.smartdungeon.dto.StatutResponse;
import com.smartdungeon.service.LoreService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * GET /api/statut : Ollama répond-il ? Quel modèle ? Le RAG est-il prêt ?
 * Le front l'appelle au chargement pour prévenir le joueur si Ollama n'est pas lancé.
 */
@RestController
public class StatutController {

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final LoreService loreService;
    private final String urlOllama;
    private final String modele;

    public StatutController(LoreService loreService,
                            @Value("${spring.ai.ollama.base-url}") String urlOllama,
                            @Value("${spring.ai.ollama.chat.model}") String modele) {
        this.loreService = loreService;
        this.urlOllama = urlOllama;
        this.modele = modele;
    }

    @GetMapping("/api/statut")
    public StatutResponse statut() {
        return new StatutResponse(ollamaRepond(), modele, loreService.getEtat(), loreService.getNombrePassages());
    }

    private boolean ollamaRepond() {
        try {
            HttpRequest requete = HttpRequest.newBuilder(URI.create(urlOllama + "/api/tags"))
                    .timeout(Duration.ofSeconds(2))
                    .GET()
                    .build();
            return http.send(requete, HttpResponse.BodyHandlers.discarding()).statusCode() == 200;
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return false;
        }
    }
}
