package com.claimit.match;

/** One of the five closest reports, after the check. */
public record Suggestion(long candidateId, double similarity, Verdict verdict, boolean checkedByAi) {
}
