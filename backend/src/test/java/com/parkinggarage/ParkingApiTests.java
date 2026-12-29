package com.parkinggarage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class ParkingApiTests extends ApiTest {

    @Test
    void checkInOccupiesTheSpotAndCheckOutFreesIt() throws Exception {
        long spot = newSpot();
        String plate = newPlate();

        checkIn(plate, spot).andExpect(status().isCreated())
                .andExpect(jsonPath("$.licensePlate").value(plate))
                .andExpect(jsonPath("$.spotId").value(spot))
                .andExpect(jsonPath("$.checkedInAt").isNotEmpty())
                .andExpect(jsonPath("$.checkedOutAt").isEmpty());
        get("/api/v1/spots/" + spot).andExpect(jsonPath("$.status").value("occupied"));

        checkOut(plate).andExpect(status().isOk()).andExpect(jsonPath("$.checkedOutAt").isNotEmpty());
        get("/api/v1/spots/" + spot).andExpect(jsonPath("$.status").value("available"));

        checkOut(plate).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("car_not_parked"));
        get("/api/v1/parking-records?plate=" + plate).andExpect(jsonPath("$.items", hasSize(1)));
    }

    @Test
    void theSameCarAndSpotCanBeUsedAgainAfterCheckOut() throws Exception {
        long spot = newSpot();
        String plate = newPlate();
        for (int i = 0; i < 3; i++) {
            checkIn(plate, spot).andExpect(status().isCreated());
            checkOut(plate).andExpect(status().isOk());
        }
        get("/api/v1/parking-records?active=false&plate=" + plate).andExpect(jsonPath("$.total").value(3));
    }

    @Test
    void theListOfParkedCarsHoldsOnlyThoseNewestFirst() throws Exception {
        String gone = newPlate();
        String older = newPlate();
        String newer = newPlate();
        checkIn(gone, newSpot());
        checkIn(older, newSpot());
        checkIn(newer, newSpot());
        checkOut(gone);

        String parked = "/api/v1/parking-records?active=true";
        int total = JsonPath.read(get(parked + "&size=500").andExpect(jsonPath("$.items[0].licensePlate").value(newer))
                .andExpect(jsonPath("$.items[1].licensePlate").value(older))
                .andExpect(jsonPath("$.items[?(@.checkedOutAt != null)]", hasSize(0)))
                .andReturn().getResponse().getContentAsString(), "$.total");
        get(parked + "&size=1&page=1").andExpect(jsonPath("$.items[0].licensePlate").value(older))
                .andExpect(jsonPath("$.items", hasSize(1))).andExpect(jsonPath("$.total").value(total));
        checkOut(newer);
        get(parked).andExpect(jsonPath("$.items[0].licensePlate").value(older))
                .andExpect(jsonPath("$.total").value(total - 1));
    }

    @Test
    void anOccupiedSpotIsRefusedAndNothingChanges() throws Exception {
        long spot = newSpot();
        checkIn(newPlate(), spot);
        String second = newPlate();
        checkIn(second, spot).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("spot_occupied"));
        get("/api/v1/parking-records?plate=" + second).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void aParkedCarIsRefusedAndTheMessageNamesItsSpot() throws Exception {
        long bay = newBay(newFloor());
        long first = newSpot(bay, "7");
        long second = newSpot(bay, "8");
        String plate = newPlate();
        checkIn(plate, first);
        checkIn(plate, second).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("car_already_parked"))
                .andExpect(jsonPath("$.detail", containsString("spot 7")));
        get("/api/v1/spots/" + second).andExpect(jsonPath("$.status").value("available"));
    }

    @Test
    void platesAreTheSameHoweverTheyAreTyped() throws Exception {
        checkIn("zz 12-ab", newSpot()).andExpect(jsonPath("$.licensePlate").value("ZZ12AB"));
        get("/api/v1/parking-records?plate=zz12 ab").andExpect(jsonPath("$.total").value(1));
        checkOut("ZZ-12-AB").andExpect(status().isOk());
    }

    @Test
    void badPlatesAndMissingSpotsAreRefused() throws Exception {
        long spot = newSpot();
        for (String bad : List.of("", "A", "ABCDEFGHIJKLM", "AB'; DROP")) {
            checkIn(bad, spot).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("licensePlate"));
        }
        post("/api/v1/check-ins", "{\"licensePlate\":\"AB12\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("spotId"));
        checkIn(newPlate(), 999999).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("spot_not_found"));
    }

    @Test
    void statusCanBeChangedByHandUnlessACarIsParked() throws Exception {
        long spot = newSpot();
        String path = "/api/v1/spots/" + spot;
        patch(path, "{\"status\":\"occupied\"}").andExpect(jsonPath("$.status").value("occupied"));
        String plate = newPlate();
        checkIn(plate, spot).andExpect(status().isConflict());
        patch(path, "{\"status\":\"available\"}").andExpect(jsonPath("$.status").value("available"));

        checkIn(plate, spot).andExpect(status().isCreated());
        patch(path, "{\"status\":\"available\"}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("car_parked_here"));
        get(path).andExpect(jsonPath("$.status").value("occupied"));
    }

    @Test
    void aSpotWithHistoryCannotBeDeleted() throws Exception {
        long spot = newSpot();
        String plate = newPlate();
        checkIn(plate, spot);
        delete("/api/v1/spots/" + spot).andExpect(jsonPath("$.code").value("spot_occupied"));
        checkOut(plate);
        delete("/api/v1/spots/" + spot).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("spot_has_history"));
    }

    @Test
    void whenManyCarsTakeOneSpotAtOnceExactlyOneWins(CapturedOutput output) throws Exception {
        for (int round = 0; round < 10; round++) {
            long spot = newSpot();
            List<String> plates = List.of(newPlate(), newPlate(), newPlate(), newPlate(), newPlate(), newPlate());
            List<Callable<Integer>> attempts = new ArrayList<>();
            plates.forEach(p -> attempts.add(() -> checkIn(p, spot).andReturn().getResponse().getStatus()));

            assertThat(together(attempts)).containsOnlyOnce(201).containsOnly(201, 409);
            get("/api/v1/spots/" + spot).andExpect(jsonPath("$.status").value("occupied"));
            assertThat(plates).noneMatch(output.getAll()::contains);
        }
    }

    @Test
    void whenOneCarTakesManySpotsAtOnceExactlyOneWins(CapturedOutput output) throws Exception {
        for (int round = 0; round < 10; round++) {
            long bay = newBay(newFloor());
            String plate = newPlate();
            List<Callable<Integer>> attempts = new ArrayList<>();
            for (int i = 1; i <= 6; i++) {
                long spot = newSpot(bay, String.valueOf(i));
                attempts.add(() -> checkIn(plate, spot).andReturn().getResponse().getStatus());
            }

            assertThat(together(attempts)).containsOnlyOnce(201).containsOnly(201, 409);
            get("/api/v1/spots?status=occupied&bayId=" + bay).andExpect(jsonPath("$.total").value(1));
            assertThat(output.getAll()).doesNotContain(plate);
        }
    }

    /** Holds every request at a starting line, then lets them all go at the same moment. */
    private static List<Integer> together(List<Callable<Integer>> attempts) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (var threads = Executors.newFixedThreadPool(attempts.size())) {
            List<Future<Integer>> running = attempts.stream().map(a -> threads.submit(() -> {
                start.await();
                return a.call();
            })).toList();
            start.countDown();
            List<Integer> results = new ArrayList<>();
            for (Future<Integer> f : running) {
                results.add(f.get());
            }
            return results;
        }
    }
}
