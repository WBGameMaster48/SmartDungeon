package com.smartdungeon.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;

/**
 * Envoie l'action du joueur à l'IA et renvoie la narration du maître du jeu.
 * Chaque partie a son propre identifiant : l'IA se souvient de ce qui s'y est passé.
 */
@Service
public class MaitreDuJeuService {

    private final ChatClient maitreDuJeuClient;

    public MaitreDuJeuService(ChatClient maitreDuJeuClient) {
        this.maitreDuJeuClient = maitreDuJeuClient;
    }

    public String jouerAction(String partieId, String action) {
        return maitreDuJeuClient.prompt()
                .user(action)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, partieId))
                .call()
                .content();
    }
}
