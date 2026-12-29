package com.parkinggarage.parking;

import com.parkinggarage.layout.Spot;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;

/** The JSON that goes in and out of the parking endpoints. */
public final class ParkingDtos {

    private ParkingDtos() {}

    public record CheckInRequest(
            @Schema(description = "Licence plate, 2 to 12 letters and digits. Capitals, spaces and hyphens do not matter. Use made-up plates only", example = "TEST 12-AB")
            @NotNull(message = LicensePlate.HELP)
            @Pattern(regexp = LicensePlate.VALID, message = LicensePlate.HELP) String licensePlate,
            @Schema(description = "ID of an available spot, from GET /spots?status=available", example = "3")
            @NotNull(message = "Choose a spot.") Long spotId) {

        public CheckInRequest {
            licensePlate = LicensePlate.normalise(licensePlate);
        }
    }

    public record CheckOutRequest(
            @Schema(description = "Licence plate, 2 to 12 letters and digits. Capitals, spaces and hyphens do not matter. Use made-up plates only", example = "TEST 12-AB")
            @NotNull(message = LicensePlate.HELP)
            @Pattern(regexp = LicensePlate.VALID, message = LicensePlate.HELP) String licensePlate) {

        public CheckOutRequest {
            licensePlate = LicensePlate.normalise(licensePlate);
        }
    }

    /** checkedOutAt is null while the car is still parked. */
    public record ParkingRecordResponse(
            @Schema(description = "Unique ID of this stay", example = "12") Long id,
            @Schema(description = "Licence plate in capitals, without spaces or hyphens", example = "TEST12AB") String licensePlate,
            @Schema(description = "ID of the spot", example = "3") Long spotId,
            @Schema(description = "Floor, bay and number of the spot, in words", example = "Level 1, Bay A, spot 3") String spot,
            @Schema(description = "When the car came in, in UTC", example = "2026-12-29T09:30:00Z") Instant checkedInAt,
            @Schema(description = "When the car left, in UTC. Empty (null) while it is parked") Instant checkedOutAt) {

        static ParkingRecordResponse of(ParkingRecord r) {
            Spot spot = r.getSpot();
            return new ParkingRecordResponse(r.getId(), r.getLicensePlate(), spot.getId(), spot.label(),
                    r.getCheckedInAt(), r.getCheckedOutAt());
        }
    }
}
