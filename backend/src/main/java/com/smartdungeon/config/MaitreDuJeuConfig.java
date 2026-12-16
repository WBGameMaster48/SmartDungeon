package com.smartdungeon.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

/**
 * Configure le client IA du maître du jeu :
 * - le prompt système (personnalité du MJ) est dans resources/prompts/maitre-du-jeu.txt
 * - la mémoire de conversation garde l'historique de chaque partie (en mémoire vive)
 */
@Configuration
public class MaitreDuJeuConfig {

    @Bean
    public ChatClient maitreDuJeuClient(ChatClient.Builder builder,
                                        ChatMemory chatMemory,
                                        @Value("classpath:prompts/maitre-du-jeu.txt") Resource promptSysteme) {
        return builder
                .defaultSystem(promptSysteme)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }
}
