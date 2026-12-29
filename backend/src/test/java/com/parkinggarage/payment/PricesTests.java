package com.parkinggarage.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PricesTests {

    private static final Instant IN = Instant.parse("2026-01-01T10:00:00Z");

    private final Prices prices = new Prices(15, 50, 400);

    @ParameterizedTest(name = "{0} costs {1} rupees")
    @CsvSource({
        "PT0S, 0", "PT15M, 0", "PT15M0.001S, 50", "PT1H, 50", "PT1H0.001S, 100", "PT7H30M, 400",
        "PT8H, 400", "PT23H59M, 400", "P1D, 400", "P1DT1S, 450", "P1DT12H, 800", "P3D, 1200"
    })
    void everyStartedHourCostsUpToTheDailyLimit(Duration stay, long rupees) {
        assertThat(prices.forStay(IN, IN.plus(stay))).isEqualTo(rupees * 100);
    }

    @Test
    void amountsAreWrittenInRupees() {
        assertThat(Prices.inWords(15_000)).isEqualTo("₹150");
        assertThat(Prices.inWords(15_050)).isEqualTo("₹150.50");
    }

    @Test
    void settingsThatMakeNoSenseStopTheStart() {
        assertThatThrownBy(() -> new Prices(-1, 50, 400)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Prices(15, 0, 400)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Prices(15, 50, 49)).isInstanceOf(IllegalArgumentException.class);
    }
}
