package com.parkinggarage.parking;

import com.parkinggarage.layout.Spot;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.Instant;

/** One stay of one car, from check-in to check-out. */
@Entity
public class ParkingRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String licensePlate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Spot spot;

    private Instant checkedInAt;
    private Instant checkedOutAt;

    // Filled only while the car is parked. The database keeps both unique: see V1__create_garage.sql.
    private Long activeSpotId;
    private String activePlate;

    protected ParkingRecord() {}

    public ParkingRecord(String licensePlate, Spot spot, Instant checkedInAt) {
        this.licensePlate = licensePlate;
        this.spot = spot;
        this.checkedInAt = checkedInAt;
        this.activeSpotId = spot.getId();
        this.activePlate = licensePlate;
    }

    public void close(Instant at) {
        this.checkedOutAt = at;
        this.activeSpotId = null;
        this.activePlate = null;
    }

    public Long getId() {
        return id;
    }

    public String getLicensePlate() {
        return licensePlate;
    }

    public Spot getSpot() {
        return spot;
    }

    public Instant getCheckedInAt() {
        return checkedInAt;
    }

    public Instant getCheckedOutAt() {
        return checkedOutAt;
    }
}
