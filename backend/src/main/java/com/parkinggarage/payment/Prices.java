package com.parkinggarage.payment;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** What a stay costs. Settings are in rupees, results in paise (1 rupee = 100 paise). */
@Component
public class Prices {

    private static final long HOUR = Duration.ofHours(1).toMillis();
    private static final long DAY = Duration.ofDays(1).toMillis();

    private final int freeMinutes;
    private final long perHour;
    private final long perDay;

    Prices(@Value("${app.payment.free-minutes}") int freeMinutes,
            @Value("${app.payment.price-per-hour}") int rupeesPerHour,
            @Value("${app.payment.max-per-day}") int rupeesPerDay) {
        if (freeMinutes < 0 || rupeesPerHour <= 0 || rupeesPerDay < rupeesPerHour) {
            throw new IllegalArgumentException("app.payment: free-minutes must be 0 or more, price-per-hour"
                    + " above 0, and max-per-day at least the price of one hour.");
        }
        this.freeMinutes = freeMinutes;
        this.perHour = rupeesPerHour * 100L;
        this.perDay = rupeesPerDay * 100L;
    }

    /** Free at first, then a price for each started hour from check-in, up to a limit for each 24 hours. */
    public long forStay(Instant in, Instant out) {
        long stay = Duration.between(in, out).toMillis();
        if (stay <= Duration.ofMinutes(freeMinutes).toMillis()) {
            return 0;
        }
        long startedHours = Math.ceilDiv(stay % DAY, HOUR);
        return stay / DAY * perDay + Math.min(startedHours * perHour, perDay);
    }

    public int freeMinutes() {
        return freeMinutes;
    }

    public long perHour() {
        return perHour;
    }

    public long perDay() {
        return perDay;
    }

    public static String inWords(long paise) {
        return "₹" + (paise % 100 == 0 ? String.valueOf(paise / 100) : BigDecimal.valueOf(paise, 2).toPlainString());
    }
}
