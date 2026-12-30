package com.claimit.evaluation;

import com.claimit.evaluation.Scoring.Answer;
import com.claimit.evaluation.Scoring.Suggestion;
import com.claimit.evaluation.Scoring.Summary;
import com.claimit.match.ItemFacts;
import com.claimit.match.ItemMatcher;
import com.claimit.match.ItemMatcher.Item;
import com.claimit.match.ItemMatcher.Scored;
import com.claimit.match.MatchResult;
import com.claimit.match.TextMeaning;
import com.claimit.match.Verdict;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Compares keyword search, matching by meaning, and RAG on the same reports. The cut-offs are chosen
 * with the "adjust" reports only. The "test" reports are used once, for the final numbers.
 */
@Component
@Profile("evaluate")
class EvaluationRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(EvaluationRunner.class);

    /** Scores for RAG: the AI's answer decides the order, and similarity breaks ties. */
    private static final double LIKELY = 20;
    private static final double POSSIBLE = 10;

    private record Report(String id, String split, Item item, String allWords) {
    }

    private record Answers(List<Answer> keyword, List<Answer> meaning, List<Answer> rag, int unclear) {
    }

    private final TextMeaning meaning;
    private final ItemMatcher matcher;
    private final KeywordSearch keywordSearch;
    private final ConfigurableApplicationContext context;
    private final Path folder;
    private final String data;
    private final List<String> reasons = new ArrayList<>();

    EvaluationRunner(TextMeaning meaning, ItemMatcher matcher, KeywordSearch keywordSearch,
                     ConfigurableApplicationContext context,
                     @Value("${claimit.evaluation.folder}") String folder,
                     @Value("${claimit.evaluation.data}") String data) {
        this.meaning = meaning;
        this.matcher = matcher;
        this.keywordSearch = keywordSearch;
        this.context = context;
        this.folder = Path.of(folder);
        this.data = data;
    }

    @Override
    public void run(String... args) throws IOException {
        List<Report> lost = read("lost-" + data + ".csv");
        List<Report> found = read("found-" + data + ".csv");
        check(lost, found);

        Answers adjust = answers("adjust", lost, found, Double.POSITIVE_INFINITY);
        double keywordCutOff = Scoring.bestCutOff(adjust.keyword());
        double meaningCutOff = Scoring.bestCutOff(adjust.meaning());

        reasons.clear();
        Answers test = answers("test", lost, found, meaningCutOff);
        keywordSearch.remove();

        Path results = Files.createDirectories(folder.resolve("results"));
        Files.writeString(results.resolve("summary-" + data + ".md"),
                summary(test, keywordCutOff, meaningCutOff, lost, found));
        Files.write(results.resolve("ranks-" + data + ".csv"), ranks(test));
        Files.write(results.resolve("reasons-" + data + ".csv"), reasons);
        log.info("Evaluation finished. Results are in {}", results.toAbsolutePath());
        System.exit(SpringApplication.exit(context));
    }

    private Answers answers(String split, List<Report> lost, List<Report> found, double fallbackCutOff) {
        // Found items without an owner ("decoy") are mixed into both parts.
        List<Report> pool = found.stream()
                .filter(item -> item.split().equals(split) || item.split().equals("decoy")).toList();
        Map<String, String> words = new LinkedHashMap<>();
        pool.forEach(item -> words.put(item.id(), item.allWords()));
        keywordSearch.load(words);

        List<Item> items = pool.stream().map(Report::item).toList();
        List<Answer> keyword = new ArrayList<>();
        List<Answer> byMeaning = new ArrayList<>();
        List<Answer> rag = new ArrayList<>();
        reasons.add(Csv.line("lost_id", "found_id", "ai_result", "ai_reason", "all_true_yes_or_no"));
        int unclear = 0;

        for (Report report : lost.stream().filter(item -> item.split().equals(split)).toList()) {
            log.info("{}: {}", split, report.id());
            keyword.add(new Answer(report.id(), keywordSearch.search(report.allWords())));

            List<Scored> retrieved = matcher.retrieve(report.item(), items);
            byMeaning.add(new Answer(report.id(), retrieved.stream()
                    .map(scored -> new Suggestion(idOf(scored, pool), scored.similarity())).toList()));

            if (!split.equals("test")) {
                continue; // the AI check has no cut-off to adjust
            }
            Optional<List<Verdict>> verdicts = retrieved.isEmpty()
                    ? Optional.empty() : matcher.check(report.item(), retrieved);
            unclear += verdicts.isEmpty() ? 1 : 0;
            List<Suggestion> checked = new ArrayList<>();
            for (int i = 0; i < retrieved.size(); i++) {
                String foundId = idOf(retrieved.get(i), pool);
                double similarity = retrieved.get(i).similarity();
                if (verdicts.isPresent()) {
                    Verdict verdict = verdicts.get().get(i);
                    reasons.add(Csv.line(report.id(), foundId, verdict.result(), verdict.reason(), ""));
                    checked.add(new Suggestion(foundId, similarity + points(verdict.result())));
                } else {
                    checked.add(new Suggestion(foundId, similarity + (similarity >= fallbackCutOff ? LIKELY : 0)));
                }
            }
            checked.sort(Comparator.comparingDouble(Suggestion::score).reversed());
            rag.add(new Answer(report.id(), checked));
        }
        return new Answers(keyword, byMeaning, rag, unclear);
    }

    private static double points(MatchResult result) {
        return switch (result) {
            case LIKELY -> LIKELY;
            case POSSIBLE -> POSSIBLE;
            case UNLIKELY -> 0;
        };
    }

    private static String idOf(Scored scored, List<Report> pool) {
        return pool.stream().filter(report -> report.item() == scored.item()).findFirst().orElseThrow().id();
    }

    private List<Report> read(String name) throws IOException {
        List<Report> reports = new ArrayList<>();
        for (Map<String, String> row : Csv.read(Files.readAllLines(folder.resolve("data").resolve(name)))) {
            String words = Stream.of("category", "colour", "brand", "name", "description")
                    .map(row::get).filter(value -> !value.isBlank()).collect(Collectors.joining(". "));
            ItemFacts facts = new ItemFacts(0, row.get("category"), empty(row.get("colour")), empty(row.get("brand")),
                    empty(row.get("name")), row.get("description"), null, 0, 0);
            reports.add(new Report(row.get("item_id"), row.get("split"),
                    new Item(facts, meaning.of(facts.textForMeaning())), words));
        }
        return reports;
    }

    private static String empty(String value) {
        return value.isBlank() ? null : value;
    }

    private static void check(List<Report> lost, List<Report> found) {
        Map<String, String> splitOfFound = found.stream().collect(Collectors.toMap(Report::id, Report::split));
        for (Report report : lost) {
            if (!report.split().equals(splitOfFound.get(report.id()))) {
                throw new IllegalArgumentException("Lost item " + report.id()
                        + " needs a found item with the same item_id and split");
            }
        }
    }

    private String summary(Answers test, double keywordCutOff, double meaningCutOff,
                           List<Report> lost, List<Report> found) {
        long adjustCount = lost.stream().filter(item -> item.split().equals("adjust")).count();
        long decoys = found.stream().filter(item -> item.split().equals("decoy")).count();
        StringBuilder text = new StringBuilder("# Results: " + data + "\n\n");
        if (data.equals("example")) {
            text.append("These reports are made up. Do not use these numbers in the project report.\n\n");
        }
        text.append("Lost reports used to adjust: ").append(adjustCount)
                .append(". Used for the test: ").append(test.meaning().size())
                .append(". Found items without an owner: ").append(decoys).append(".\n\n")
                .append("| Method | Correct item first | Correct item in top five | Right alerts | Wrong alerts |\n")
                .append("|---|---|---|---|---|\n");
        row(text, "Keyword search", Scoring.summarise(test.keyword(), keywordCutOff));
        row(text, "Matching by meaning", Scoring.summarise(test.meaning(), meaningCutOff));
        row(text, "RAG", Scoring.summarise(test.rag(), LIKELY));
        text.append("\nRAG only reorders the five items found by meaning, so its top-five number is always the same")
                .append(" as the line above it.\n\n")
                .append(String.format(Locale.ENGLISH, "Cut-off for keyword search: %.3f. Cut-off for matching by"
                        + " meaning: %.3f (use this for `claimit.match.cut-off`).%n%n", keywordCutOff, meaningCutOff))
                .append("The AI gave no clear answer for ").append(test.unclear())
                .append(" lost reports. For those, similarity alone was used.\n");
        return text.toString();
    }

    private static void row(StringBuilder text, String method, Summary summary) {
        text.append("| ").append(method)
                .append(" | ").append(summary.correctFirst()).append(" of ").append(summary.reports())
                .append(" | ").append(summary.correctInTopFive()).append(" of ").append(summary.reports())
                .append(" | ").append(summary.rightAlerts())
                .append(" | ").append(summary.wrongAlerts()).append(" |\n");
    }

    private static List<String> ranks(Answers test) {
        List<String> lines = new ArrayList<>();
        lines.add(Csv.line("lost_id", "keyword_rank", "meaning_rank", "rag_rank"));
        for (int i = 0; i < test.meaning().size(); i++) {
            lines.add(Csv.line(test.meaning().get(i).lostId(), test.keyword().get(i).rankOfCorrectItem(),
                    test.meaning().get(i).rankOfCorrectItem(), test.rag().get(i).rankOfCorrectItem()));
        }
        return lines;
    }
}
