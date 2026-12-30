package com.claimit.match;

import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** The all-MiniLM-L6-v2 model, running inside this application. No text leaves the computer. */
@Component
@Profile("!test")
public class LocalTextMeaning implements TextMeaning {

    private final EmbeddingModel model = new AllMiniLmL6V2EmbeddingModel();

    @Override
    public float[] of(String text) {
        return model.embed(text).content().vector();
    }
}
