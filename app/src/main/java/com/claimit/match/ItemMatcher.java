package com.claimit.match;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Steps 2 and 3 of matching: retrieve the five closest reports, then let the language model check
 * them. The website and the evaluation both use this class, so the numbers in the project report
 * describe the real system.
 */
@Component
public class ItemMatcher {

    public static final int RETRIEVE = 5;

    /** A report together with the meaning of its text. */
    public record Item(ItemFacts facts, float[] meaning) {
    }

    public record Scored(Item item, double similarity) {
    }

    private final LanguageModel languageModel;
    private final double cutOff;

    public ItemMatcher(LanguageModel languageModel, @Value("${claimit.match.cut-off}") double cutOff) {
        this.languageModel = languageModel;
        this.cutOff = cutOff;
    }

    public List<Scored> retrieve(Item item, List<Item> candidates) {
        return candidates.stream()
                .map(candidate -> new Scored(candidate,
                        Similarity.score(item.facts(), item.meaning(), candidate.facts(), candidate.meaning())))
                .sorted(Comparator.comparingDouble(Scored::similarity).reversed())
                .limit(RETRIEVE)
                .toList();
    }

    /** Empty when the language model gave no clear answer. */
    public Optional<List<Verdict>> check(Item item, List<Scored> retrieved) {
        String prompt = CheckPrompt.build(item.facts(), retrieved.stream().map(s -> s.item().facts()).toList());
        return languageModel.ask(prompt).flatMap(reply -> CheckReply.read(reply, retrieved.size()));
    }

    public List<Suggestion> suggest(Item item, List<Item> candidates) {
        List<Scored> retrieved = retrieve(item, candidates);
        if (retrieved.isEmpty()) {
            return List.of();
        }
        Optional<List<Verdict>> verdicts = check(item, retrieved);
        List<Suggestion> suggestions = new ArrayList<>();
        for (int i = 0; i < retrieved.size(); i++) {
            double similarity = retrieved.get(i).similarity();
            Verdict verdict = verdicts.isPresent() ? verdicts.get().get(i) : withoutAi(similarity);
            suggestions.add(new Suggestion(retrieved.get(i).item().facts().id(), similarity, verdict,
                    verdicts.isPresent()));
        }
        return suggestions;
    }

    private Verdict withoutAi(double similarity) {
        return new Verdict(similarity >= cutOff ? MatchResult.LIKELY : MatchResult.UNLIKELY, null);
    }
}
