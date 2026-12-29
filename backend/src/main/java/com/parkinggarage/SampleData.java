package com.parkinggarage;

import com.parkinggarage.layout.Bay;
import com.parkinggarage.layout.BayRepository;
import com.parkinggarage.layout.Floor;
import com.parkinggarage.layout.FloorRepository;
import com.parkinggarage.layout.Spot;
import com.parkinggarage.layout.SpotRepository;
import com.parkinggarage.layout.SpotStatus;
import com.parkinggarage.parking.ParkingRecord;
import com.parkinggarage.parking.ParkingRecordRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Fills an empty database with a made-up garage for demonstrations. Off with app.sample-data=false. */
@Component
@ConditionalOnProperty("app.sample-data")
class SampleData implements ApplicationRunner {

    private final FloorRepository floors;
    private final BayRepository bays;
    private final SpotRepository spots;
    private final ParkingRecordRepository records;
    private final Clock clock;

    SampleData(FloorRepository floors, BayRepository bays, SpotRepository spots, ParkingRecordRepository records,
            Clock clock) {
        this.floors = floors;
        this.bays = bays;
        this.spots = spots;
        this.records = records;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (floors.count() > 0) {
            return;
        }
        List<Spot> all = new ArrayList<>();
        for (String floorName : List.of("Level 1", "Level 2", "Level 3")) {
            Floor floor = floors.save(new Floor(floorName));
            for (String bayName : List.of("Bay A", "Bay B")) {
                Bay bay = bays.save(new Bay(floor, bayName));
                for (int n = 1; n <= 8; n++) {
                    all.add(spots.save(new Spot(bay, String.valueOf(n))));
                }
            }
        }

        Instant now = clock.instant().truncatedTo(ChronoUnit.MILLIS);
        String[] parked = {"DEMO101", "DEMO102", "DEMO103", "DEMO104", "DEMO105", "DEMO106", "DEMO107"};
        int[] places = {0, 1, 4, 9, 12, 18, 33};
        for (int i = 0; i < parked.length; i++) {
            Spot spot = all.get(places[i]);
            records.save(new ParkingRecord(parked[i], spot, now.minus(Duration.ofMinutes(25L + 40L * i))));
            spot.setStatus(SpotStatus.OCCUPIED);
        }
        for (int i = 0; i < 4; i++) {
            Instant arrived = now.minus(Duration.ofHours(20L + 3L * i));
            ParkingRecord past = new ParkingRecord("DEMO20" + i, all.get(2 + i * 5), arrived);
            past.close(arrived.plus(Duration.ofMinutes(50L + 35L * i)));
            records.save(past);
        }
        all.get(7).setStatus(SpotStatus.OCCUPIED); // Marked by hand: no car on record.
    }
}
