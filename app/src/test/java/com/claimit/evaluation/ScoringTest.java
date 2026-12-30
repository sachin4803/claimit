package com.claimit.evaluation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.claimit.evaluation.Scoring.Answer;
import com.claimit.evaluation.Scoring.Suggestion;
import com.claimit.evaluation.Scoring.Summary;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScoringTest {

    private static final List<Answer> ANSWERS = List.of(
            new Answer("P1", List.of(new Suggestion("P1", 0.9), new Suggestion("D1", 0.4))),
            new Answer("P2", List.of(new Suggestion("D2", 0.7), new Suggestion("P2", 0.6))),
            new Answer("P3", List.of(new Suggestion("D3", 0.3))));

    @Test
    void countsRanksAndAlerts() {
        assertEquals(new Summary(3, 1, 2, 2, 1), Scoring.summarise(ANSWERS, 0.5));
        assertEquals(new Summary(3, 1, 2, 1, 0), Scoring.summarise(ANSWERS, 0.8));
        assertEquals(new Summary(0, 0, 0, 0, 0), Scoring.summarise(List.of(), 0.5));
    }

    @Test
    void picksTheCutOffWithTheBestBalance() {
        assertEquals(0.6, Scoring.bestCutOff(ANSWERS), 1e-9);
        assertEquals(Double.POSITIVE_INFINITY, Scoring.bestCutOff(List.of()), 0);
    }

    @Test
    void readsQuotedCsv() {
        var rows = Csv.read(List.of("id,text", "", "P1,\"Blue bag, with \"\"A\"\" on it\""));
        assertEquals("Blue bag, with \"A\" on it", rows.get(0).get("text"));
        assertEquals("\"a\"\"b\",\"1\"", Csv.line("a\"b", 1));
        assertThrows(IllegalArgumentException.class, () -> Csv.read(List.of("id,text", "P1")));
    }
}
