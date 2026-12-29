package com.parkinggarage.payment;

import com.parkinggarage.parking.ParkingDtos.ParkingRecordResponse;
import com.parkinggarage.payment.PaymentDtos.CheckOutRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Lives with payments, because check-out may need one. Parking itself knows nothing about money. */
@RestController
@Tag(name = "2. Car tracking")
public class CheckOutController {

    private final CheckOut checkOut;

    CheckOutController(CheckOut checkOut) {
        this.checkOut = checkOut;
    }

    @PostMapping("/api/v1/check-outs")
    @Operation(summary = "Check a car out", description = """
            Only the plate is needed, because a car can be in one spot at a time. The server records the time and frees the spot.\nWhile payments are on, a stay that costs money answers 402 with `amountPaise`. Send the call again with `payment`, holding that amount and a test card. The car leaves only when the payment is approved.""")
    @ApiResponse(responseCode = "200", description = "The parking record, now with its check-out time")
    @ApiResponse(responseCode = "402", description = "An amount is due (`payment_due`), or the card was declined (`payment_declined`). `amountPaise` says how much. The car stays checked in")
    @ApiResponse(responseCode = "404", description = "No car with this plate is parked here (`car_not_parked`)")
    @ApiResponse(responseCode = "409", description = "Someone else was a moment faster (`changed_by_someone_else`)")
    @ApiResponse(responseCode = "503", description = "Busy, and nothing was saved (`too_busy`), or the payment has no answer yet (`payment_unconfirmed`). Either way it is safe to send the call again: nobody is charged twice")
    ParkingRecordResponse checkOut(@Valid @RequestBody CheckOutRequest body) {
        return checkOut.checkOut(body.licensePlate(), body.payment());
    }
}
