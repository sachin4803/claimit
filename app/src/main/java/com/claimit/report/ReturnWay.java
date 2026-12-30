package com.claimit.report;

public enum ReturnWay {
    SAFE_PLACE("I left it at a shop, office or police station"),
    MEET("I have it and can meet the owner"),
    POST("I have it and can post it if the owner pays");

    private final String label;

    ReturnWay(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
