package com.smartdungeon.service;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Advisor RAG : cherche dans le lore les passages proches de l'action du joueur
 * et les ajoute à la fin de son message, sous forme de notes pour le MJ.
 * <p>
 * Il passe après la session memory (ordre 0 > ordre des advisors de session) :
 * la session enregistre l'action du joueur telle quelle, sans les notes.
 * S'il ne trouve rien d'assez proche, il ne touche pas au message.
 */
public class LoreAdvisor implements BaseAdvisor {

    private final VectorStore vectorStore;
    private final int nombrePassages;
    private final double seuilSimilarite;

    public LoreAdvisor(VectorStore vectorStore, int nombrePassages, double seuilSimilarite) {
        this.vectorStore = vectorStore;
        this.nombrePassages = nombrePassages;
        this.seuilSimilarite = seuilSimilarite;
    }

    @Override
    public ChatClientRequest before(ChatClientRequest request, AdvisorChain chain) {
        UserMessage action = request.prompt().getUserMessage();
        if (action == null || action.getText() == null || action.getText().isBlank()) {
            return request;
        }
        List<Document> passages = vectorStore.similaritySearch(SearchRequest.builder()
                .query(action.getText())
                .topK(nombrePassages)
                .similarityThreshold(seuilSimilarite)
                .build());
        if (passages == null || passages.isEmpty()) {
            return request;
        }
        String notes = passages.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n"));
        String message = action.getText()
                + "\n\n[Notes du maître du jeu sur l'univers, pour rester cohérent. Ne pas les recopier.]\n"
                + notes;
        return request.mutate()
                .prompt(request.prompt().augmentUserMessage(message))
                .build();
    }

    @Override
    public ChatClientResponse after(ChatClientResponse response, AdvisorChain chain) {
        return response;
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
