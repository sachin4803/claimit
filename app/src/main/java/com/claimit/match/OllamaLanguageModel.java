package com.claimit.match;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** A small Llama model, running on this computer through Ollama. */
@Component
@Profile("!test")
public class OllamaLanguageModel implements LanguageModel {

    private static final Logger log = LoggerFactory.getLogger(OllamaLanguageModel.class);

    private final boolean enabled;
    private final ChatModel model;

    public OllamaLanguageModel(@Value("${claimit.ai.check-enabled}") boolean enabled,
                               @Value("${claimit.ai.url}") String url,
                               @Value("${claimit.ai.model}") String modelName,
                               @Value("${claimit.ai.timeout-seconds}") int timeoutSeconds) {
        this.enabled = enabled;
        this.model = OllamaChatModel.builder()
                .baseUrl(url)
                .modelName(modelName)
                .temperature(0.0)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .maxRetries(0)
                .build();
    }

    @Override
    public Optional<String> ask(String prompt) {
        if (!enabled) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(model.chat(prompt));
        } catch (RuntimeException e) {
            log.warn("The AI check did not answer, so similarity alone is used: {}", e.toString());
            return Optional.empty();
        }
    }
}
