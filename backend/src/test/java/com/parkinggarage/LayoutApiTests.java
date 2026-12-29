package com.parkinggarage;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class LayoutApiTests extends ApiTest {

    @Test
    void aNewSpotIsAvailableAndCarriesEveryRequiredField() throws Exception {
        long floor = newFloor();
        long bay = newBay(floor);
        long spot = newSpot(bay, "12");

        get("/api/v1/spots/" + spot).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(spot))
                .andExpect(jsonPath("$.floorId").value(floor))
                .andExpect(jsonPath("$.floor").isNotEmpty())
                .andExpect(jsonPath("$.bayId").value(bay))
                .andExpect(jsonPath("$.bay").value("Bay A"))
                .andExpect(jsonPath("$.number").value("12"))
                .andExpect(jsonPath("$.status").value("available"));
    }

    @Test
    void aSpotNumberIsUniqueInItsBayOnly() throws Exception {
        long floor = newFloor();
        long bayA = newBay(floor);
        long bayB = idOf(post("/api/v1/floors/" + floor + "/bays", "{\"name\":\"Bay B\"}"));
        newSpot(bayA, "1");

        post("/api/v1/bays/" + bayA + "/spots", "{\"number\":\"1\"}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("spot_number_taken"));
        post("/api/v1/bays/" + bayB + "/spots", "{\"number\":\"1\"}").andExpect(status().isCreated());
    }

    @Test
    void floorAndBayNamesCannotRepeat() throws Exception {
        String name = "{\"name\":\"Roof\"}";
        long floor = idOf(post("/api/v1/floors", name).andExpect(status().isCreated()));
        post("/api/v1/floors", name).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("floor_name_taken"));
        post("/api/v1/floors/" + floor + "/bays", name).andExpect(status().isCreated());
        post("/api/v1/floors/" + floor + "/bays", name).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("bay_name_taken"));
    }

    @Test
    void floorsBaysAndSpotsCanBeRenamed() throws Exception {
        long floor = newFloor();
        long bay = newBay(floor);
        long spot = newSpot(bay, "1");
        patch("/api/v1/floors/" + floor, "{\"name\":\"Basement\"}").andExpect(status().isOk());
        patch("/api/v1/bays/" + bay, "{\"name\":\"North\"}").andExpect(status().isOk());
        patch("/api/v1/spots/" + spot, "{\"number\":\"N-1\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.floor").value("Basement"))
                .andExpect(jsonPath("$.bay").value("North"))
                .andExpect(jsonPath("$.number").value("N-1"));
    }

    @Test
    void deletingWorksFromTheInsideOut() throws Exception {
        long floor = newFloor();
        long bay = newBay(floor);
        long spot = newSpot(bay, "1");

        delete("/api/v1/floors/" + floor).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("floor_not_empty"));
        delete("/api/v1/bays/" + bay).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("bay_not_empty"));

        delete("/api/v1/spots/" + spot).andExpect(status().isNoContent());
        delete("/api/v1/bays/" + bay).andExpect(status().isNoContent());
        delete("/api/v1/floors/" + floor).andExpect(status().isNoContent());
        get("/api/v1/spots/" + spot).andExpect(status().isNotFound());
    }

    @Test
    void spotsCanBeListedByStatus() throws Exception {
        long floor = newFloor();
        long bay = newBay(floor);
        long free = newSpot(bay, "1");
        long taken = newSpot(bay, "2");
        checkIn(newPlate(), taken).andExpect(status().isCreated());

        String list = "/api/v1/spots?floorId=" + floor;
        get(list).andExpect(jsonPath("$.items", hasSize(2))).andExpect(jsonPath("$.total").value(2));
        get(list + "&status=available").andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id").value(free));
        get(list + "&status=occupied").andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id").value(taken));
        get(list + "&size=1&page=1").andExpect(jsonPath("$.items[0].id").value(taken))
                .andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void everyRefusalHasTheSameShape() throws Exception {
        post("/api/v1/floors", "{\"name\":\"  \"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_input"))
                .andExpect(jsonPath("$.errors[0].field").value("name"));
        post("/api/v1/floors", "not json").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_request"));
        get("/api/v1/spots?status=broken").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_request"));
        get("/api/v1/nothing").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("not_found"));
        get("/api/v1/floors/999999/bays").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("floor_not_found"));
    }

    @Test
    void healthCheckAnswers() throws Exception {
        get("/health").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
    }
}
