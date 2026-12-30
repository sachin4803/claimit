package com.claimit.report;

import java.time.LocalDate;

/**
 * The only details of a found item that the public may see. The photo, description, colour, brand,
 * name, exact pin and the place where it was left are not here on purpose, so a page cannot show
 * them by mistake.
 */
public record FoundSummary(Category category, String areaName, LocalDate dateFound) {
}
