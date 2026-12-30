package com.claimit.evaluation;

import java.util.List;
import java.util.TreeSet;

/** Works out the numbers for the report from the ranked answers of one method. */
final class Scoring {

    static final int TOP = 5;

    /** One suggested item for a lost report, best first. */
    record Suggestion(String itemId, double score) {
    }

    /** What one method suggested for one lost report. */
    record Answer(String lostId, List<Suggestion> suggestions) {

        /** 1 for first place, 0 if the correct item was not suggested. */
        int rankOfCorrectItem() {
            for (int i = 0; i < suggestions.size(); i++) {
                if (suggestions.get(i).itemId().equals(lostId)) {
                    return i + 1;
                }
            }
            return 0;
        }
    }

    /** Alerts are suggestions that reach the cut-off, and so would have been emailed to the owner. */
    record Summary(int reports, int correctFirst, int correctInTopFive, int rightAlerts, int wrongAlerts) {
    }

    private Scoring() {
    }

    static Summary summarise(List<Answer> answers, double cutOff) {
        int first = 0;
        int topFive = 0;
        int right = 0;
        int wrong = 0;
        for (Answer answer : answers) {
            int rank = answer.rankOfCorrectItem();
            first += rank == 1 ? 1 : 0;
            topFive += rank >= 1 && rank <= TOP ? 1 : 0;
            for (Suggestion suggestion : answer.suggestions().stream().limit(TOP).toList()) {
                if (suggestion.score() >= cutOff) {
                    if (suggestion.itemId().equals(answer.lostId())) {
                        right++;
                    } else {
                        wrong++;
                    }
                }
            }
        }
        return new Summary(answers.size(), first, topFive, right, wrong);
    }

    /**
     * Picks the cut-off with the best balance between finding items and avoiding wrong alerts (F1
     * score). Use it only with the "adjust" reports, never with the test reports.
     */
    static double bestCutOff(List<Answer> adjustAnswers) {
        TreeSet<Double> choices = new TreeSet<>();
        adjustAnswers.forEach(answer -> answer.suggestions().stream().limit(TOP)
                .forEach(suggestion -> choices.add(suggestion.score())));
        double best = Double.POSITIVE_INFINITY;
        double bestScore = 0;
        for (double choice : choices.descendingSet()) {
            Summary summary = summarise(adjustAnswers, choice);
            double score = 2.0 * summary.rightAlerts()
                    / (summary.rightAlerts() + summary.wrongAlerts() + summary.reports());
            if (score > bestScore) {
                bestScore = score;
                best = choice;
            }
        }
        return best;
    }
}
