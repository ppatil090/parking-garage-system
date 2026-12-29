package com.parkinggarage.parking;

import com.parkinggarage.layout.Spot;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;

/** The JSON that goes in and out of the parking endpoints. */
public final class ParkingDtos {

    private ParkingDtos() {}

    public record CheckInRequest(
            @NotNull(message = LicensePlate.HELP)
            @Pattern(regexp = LicensePlate.VALID, message = LicensePlate.HELP) String licensePlate,
            @NotNull(message = "Choose a spot.") Long spotId) {

        public CheckInRequest {
            licensePlate = LicensePlate.normalise(licensePlate);
        }
    }

    public record CheckOutRequest(
            @NotNull(message = LicensePlate.HELP)
            @Pattern(regexp = LicensePlate.VALID, message = LicensePlate.HELP) String licensePlate) {

        public CheckOutRequest {
            licensePlate = LicensePlate.normalise(licensePlate);
        }
    }

    /** checkedOutAt is null while the car is still parked. */
    public record ParkingRecordResponse(Long id, String licensePlate, Long spotId, String spot,
            Instant checkedInAt, Instant checkedOutAt) {
        static ParkingRecordResponse of(ParkingRecord r) {
            Spot spot = r.getSpot();
            return new ParkingRecordResponse(r.getId(), r.getLicensePlate(), spot.getId(), spot.label(),
                    r.getCheckedInAt(), r.getCheckedOutAt());
        }
    }
}
