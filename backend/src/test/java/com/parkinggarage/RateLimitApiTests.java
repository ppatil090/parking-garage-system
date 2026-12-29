package com.parkinggarage;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:limits;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "app.rate-limit.requests-per-minute=4"
})
class RateLimitApiTests extends ApiTest {

    @TestConfiguration
    static class StoppedClock {
        @Bean
        @Primary
        Clock stopped() {
            return Clock.fixed(Instant.parse("2026-01-01T10:00:45Z"), ZoneOffset.UTC);
        }
    }

    @Test
    void aCallerOverTheLimitIsToldWhenToComeBack() throws Exception {
        for (int i = 0; i < 4; i++) {
            get("/api/v1/spots").andExpect(status().isOk());
        }
        get("/api/v1/spots").andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "15"))
                .andExpect(jsonPath("$.code").value("too_many_requests"));
        get("/health").andExpect(status().isOk());
    }
}
