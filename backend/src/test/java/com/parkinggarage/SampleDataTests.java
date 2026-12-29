package com.parkinggarage;

import static org.assertj.core.api.Assertions.assertThat;

import com.parkinggarage.layout.SpotRepository;
import com.parkinggarage.parking.ParkingRecordRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:sample;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class SampleDataTests {

    @Autowired
    SpotRepository spots;

    @Autowired
    ParkingRecordRepository records;

    @Autowired
    SampleData sampleData;

    @Test
    void fillsAnEmptyGarageOnce() {
        assertThat(spots.count()).isEqualTo(48);
        assertThat(records.count()).isEqualTo(11);
        sampleData.run(null);
        assertThat(spots.count()).isEqualTo(48);
    }
}
