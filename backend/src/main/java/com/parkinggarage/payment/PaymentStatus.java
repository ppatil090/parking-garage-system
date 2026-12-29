package com.parkinggarage.payment;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

public enum PaymentStatus {
    /** Sent to the gateway, answer not known yet. */
    PENDING,
    APPROVED,
    DECLINED;

    @JsonValue
    public String json() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static PaymentStatus of(String text) {
        return valueOf(text.toUpperCase(Locale.ROOT));
    }
}
