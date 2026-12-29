package com.parkinggarage;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Runs the whole application against an empty in-memory database. Each test makes its own floor. */
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "app.sample-data=false",
    "app.rate-limit.requests-per-minute=1000000",
    "app.rate-limit.sign-ins-per-minute=1000000"
})
@AutoConfigureMockMvc
abstract class ApiTest {

    @Autowired
    MockMvc http;

    ResultActions send(HttpMethod method, String path, String json) throws Exception {
        var request = request(method, path);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return http.perform(request);
    }

    ResultActions get(String path) throws Exception {
        return send(HttpMethod.GET, path, null);
    }

    ResultActions post(String path, String json) throws Exception {
        return send(HttpMethod.POST, path, json);
    }

    ResultActions patch(String path, String json) throws Exception {
        return send(HttpMethod.PATCH, path, json);
    }

    ResultActions delete(String path) throws Exception {
        return send(HttpMethod.DELETE, path, null);
    }

    long idOf(ResultActions result) throws Exception {
        Number id = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    long newFloor() throws Exception {
        return idOf(post("/api/v1/floors", "{\"name\":\"Floor %s\"}".formatted(UUID.randomUUID())));
    }

    long newBay(long floorId) throws Exception {
        return idOf(post("/api/v1/floors/" + floorId + "/bays", "{\"name\":\"Bay A\"}"));
    }

    long newSpot(long bayId, String number) throws Exception {
        return idOf(post("/api/v1/bays/" + bayId + "/spots", "{\"number\":\"%s\"}".formatted(number)));
    }

    long newSpot() throws Exception {
        return newSpot(newBay(newFloor()), "1");
    }

    static String newPlate() {
        return "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }

    ResultActions checkIn(String plate, long spotId) throws Exception {
        return post("/api/v1/check-ins", "{\"licensePlate\":\"%s\",\"spotId\":%d}".formatted(plate, spotId));
    }

    ResultActions checkOut(String plate) throws Exception {
        return post("/api/v1/check-outs", "{\"licensePlate\":\"%s\"}".formatted(plate));
    }
}
