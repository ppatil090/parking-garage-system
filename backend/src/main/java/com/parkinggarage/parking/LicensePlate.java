package com.parkinggarage.parking;

import java.util.Locale;

/** One written form for each plate, so that "ab 12-cd" and "AB12CD" are the same car. */
public final class LicensePlate {

    public static final String VALID = "[A-Z0-9]{2,12}";
    public static final String HELP = "Enter a licence plate of 2 to 12 letters and digits.";

    private LicensePlate() {}

    public static String normalise(String typed) {
        return typed == null ? null : typed.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }
}
