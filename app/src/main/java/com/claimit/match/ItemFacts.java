package com.claimit.match;

import java.time.LocalDate;

/** The details of one report that matching works with. Colour is null when the person was not sure. */
public record ItemFacts(long id, String category, String colour, String brand, String name,
                        String description, LocalDate date, double latitude, double longitude) {

    /** The words whose meaning is compared. Colour and brand are compared separately. */
    public String textForMeaning() {
        return category + ". " + description;
    }
}
