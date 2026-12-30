package com.claimit.report;

public enum Colour {
    BLACK("Black"),
    WHITE("White"),
    GREY("Grey"),
    SILVER("Silver"),
    BROWN("Brown"),
    RED("Red"),
    ORANGE("Orange"),
    YELLOW("Yellow"),
    GOLD("Gold"),
    GREEN("Green"),
    BLUE("Blue"),
    PURPLE("Purple"),
    PINK("Pink"),
    MIXED("More than one colour"),
    NOT_SURE("Not sure");

    private final String label;

    Colour(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
