package com.claimit.claim;

import java.time.LocalDate;

/** What a person sees while making a claim: the finder's questions and the public details only. */
public record ClaimQuestions(String category, String areaName, LocalDate dateFound,
                             String question1, String question2) {
}
