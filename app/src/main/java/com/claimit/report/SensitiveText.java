package com.claimit.report;

import java.util.regex.Pattern;

/** Spots Aadhaar, bank card, IMEI and PAN numbers, so that they are never saved. */
public final class SensitiveText {

    /** 12 to 19 digits, with or without single spaces or dashes between them. */
    private static final Pattern LONG_NUMBER = Pattern.compile("(?<!\\d)\\d(?:[ -]?\\d){11,18}(?!\\d)");
    private static final Pattern PAN = Pattern.compile("\\b[A-Z]{5}[0-9]{4}[A-Z]\\b", Pattern.CASE_INSENSITIVE);

    private SensitiveText() {
    }

    public static boolean isPresentIn(String text) {
        return text != null && (LONG_NUMBER.matcher(text).find() || PAN.matcher(text).find());
    }
}
