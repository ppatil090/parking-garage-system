package com.parkinggarage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.core.json.JsonWriteFeature;
import tools.jackson.databind.json.JsonMapper;

/** What the API takes as a page, a name, a plate and a JSON value. */
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:input;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class InputRulesApiTests extends ApiTest {

    @Test
    void aPageTooFarAwayIsRefusedOnEveryList() throws Exception {
        long floor = newFloor();
        for (String list : new String[] {"/floors", "/floors/" + floor + "/bays", "/spots", "/parking-records",
            "/payments", "/audit-events"}) {
            for (String page : new String[] {"?page=2147483647&size=500", "?page=4294968&size=500", "?page=2147483647"}) {
                http.perform(MockMvcRequestBuilders.get("/api/v1" + list + page).with(user("admin").roles("ADMIN")))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.code").value("invalid_request"));
            }
            // The last pages that can be counted.
            for (String page : new String[] {"?page=4294967&size=500", "?page=2147483647&size=1"}) {
                http.perform(MockMvcRequestBuilders.get("/api/v1" + list + page).with(user("admin").roles("ADMIN")))
                        .andExpect(status().isOk());
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"\u0000", "\u0007", "\u001b", "\u007f", "\u200b", "\u200c", "\u200d", "\u200e", "\u202e", "\u2060", "\ufeff",
        "\u00ad", "\ue000", "\ud800", "\udc00", "\u00a0", "\u2003", "\u2028", "\u3164", "\u115f", "\uffa0", "\u2800",
        "\u034f", "\ufe0f", "\n", "\t"})
    void aCharacterThatCannotBeSeenIsRefusedInAName(String hidden) throws Exception {
        long floor = newFloor();
        for (String name : new String[] {"Level" + hidden + "1", hidden + "\u200b"}) {
            // Escaped, because half a character cannot be sent as it is.
            String json = JsonMapper.builder().enable(JsonWriteFeature.ESCAPE_NON_ASCII).build()
                    .writeValueAsString(Map.of("name", name));
            post("/api/v1/floors", json).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("name"));
            post("/api/v1/floors/" + floor + "/bays", json).andExpect(status().isBadRequest());
            patch("/api/v1/floors/" + floor, json).andExpect(status().isBadRequest());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"Étage 1", "Straße", "तल १", "மாடி 2", "الطابق ٣", "地下1階", "지하 1층", "Tầng hầm",
        "\u0930\u094d\u200d\u092f", "\u0637\u0628\u0642\u0647\u200c\u0647\u0627", // Marathi and Persian, with a joiner.
        "P-2 (north), 'A' & B/C", "Roof \ud83d\ude97"})
    void aNameInAnyLanguageIsKeptAsTyped(String name) throws Exception {
        post("/api/v1/floors", JsonMapper.shared().writeValueAsString(Map.of("name", name)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value(name));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\u0928\u200d", "\u200c\u0647", "\u0928\u200d\u200d\u0928", "\u0647 \u200c\u0647", "Lev\u200del"})
    void aJoinerThatJoinsNothingIsRefusedInAName(String name) throws Exception {
        post("/api/v1/floors", JsonMapper.shared().writeValueAsString(Map.of("name", name)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    /** Java turns each of these into ordinary capitals, which would be another car's plate. */
    @ParameterizedTest
    @ValueSource(strings = {"\u00df", "\u0131", "\u017f", "\ufb01", "\\n", "\\r\\n", "\\t", "\u2028"})
    void aPlateIsNeverTurnedIntoAnotherOne(String odd) throws Exception {
        checkIn("AB" + odd + "12", newSpot()).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("licensePlate"));
        checkOut("AB" + odd + "12").andExpect(status().isBadRequest());
    }

    @Test
    void aJsonValueOfTheWrongKindIsRefused() throws Exception {
        long spot = newSpot();
        String plate = newPlate();
        for (String id : new String[] {spot + ".9", spot + ".0", "\"" + spot + "\"", "true", "[" + spot + "]"}) {
            refused(post("/api/v1/check-ins", "{\"licensePlate\":\"%s\",\"spotId\":%s}".formatted(plate, id)));
        }
        refused(post("/api/v1/check-ins", "{\"licensePlate\":123456,\"spotId\":%d}".formatted(spot)));
        for (String name : new String[] {"true", "12", "1.5", "[\"Roof\"]", "{}"}) {
            refused(post("/api/v1/floors", "{\"name\":" + name + "}"));
        }
        for (String setting : new String[] {"-1", "1", "0", "1.5", "\"true\"", "\"\""}) {
            refused(send(HttpMethod.PUT, "/api/v1/login-setting", "{\"required\":" + setting + "}"));
            refused(send(HttpMethod.PUT, "/api/v1/payment-setting", "{\"required\":" + setting + "}"));
        }
        get("/api/v1/session").andExpect(jsonPath("$.loginRequired").value(false));
        get("/api/v1/spots/" + spot).andExpect(jsonPath("$.status").value("available"));
    }

    @Test
    void onlyJsonGoesInAndOut() throws Exception {
        for (String type : new String[] {"application/yaml", "application/x-yaml", "text/yaml", "application/xml"}) {
            http.perform(MockMvcRequestBuilders.post("/api/v1/floors").contentType(type).content("name: Yaml"))
                    .andExpect(status().isUnsupportedMediaType());
            http.perform(MockMvcRequestBuilders.get("/api/v1/floors").accept(type))
                    .andExpect(status().isNotAcceptable());
        }
        get("/v3/api-docs").andExpect(status().isOk());
    }

    @Test
    void aBodyOfMoreThanAMegabyteIsRefused() throws Exception {
        post("/api/v1/floors", "{\"name\":\"" + "a".repeat(1_100_000) + "\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_request"));
        // Just below the limit, the rule about the name answers instead.
        post("/api/v1/floors", "{\"name\":\"" + "a".repeat(900_000) + "\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_input"));
    }

    @Test
    void answersTellTheBrowserToKeepTheAddressToItself() throws Exception {
        String policy = http.perform(MockMvcRequestBuilders.get("/api/v1/parking-records?plate=" + newPlate())
                .accept(MediaType.APPLICATION_JSON)).andExpect(header().exists(HttpHeaders.CACHE_CONTROL))
                .andReturn().getResponse().getHeader("Referrer-Policy");
        assertThat(policy).isEqualTo("no-referrer");
    }

    private static void refused(ResultActions answer) throws Exception {
        answer.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("invalid_request"));
    }
}
