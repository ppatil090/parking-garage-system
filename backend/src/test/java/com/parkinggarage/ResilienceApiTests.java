package com.parkinggarage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Connection;
import java.time.Duration;
import java.time.Instant;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.json.JsonMapper;

/** Hostile input, and a database that keeps callers waiting. */
@TestPropertySource(properties =
        "spring.datasource.url=jdbc:h2:mem:resilience;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=300")
class ResilienceApiTests extends ApiTest {

    @Autowired
    JdbcClient db;

    @Autowired
    DataSource connections;

    @ParameterizedTest
    @ValueSource(strings = {"' OR '1'='1", "'; DROP TABLE spot; --", "x' UNION SELECT password_hash FROM app_user --"})
    void sqlInInputIsOnlyEverText(String attack) throws Exception {
        long spot = newSpot();
        String plate = newPlate();
        checkIn(plate, spot);
        long users = count("app_user");
        long spots = count("spot");

        // A search never matches more than it should.
        for (String path : new String[] {"/api/v1/parking-records?plate={x}", "/api/v1/spots?status={x}",
            "/api/v1/spots?floorId={x}"}) {
            var answer = http.perform(MockMvcRequestBuilders.request(HttpMethod.GET, path, attack))
                    .andReturn().getResponse();
            assertThat(answer.getStatus()).isIn(200, 400);
            assertThat(answer.getContentAsString()).doesNotContain(plate, "password", "SQL");
        }

        // A name is stored exactly as typed.
        String json = JsonMapper.shared().writeValueAsString(java.util.Map.of("name", attack));
        post("/api/v1/floors", json).andExpect(status().isCreated()).andExpect(jsonPath("$.name").value(attack));

        assertThat(count("app_user")).isEqualTo(users);
        assertThat(count("spot")).isEqualTo(spots);
    }

    @Test
    void aWaitThatTakesTooLongEndsAndSavesNothing() throws Exception {
        long spot = newSpot();
        String plate = newPlate();
        try (Connection other = connections.getConnection()) {
            other.setAutoCommit(false);
            try (var lock = other.prepareStatement("UPDATE spot SET version = version WHERE id = ?")) {
                lock.setLong(1, spot);
                lock.executeUpdate();
            }
            Instant start = Instant.now();
            checkIn(plate, spot).andExpect(status().isServiceUnavailable())
                    .andExpect(header().exists("Retry-After"))
                    .andExpect(jsonPath("$.code").value("too_busy"));
            assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofSeconds(3));
            other.rollback();
        }
        get("/api/v1/parking-records?plate=" + plate).andExpect(jsonPath("$.total").value(0));
        checkIn(plate, spot).andExpect(status().isCreated());
    }

    private long count(String table) {
        return db.sql("SELECT COUNT(*) FROM " + table).query(Long.class).single();
    }
}
