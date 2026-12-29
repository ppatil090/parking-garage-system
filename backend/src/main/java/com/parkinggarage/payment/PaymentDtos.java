package com.parkinggarage.payment;

import com.parkinggarage.parking.LicensePlate;
import com.parkinggarage.parking.ParkingRecord;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;

/** The JSON that goes in and out of check-out and the payment endpoints. */
public final class PaymentDtos {

    private static final String TEST_CARDS =
            DummyGateway.APPROVED + "|" + DummyGateway.DECLINED + "|" + DummyGateway.NO_ANSWER;

    private PaymentDtos() {}

    public record CheckOutRequest(
            @Schema(description = "Licence plate, 2 to 12 letters and digits. Capitals, spaces and hyphens do not matter. Use made-up plates only", example = "TEST 12-AB")
            @NotNull(message = LicensePlate.HELP)
            @Pattern(regexp = LicensePlate.VALID, message = LicensePlate.HELP) String licensePlate,
            @Schema(description = "Only when an amount is due. Leave out to learn the amount first")
            @Valid PaymentOffer payment) {

        public CheckOutRequest {
            licensePlate = LicensePlate.normalise(licensePlate);
        }
    }

    public record PaymentOffer(
            @Schema(description = "Test card: test_approved, test_declined, or test_no_answer, whose first answer is lost. Never send a real card number", example = "test_approved")
            @NotNull(message = "Choose a test card.")
            @Pattern(regexp = TEST_CARDS, message = "Choose one of the test cards. Never enter a real card.") String method,
            @Schema(description = "The amount the driver agreed to, in paise (100 paise = 1 rupee), as given by the error payment_due", example = "15000")
            @NotNull(message = "Give the amount the driver agreed to.") Long amountPaise) {}

    public record PaymentResponse(
            @Schema(description = "Unique ID of the payment", example = "7") Long id,
            @Schema(description = "ID of the stay it pays for", example = "12") Long parkingRecordId,
            @Schema(description = "Licence plate of the car", example = "TEST12AB") String licensePlate,
            @Schema(description = "Floor, bay and number of the spot, in words", example = "Level 1, Bay A, spot 3") String spot,
            @Schema(description = "Amount in paise (100 paise = 1 rupee)", example = "15000") long amountPaise,
            @Schema(description = "Test card used", example = "test_approved") String method,
            @Schema(description = "pending until the gateway answers, then approved or declined") PaymentStatus status,
            @Schema(description = "When it was sent to the gateway, in UTC", example = "2026-12-29T11:30:00Z") Instant createdAt,
            @Schema(description = "When the answer was saved, in UTC. Empty (null) while pending") Instant settledAt) {

        static PaymentResponse of(Payment p) {
            ParkingRecord r = p.getParkingRecord();
            return new PaymentResponse(p.getId(), r.getId(), r.getLicensePlate(), r.getSpot().label(),
                    p.getAmountPaise(), p.getMethod(), p.getStatus(), p.getCreatedAt(), p.getSettledAt());
        }
    }

    public record PaymentSettingResponse(
            @Schema(description = "true while drivers pay at check-out") boolean required,
            @Schema(description = "A stay up to this many minutes is free", example = "15") int freeMinutes,
            @Schema(description = "Price of each started hour, in paise", example = "5000") long pricePerHourPaise,
            @Schema(description = "Most a driver pays for each 24 hours, in paise", example = "40000") long maxPerDayPaise) {}

    public record PaymentSettingRequest(
            @Schema(description = "true switches payments on, false switches them off", example = "true")
            @NotNull(message = "Say whether payment is required.") Boolean required) {}
}
