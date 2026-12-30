package com.claimit.match;

import java.util.Optional;

/** A language model that answers one question. */
public interface LanguageModel {

    /** Empty when the model is switched off, not running or too slow. */
    Optional<String> ask(String prompt);
}
