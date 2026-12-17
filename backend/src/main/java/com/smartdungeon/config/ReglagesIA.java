package com.smartdungeon.config;

import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Options Ollama d'un appel, construites à partir de application.yaml.
 * <p>
 * Important : des options passées à un appel REMPLACENT celles de application.yaml
 * (sauf le modèle). On repasse donc toujours num-ctx, keep-alive et think :
 * un num-ctx différent obligerait Ollama à recharger le modèle (plusieurs secondes).
 */
@Component
public class ReglagesIA {

    private final int numCtx;
    private final String keepAlive;

    public ReglagesIA(@Value("${spring.ai.ollama.chat.num-ctx}") int numCtx,
                      @Value("${spring.ai.ollama.chat.keep-alive}") String keepAlive) {
        this.numCtx = numCtx;
        this.keepAlive = keepAlive;
    }

    /** Pour un appel ChatClient : .options(reglages.builder(0.8, 400)) */
    public OllamaChatOptions.Builder builder(double temperature, int numPredict) {
        OllamaChatOptions.Builder builder = OllamaChatOptions.builder();
        builder.numCtx(numCtx)
                .keepAlive(keepAlive)
                .disableThinking()
                .temperature(temperature)
                .numPredict(numPredict)
                // Pénalise légèrement les mots déjà employés : moins de répétitions (« sang, sang, sang »)
                .repeatPenalty(1.1);
        return builder;
    }

    /** Pour un appel direct au ChatModel (préchauffage, résumé). */
    public OllamaChatOptions options(double temperature, int numPredict) {
        return builder(temperature, numPredict).build();
    }
}
