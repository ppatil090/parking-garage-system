package com.parkinggarage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The API page explains every call, parameter and field. A new one without a description fails here. */
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:docs;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class ApiDescriptionTests extends ApiTest {

    /** The rule for names is written in a form that only Java reads, and would stop tools that read the description. */
    @Test
    void theRuleForNamesIsDescribedInWordsOnly() throws Exception {
        String name = "$.components.schemas.NameRequest.properties.name";
        get("/v3/api-docs").andExpect(jsonPath(name + ".pattern").doesNotExist())
                .andExpect(jsonPath(name + ".maxLength").value(50))
                .andExpect(jsonPath(name + ".description", containsString("invisible")));
    }

    @Test
    void everythingIsDescribed() throws Exception {
        JsonNode api = JsonMapper.shared()
                .readTree(get("/v3/api-docs").andReturn().getResponse().getContentAsString());
        List<String> missing = new ArrayList<>();

        assertThat(api.at("/info/title").asString()).isEqualTo("Parking Garage API");
        assertThat(api.at("/info/description").asString()).contains("How to use it", "Errors", "Login");
        for (JsonNode tag : api.path("tags")) {
            need(missing, tag, "description", "group " + tag.path("name").asString());
        }
        assertThat(api.path("tags").size()).isEqualTo(5);

        int calls = 0;
        for (Map.Entry<String, JsonNode> path : api.path("paths").properties()) {
            for (Map.Entry<String, JsonNode> method : path.getValue().properties()) {
                calls++;
                String name = method.getKey().toUpperCase() + " " + path.getKey();
                JsonNode call = method.getValue();
                need(missing, call, "summary", name);
                need(missing, call, "description", name);
                for (JsonNode parameter : call.path("parameters")) {
                    need(missing, parameter, "description", name + " parameter " + parameter.path("name").asString());
                    // An example is typed into the field: it would filter a list, or choose what to delete.
                    assertThat(parameter.has("example")).as(name + " " + parameter.path("name")).isFalse();
                }
                if (!name.endsWith("/session")) {
                    assertThat(call.path("responses").propertyNames()).as(name).contains("401", "403", "429", "503");
                }
                for (Map.Entry<String, JsonNode> answer : call.path("responses").properties()) {
                    String text = answer.getValue().path("description").asString();
                    if (text.isBlank() || List.of("OK", "Created", "No Content").contains(text)) {
                        missing.add(name + " answer " + answer.getKey());
                    }
                    if (answer.getKey().compareTo("400") >= 0) {
                        assertThat(answer.getValue().at("/content/application~1problem+json/schema/$ref").asString())
                                .as(name + " " + answer.getKey()).endsWith("/Problem");
                    }
                }
            }
        }
        assertThat(calls).isEqualTo(24);

        for (Map.Entry<String, JsonNode> shape : api.at("/components/schemas").properties()) {
            for (Map.Entry<String, JsonNode> field : shape.getValue().path("properties").properties()) {
                need(missing, field.getValue(), "description", shape.getKey() + "." + field.getKey());
            }
        }
        // Pressing Execute on the sample must not rename the spot.
        assertThat(api.at("/components/schemas/SpotChangeRequest/example").has("number")).isFalse();
        assertThat(api.at("/components/schemas/SpotChangeRequest/example/status").asString()).isEqualTo("occupied");
        assertThat(missing).isEmpty();
    }

    private static void need(List<String> missing, JsonNode node, String field, String name) {
        if (node.path(field).asString("").isBlank()) {
            missing.add(name + " " + field);
        }
    }
}
