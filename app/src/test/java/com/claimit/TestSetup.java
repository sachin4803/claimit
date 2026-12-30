package com.claimit;

import com.claimit.match.LanguageModel;
import com.claimit.match.TextMeaning;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;

/** Simple stand-ins for the AI models, and background work that finishes at once. */
@TestConfiguration
class TestSetup {

    static final String AI_REASON = "Hint that only the finder may see";

    /** Counts letters. Enough to give the same text the same numbers. */
    @Bean
    TextMeaning textMeaning() {
        return text -> {
            float[] counts = new float[26];
            text.toLowerCase().chars().filter(c -> c >= 'a' && c <= 'z').forEach(c -> counts[c - 'a']++);
            return counts;
        };
    }

    @Bean
    LanguageModel languageModel() {
        return prompt -> {
            StringBuilder reply = new StringBuilder();
            Matcher reports = Pattern.compile("(?m)^Report (\\d+):").matcher(prompt);
            while (reports.find()) {
                reply.append(reports.group(1)).append(" | LIKELY | ").append(AI_REASON).append('\n');
            }
            return Optional.of(reply.toString());
        };
    }

    @Bean(name = {"applicationTaskExecutor", "taskExecutor"})
    TaskExecutor taskExecutor() {
        return new SyncTaskExecutor();
    }
}
