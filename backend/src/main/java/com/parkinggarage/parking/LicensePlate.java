package com.parkinggarage.parking;

import java.util.Locale;
import java.util.regex.Pattern;

/** One written form for each plate, so that "ab 12-cd" and "AB12CD" are the same car. */
public final class LicensePlate {

    public static final String VALID = "[A-Z0-9]{2,12}";
    public static final String HELP = "Enter a licence plate of 2 to 12 letters and digits.";

    private static final Pattern SMALL_LETTERS = Pattern.compile("[a-z]+");

    private LicensePlate() {}

    /**
     * Ignores spaces and hyphens, and makes a to z capitals. Everything else stays as typed and is then refused:
     * Java would turn a German sharp s into SS, which is another car's plate.
     */
    public static String normalise(String typed) {
        return typed == null ? null : SMALL_LETTERS.matcher(typed.replaceAll("[ -]", ""))
                .replaceAll(letters -> letters.group().toUpperCase(Locale.ROOT));
    }
}
