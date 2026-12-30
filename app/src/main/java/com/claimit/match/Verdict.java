package com.claimit.match;

/** What the AI said about one candidate. The reason may contain hidden details: show it only to the finder. */
public record Verdict(MatchResult result, String reason) {
}
