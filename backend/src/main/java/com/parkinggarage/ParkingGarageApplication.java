package com.parkinggarage;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class ParkingGarageApplication {

    public static void main(String[] args) {
        SpringApplication.run(ParkingGarageApplication.class, args);
    }

    /** All times come from this clock, in UTC. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
