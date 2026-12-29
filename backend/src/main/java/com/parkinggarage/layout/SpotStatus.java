package com.parkinggarage.layout;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

public enum SpotStatus {
    AVAILABLE,
    OCCUPIED;

    /** The API uses the client's words in lower case: "available" and "occupied". */
    @JsonValue
    public String json() {
        return name().toLowerCase(Locale.ROOT);
    }

    @JsonCreator
    public static SpotStatus of(String text) {
        return valueOf(text.toUpperCase(Locale.ROOT));
    }
}
